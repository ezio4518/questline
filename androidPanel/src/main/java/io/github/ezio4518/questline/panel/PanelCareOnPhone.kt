package io.github.ezio4518.questline.panel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import io.github.ezio4518.questline.core.analytics.Permission
import io.github.ezio4518.questline.core.analytics.PermissionAnswers
import io.github.ezio4518.questline.core.data.PanelCare
import io.github.ezio4518.questline.core.model.PanelHealth
import io.github.ezio4518.questline.core.model.PhoneBrand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/** Android calls it "Display over other apps". Only the user can give it, on a system screen. */
fun Context.canShowPanel(): Boolean = Settings.canDrawOverlays(this)

class PanelCareOnPhone(private val context: Context, private val answers: PermissionAnswers) :
    PanelCare {
    private val current = MutableStateFlow(PanelHealth(brand = PhoneBrand.of(Build.MANUFACTURER)))
    override val health: StateFlow<PanelHealth> = current.asStateFlow()

    override fun check() {
        val power = context.getSystemService(PowerManager::class.java)
        val health = current.updateAndGet {
            it.copy(
                isAllowed = context.canShowPanel(),
                isSpared = power.isIgnoringBatteryOptimizations(context.packageName)
            )
        }
        answers.found(Permission.OVERLAY, health.isAllowed)
        answers.found(Permission.BATTERY, health.isSpared)
    }

    override fun askToShow() {
        answers.asked(Permission.OVERLAY)
        open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
    }

    /** The page of the app. Its battery setting is there on every brand, unlike a page of its own. */
    override fun openBatterySettings() {
        current.update { it.copy(wasStopped = false) }
        answers.asked(Permission.BATTERY)
        open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
    }

    internal fun phoneStoppedIt() = current.update { it.copy(wasStopped = true) }

    private fun open(screen: String) {
        val intent = Intent(screen, Uri.fromParts("package", context.packageName, null))
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
