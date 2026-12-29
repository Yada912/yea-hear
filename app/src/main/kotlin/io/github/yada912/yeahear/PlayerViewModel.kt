package io.github.yada912.yeahear

import androidx.lifecycle.ViewModel
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.engine.YeaHearSystem

enum class PlayerTab(val label: String, val icon: String) {
    NOW_PLAYING("Play", "play"),
    EQ("EQ", "eq"),
    SEARCH("Search", "search"),
    SYNC("Sync", "wifi"),
    SETTINGS("Config", "gear"),
}

@UnstableApi
class PlayerViewModel(val system: YeaHearSystem) : ViewModel()
