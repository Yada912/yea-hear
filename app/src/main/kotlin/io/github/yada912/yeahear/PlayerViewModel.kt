package io.github.yada912.yeahear

import androidx.lifecycle.ViewModel
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.engine.YeaHearSystem

enum class PlayerTab(val label: String, val icon: String, val showInNav: Boolean = true) {
    HOME("Home", "home", true),
    NOW_PLAYING("Play", "play", true),
    SEARCH("Search", "search", true),
    EQ("EQ", "eq", true),
    SYNC("Sync", "wifi", true),
    SETTINGS("Config", "gear", false),
}

@UnstableApi
class PlayerViewModel(val system: YeaHearSystem) : ViewModel()
