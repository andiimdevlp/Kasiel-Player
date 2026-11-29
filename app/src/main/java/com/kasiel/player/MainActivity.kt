package com.kasiel.player

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kasiel.player.data.update.UpdateNotifier
import com.kasiel.player.data.update.UpdateUiBus
import com.kasiel.player.ui.KasielAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleUpdateIntent(intent)
        setContent {
            KasielAppRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateIntent(intent)
    }

    private fun handleUpdateIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateNotifier.EXTRA_SHOW_UPDATE, false) == true) {
            UpdateUiBus.requestShow()
            intent.removeExtra(UpdateNotifier.EXTRA_SHOW_UPDATE)
        }
    }
}
