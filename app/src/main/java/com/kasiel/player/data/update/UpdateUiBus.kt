package com.kasiel.player.data.update

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Bridges the notification tap (Activity intent) and Compose. */
object UpdateUiBus {

    private val _show = MutableStateFlow(false)
    val show: StateFlow<Boolean> = _show.asStateFlow()

    fun requestShow() {
        _show.value = true
    }

    fun consume() {
        _show.value = false
    }
}
