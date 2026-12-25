package io.github.ezio4518.questline.panel

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.ezio4518.questline.core.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Brings the panel back after a restart of the phone and after an update of the app. */
class PanelStarter :
    BroadcastReceiver(),
    KoinComponent {
    private val settings: SettingsRepository by inject()
    private val scope: CoroutineScope by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                if (settings.settings.first().panel.isOn && context.canShowPanel()) {
                    PanelService.start(context)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
