package com.kasiel.player

import android.app.Application
import com.kasiel.player.playback.PlaybackService
import com.kasiel.player.widget.WidgetStore

class KasielApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Se o processo foi recriado sem o serviço, o widget não pode tentar controlar
        // uma fila que não existe mais. Os toques passam a abrir o app.
        if (!PlaybackService.isRunning) {
            val snapshot = WidgetStore.load(this)
            if (snapshot.active) {
                WidgetStore.save(this, snapshot.copy(active = false, isPlaying = false))
            }
        }
    }
}
