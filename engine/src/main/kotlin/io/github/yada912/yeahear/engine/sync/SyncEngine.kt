package io.github.yada912.yeahear.engine.sync

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.SystemClock
import io.github.yada912.yeahear.core.audio.StereoEqProfile
import io.github.yada912.yeahear.core.playback.Track
import io.github.yada912.yeahear.core.sync.ClockSyncFilter
import io.github.yada912.yeahear.core.sync.DriftAction
import io.github.yada912.yeahear.core.sync.DriftController
import io.github.yada912.yeahear.core.sync.SyncCodec
import io.github.yada912.yeahear.core.sync.SyncMessage
import io.github.yada912.yeahear.core.sync.SyncRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredHost(
    val serviceName: String,
    val host: String,
    val port: Int,
)

data class ConnectedPeer(
    val peerId: String,
    val deviceName: String,
    val outputName: String,
    val volume01: Float = 1f,
    val balanceDb: Float = 0f,
    val eqPresetName: String = "Flat",
    val driftMs: Double = 0.0,
    val rttMs: Long = 0L,
    val isPlaying: Boolean = false,
)

data class SyncState(
    val role: SyncRole = SyncRole.OFF,
    val localPeerId: String = "",
    val localIp: String = "",
    val controlPort: Int = SyncMessage.DEFAULT_CONTROL_PORT,
    val hostAddress: String? = null,
    val connected: Boolean = false,
    val clockOffsetMs: Double = 0.0,
    val rttMs: Long = 0L,
    val currentDriftMs: Double = 0.0,
    val discoveredHosts: List<DiscoveredHost> = emptyList(),
    val peers: List<ConnectedPeer> = emptyList(),
    val statusText: String = "Solo mode",
)

interface SyncCommandListener {
    fun onRemotePlayAtEpoch(track: Track, positionMs: Long, localTargetTimeMs: Long)
    fun onRemotePause(positionMs: Long)
    fun onRemoteSeek(positionMs: Long, localTargetTimeMs: Long)
    fun onRemoteVolume(volume01: Float)
    fun onRemoteEq(eq: StereoEqProfile)
    fun onRemoteBalance(balanceDb: Float)
    fun onDriftAction(action: DriftAction, driftMs: Double)
    fun queryPlaybackSnapshot(): Pair<Long, Boolean> // positionMs to isPlaying
    fun queryDeviceStatus(): Triple<String, Float, Pair<Float, String>> // outputName, volume, (balanceDb, preset)
}

/**
 * Lightweight LAN multi-device sync engine:
 * - NSD discovery (`_yeahear._tcp.`)
 * - UDP NTP-style 4-timestamp clock probes (adaptive: 500 ms lock-in, then 4 s steady state)
 * - NDJSON TCP control channel for global or per-peer volume, EQ, balance, and epoch transport
 */
class SyncEngine(
    context: Context,
    private val listener: SyncCommandListener,
) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val localPeerId = UUID.randomUUID().toString().take(8)
    private val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android" }

    private val _state = MutableStateFlow(
        SyncState(localPeerId = localPeerId, localIp = findLocalIpv4()),
    )
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private val clockFilter = ClockSyncFilter()
    private val peerWriters = ConcurrentHashMap<String, BufferedWriter>()
    private val peerSockets = ConcurrentHashMap<String, Socket>()

    private var serverSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null

    private var activeJob: Job? = null
    private var probeJob: Job? = null
    private var statusJob: Job? = null

    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    // Anchor timeline shared across sync clients when playback is active.
    @Volatile
    private var anchorHostTimeMs: Long = 0L

    @Volatile
    private var anchorPositionMs: Long = 0L

    @Volatile
    private var anchorActive: Boolean = false

    fun stopAll() {
        anchorActive = false
        activeJob?.cancel()
        probeJob?.cancel()
        statusJob?.cancel()
        activeJob = null
        probeJob = null
        statusJob = null

        unregisterNsd()
        stopDiscovery()

        runCatching { serverSocket?.close() }
        runCatching { udpSocket?.close() }
        runCatching { clientSocket?.close() }
        peerSockets.values.forEach { runCatching { it.close() } }
        peerSockets.clear()
        peerWriters.clear()
        serverSocket = null
        udpSocket = null
        clientSocket = null
        clientWriter = null
        clockFilter.reset()

        _state.update {
            SyncState(
                role = SyncRole.OFF,
                localPeerId = localPeerId,
                localIp = findLocalIpv4(),
                statusText = "Solo mode",
            )
        }
    }

    fun startHost() {
        stopAll()
        val ip = findLocalIpv4()
        _state.update {
            it.copy(
                role = SyncRole.HOST,
                localIp = ip,
                connected = true,
                statusText = "Hosting on $ip:${SyncMessage.DEFAULT_CONTROL_PORT}",
            )
        }
        registerNsd()

        activeJob = scope.launch {
            launch { runUdpClockServer() }
            runTcpHostServer()
        }
    }

    fun startClientDiscovery() {
        stopAll()
        _state.update {
            it.copy(
                role = SyncRole.CLIENT,
                localIp = findLocalIpv4(),
                statusText = "Searching LAN for hosts...",
            )
        }
        startDiscovery()
    }

    fun connectToHost(host: String, port: Int = SyncMessage.DEFAULT_CONTROL_PORT) {
        if (_state.value.role != SyncRole.CLIENT) {
            stopAll()
        } else {
            activeJob?.cancel()
            probeJob?.cancel()
            statusJob?.cancel()
            runCatching { clientSocket?.close() }
            runCatching { udpSocket?.close() }
        }
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) return

        _state.update {
            it.copy(
                role = SyncRole.CLIENT,
                hostAddress = "$cleanHost:$port",
                connected = false,
                statusText = "Connecting to $cleanHost:$port...",
            )
        }
        clockFilter.reset()

        activeJob = scope.launch {
            val socket = runCatching { Socket(cleanHost, port) }.getOrElse { err ->
                _state.update { it.copy(statusText = "Connection failed: ${err.message}") }
                return@launch
            }
            clientSocket = socket
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))
            clientWriter = writer
            val outputName = listener.queryDeviceStatus().first
            sendLine(writer, SyncMessage.Hello(localPeerId, deviceName, outputName, SyncRole.CLIENT))

            _state.update { it.copy(connected = true, statusText = "Synced to $cleanHost") }

            probeJob = launch { runUdpClockProbes(cleanHost, port + 1) }
            statusJob = launch { runClientStatusLoop(writer) }

            runCatching {
                BufferedReader(InputStreamReader(socket.getInputStream())).useLines { lines ->
                    for (line in lines) {
                        val msg = SyncCodec.decode(line) ?: continue
                        handleClientMessage(msg)
                    }
                }
            }
            anchorActive = false
            _state.update { it.copy(connected = false, statusText = "Disconnected from host") }
        }
    }

    fun hostNowEpochMs(): Long = SystemClock.elapsedRealtime()

    fun broadcastPlayAtEpoch(track: Track, positionMs: Long, leadMs: Long = 650L): Long {
        val targetEpoch = hostNowEpochMs() + leadMs
        broadcast(SyncMessage.PlayAtEpoch(SyncMessage.BROADCAST_TARGET, track, positionMs, targetEpoch))
        return targetEpoch
    }

    fun broadcastPause(positionMs: Long) {
        broadcast(SyncMessage.PauseCommand(SyncMessage.BROADCAST_TARGET, positionMs))
    }

    fun broadcastSeek(positionMs: Long, leadMs: Long = 450L): Long {
        val targetEpoch = hostNowEpochMs() + leadMs
        broadcast(SyncMessage.SeekCommand(SyncMessage.BROADCAST_TARGET, positionMs, targetEpoch))
        return targetEpoch
    }

    fun sendPeerVolume(targetPeerId: String, volume01: Float) {
        sendToTarget(targetPeerId, SyncMessage.SetVolumeCommand(targetPeerId, volume01.coerceIn(0f, 1f)))
    }

    fun sendPeerEq(targetPeerId: String, eq: StereoEqProfile) {
        sendToTarget(targetPeerId, SyncMessage.SetEqCommand(targetPeerId, eq))
    }

    fun sendPeerBalance(targetPeerId: String, balanceDb: Float) {
        sendToTarget(targetPeerId, SyncMessage.SetBalanceCommand(targetPeerId, balanceDb))
    }

    fun release() {
        stopAll()
        scope.cancel()
    }

    private fun broadcast(message: SyncMessage) {
        if (_state.value.role != SyncRole.HOST) return
        scope.launch {
            peerWriters.values.forEach { sendLine(it, message) }
        }
    }

    private fun sendToTarget(targetPeerId: String, message: SyncMessage) {
        if (_state.value.role != SyncRole.HOST) return
        scope.launch {
            if (targetPeerId == SyncMessage.BROADCAST_TARGET) {
                peerWriters.values.forEach { sendLine(it, message) }
            } else {
                peerWriters[targetPeerId]?.let { sendLine(it, message) }
            }
        }
    }

    private suspend fun runTcpHostServer() {
        val server = runCatching { ServerSocket(SyncMessage.DEFAULT_CONTROL_PORT) }.getOrElse { err ->
            _state.update { it.copy(statusText = "Host port error: ${err.message}") }
            return
        }
        serverSocket = server
        while (scope.isActive && !server.isClosed) {
            val socket = runCatching { server.accept() }.getOrNull() ?: break
            scope.launch { handleAcceptedPeer(socket) }
        }
    }

    private fun handleAcceptedPeer(socket: Socket) {
        var peerId: String? = null
        runCatching {
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))
            BufferedReader(InputStreamReader(socket.getInputStream())).useLines { lines ->
                for (line in lines) {
                    when (val msg = SyncCodec.decode(line)) {
                        is SyncMessage.Hello -> {
                            peerId = msg.peerId
                            peerSockets[msg.peerId] = socket
                            peerWriters[msg.peerId] = writer
                            upsertPeer(
                                ConnectedPeer(
                                    peerId = msg.peerId,
                                    deviceName = msg.deviceName,
                                    outputName = msg.outputName,
                                ),
                            )
                        }
                        is SyncMessage.PeerStatus -> {
                            upsertPeer(
                                ConnectedPeer(
                                    peerId = msg.peerId,
                                    deviceName = msg.deviceName,
                                    outputName = msg.outputName,
                                    volume01 = msg.volume01,
                                    balanceDb = msg.balanceDb,
                                    eqPresetName = msg.eqPresetName,
                                    driftMs = msg.driftMs,
                                    rttMs = msg.rttMs,
                                    isPlaying = msg.isPlaying,
                                ),
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
        peerId?.let { id ->
            peerWriters.remove(id)
            peerSockets.remove(id)
            _state.update { st -> st.copy(peers = st.peers.filterNot { it.peerId == id }) }
        }
        runCatching { socket.close() }
    }

    private fun upsertPeer(peer: ConnectedPeer) {
        _state.update { st ->
            val updated = st.peers.filterNot { it.peerId == peer.peerId } + peer
            st.copy(peers = updated.sortedBy { it.deviceName })
        }
    }

    private fun runUdpClockServer() {
        val sock = runCatching { DatagramSocket(SyncMessage.DEFAULT_CLOCK_PORT) }.getOrNull() ?: return
        udpSocket = sock
        val buf = ByteArray(512)
        while (!sock.isClosed) {
            val packet = DatagramPacket(buf, buf.size)
            runCatching { sock.receive(packet) }.getOrElse { break }
            val recvMs = SystemClock.elapsedRealtime()
            val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
            val ping = SyncCodec.decode(text) as? SyncMessage.ClockPing ?: continue
            val pong = SyncMessage.ClockPong(
                seq = ping.seq,
                clientSendMs = ping.clientSendMs,
                hostRecvMs = recvMs,
                hostSendMs = SystemClock.elapsedRealtime(),
            )
            val outBytes = SyncCodec.encode(pong).encodeToByteArray()
            val reply = DatagramPacket(outBytes, outBytes.size, packet.address, packet.port)
            runCatching { sock.send(reply) }
        }
    }

    private suspend fun runUdpClockProbes(host: String, clockPort: Int) {
        val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return
        val sock = runCatching { DatagramSocket().apply { soTimeout = 600 } }.getOrNull() ?: return
        udpSocket = sock
        val recvBuf = ByteArray(512)
        var seq = 0L

        while (scope.isActive && !sock.isClosed) {
            val t1 = SystemClock.elapsedRealtime()
            val payload = SyncCodec.encode(SyncMessage.ClockPing(++seq, t1)).encodeToByteArray()
            runCatching { sock.send(DatagramPacket(payload, payload.size, addr, clockPort)) }
            val reply = DatagramPacket(recvBuf, recvBuf.size)
            val got = runCatching { sock.receive(reply) }.isSuccess
            if (got) {
                val t4 = SystemClock.elapsedRealtime()
                val text = String(reply.data, 0, reply.length, Charsets.UTF_8)
                val pong = SyncCodec.decode(text) as? SyncMessage.ClockPong
                if (pong != null && pong.seq == seq) {
                    clockFilter.addMeasurement(pong.clientSendMs, pong.hostRecvMs, pong.hostSendMs, t4)
                    _state.update {
                        it.copy(clockOffsetMs = clockFilter.offsetMs, rttMs = clockFilter.bestRttMs)
                    }
                }
            }
            // Adaptive cadence: fast lock-in for the first 8 probes, then low-power 4 s steady state.
            delay(if (seq < 8) 500L else 4_000L)
        }
    }

    private suspend fun runClientStatusLoop(writer: BufferedWriter) {
        while (scope.isActive && _state.value.connected) {
            val (actualPosMs, isPlaying) = listener.queryPlaybackSnapshot()
            var driftMs = 0.0
            if (anchorActive && isPlaying) {
                val hostNow = clockFilter.toHostTimeMs(SystemClock.elapsedRealtime())
                val expectedPos = anchorPositionMs + (hostNow - anchorHostTimeMs)
                driftMs = (actualPosMs - expectedPos).toDouble()
                val action = DriftController.evaluate(driftMs, expectedPos)
                listener.onDriftAction(action, driftMs)
                _state.update { it.copy(currentDriftMs = driftMs) }
            }
            val (outputName, vol, balAndPreset) = listener.queryDeviceStatus()
            val status = SyncMessage.PeerStatus(
                peerId = localPeerId,
                deviceName = deviceName,
                outputName = outputName,
                volume01 = vol,
                balanceDb = balAndPreset.first,
                eqPresetName = balAndPreset.second,
                driftMs = driftMs,
                rttMs = if (clockFilter.bestRttMs == Long.MAX_VALUE) 0L else clockFilter.bestRttMs,
                isPlaying = isPlaying,
            )
            sendLine(writer, status)
            delay(1_000L)
        }
    }

    private fun handleClientMessage(msg: SyncMessage) {
        val matchesTarget = { t: String -> t == SyncMessage.BROADCAST_TARGET || t == localPeerId }
        when (msg) {
            is SyncMessage.PlayAtEpoch -> if (matchesTarget(msg.target)) {
                anchorHostTimeMs = msg.targetHostEpochMs
                anchorPositionMs = msg.positionMs
                anchorActive = true
                val localTarget = msg.targetHostEpochMs - Math.round(clockFilter.offsetMs)
                listener.onRemotePlayAtEpoch(msg.track, msg.positionMs, localTarget)
            }
            is SyncMessage.PauseCommand -> if (matchesTarget(msg.target)) {
                anchorActive = false
                listener.onRemotePause(msg.positionMs)
            }
            is SyncMessage.SeekCommand -> if (matchesTarget(msg.target)) {
                anchorHostTimeMs = msg.targetHostEpochMs
                anchorPositionMs = msg.positionMs
                val localTarget = msg.targetHostEpochMs - Math.round(clockFilter.offsetMs)
                listener.onRemoteSeek(msg.positionMs, localTarget)
            }
            is SyncMessage.SetVolumeCommand -> if (matchesTarget(msg.target)) {
                listener.onRemoteVolume(msg.volume01)
            }
            is SyncMessage.SetEqCommand -> if (matchesTarget(msg.target)) {
                listener.onRemoteEq(msg.eq)
            }
            is SyncMessage.SetBalanceCommand -> if (matchesTarget(msg.target)) {
                listener.onRemoteBalance(msg.balanceDb)
            }
            else -> Unit
        }
    }

    private fun sendLine(writer: BufferedWriter, message: SyncMessage) {
        runCatching {
            synchronized(writer) {
                writer.write(SyncCodec.encode(message))
                writer.newLine()
                writer.flush()
            }
        }
    }

    private fun registerNsd() {
        val mgr = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            serviceName = "yea-hear-$localPeerId"
            serviceType = SyncMessage.NSD_SERVICE_TYPE
            port = SyncMessage.DEFAULT_CONTROL_PORT
        }
        val regListener = object : NsdManager.RegistrationListener {
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) = Unit
        }
        registrationListener = regListener
        runCatching { mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, regListener) }
    }

    private fun unregisterNsd() {
        val mgr = nsdManager ?: return
        registrationListener?.let { runCatching { mgr.unregisterService(it) } }
        registrationListener = null
    }

    private fun startDiscovery() {
        val mgr = nsdManager ?: return
        val discListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String?) = Unit
            override fun onDiscoveryStopped(serviceType: String?) = Unit
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            override fun onServiceLost(service: NsdServiceInfo?) {
                val name = service?.serviceName ?: return
                _state.update { st -> st.copy(discoveredHosts = st.discoveredHosts.filterNot { it.serviceName == name }) }
            }
            override fun onServiceFound(service: NsdServiceInfo?) {
                if (service == null || service.serviceType != SyncMessage.NSD_SERVICE_TYPE) return
                if (service.serviceName.endsWith(localPeerId)) return
                @Suppress("DEPRECATION")
                runCatching {
                    mgr.resolveService(
                        service,
                        object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
                            override fun onServiceResolved(resolved: NsdServiceInfo?) {
                                val host = resolved?.host?.hostAddress ?: return
                                val entry = DiscoveredHost(resolved.serviceName, host, resolved.port)
                                _state.update { st ->
                                    val list = st.discoveredHosts.filterNot { it.serviceName == entry.serviceName } + entry
                                    st.copy(discoveredHosts = list)
                                }
                            }
                        },
                    )
                }
            }
        }
        discoveryListener = discListener
        runCatching { mgr.discoverServices(SyncMessage.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discListener) }
    }

    private fun stopDiscovery() {
        val mgr = nsdManager ?: return
        discoveryListener?.let { runCatching { mgr.stopServiceDiscovery(it) } }
        discoveryListener = null
    }

    private fun findLocalIpv4(): String = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList().asSequence() }
            .filterIsInstance<Inet4Address>()
            .mapNotNull { it.hostAddress }
            .firstOrNull() ?: "127.0.0.1"
    }.getOrDefault("127.0.0.1")
}
