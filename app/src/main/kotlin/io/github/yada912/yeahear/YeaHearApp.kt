package io.github.yada912.yeahear

import android.app.Application
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.engine.YeaHearSystem

@UnstableApi
class YeaHearApp : Application() {
    lateinit var system: YeaHearSystem
        private set

    override fun onCreate() {
        super.onCreate()
        system = YeaHearSystem(this)
    }

    override fun onTerminate() {
        system.release()
        super.onTerminate()
    }
}
