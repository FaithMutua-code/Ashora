package com.timer.ashora.notifications

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import androidx.annotation.RequiresApi
import com.timer.ashora.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether Android currently lets Ashora switch Do Not Disturb on. */
enum class FocusDndAccess { GRANTED, MISSING }

data class FocusDndStatus(
    val access: FocusDndAccess = FocusDndAccess.MISSING,
    val active: Boolean = false,
)

/**
 * Ashora's own Do Not Disturb integration.
 *
 * Android 15 no longer lets an app flip the global Do Not Disturb switch, so from
 * there Ashora adds an app-associated automatic rule and lets Android combine it
 * with whatever the user already set up. Older versions use the notification
 * policy filter instead, remembering the previous filter so it can go back.
 *
 * Ashora only ever switches off the rule or filter it switched on itself. A mode
 * the user had on before a session, or turned on during one, is left alone, and
 * emergency alerts are never affected.
 */
class FocusDnd(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _status = MutableStateFlow(FocusDndStatus())
    val status: StateFlow<FocusDndStatus> = _status.asStateFlow()

    private val manager: NotificationManager?
        get() = context.getSystemService(NotificationManager::class.java)

    /** Android 15 requires an automatic rule; older versions still allow the filter. */
    private val usesRule: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    fun hasAccess(): Boolean {
        val manager = manager ?: return false
        return runCatching { manager.isNotificationPolicyAccessGranted }.getOrDefault(false)
    }

    /** Opens the Android screen where notification policy access is granted. */
    fun accessIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    fun refresh() {
        val access = if (hasAccess()) FocusDndAccess.GRANTED else FocusDndAccess.MISSING
        val active = if (access == FocusDndAccess.MISSING) {
            false
        } else if (usesRule) {
            ruleActive()
        } else {
            prefs.getBoolean(KEY_FILTER_SET, false) && filterIsAlarms()
        }
        _status.value = FocusDndStatus(access = access, active = active)
    }

    /** Switches Ashora's rule on. False when Android did not grant the change. */
    fun activate(): Boolean {
        if (!hasAccess()) {
            refresh()
            return false
        }
        val activated = if (usesRule) activateRule() else activateFilter()
        refresh()
        return activated
    }

    /** Switches off only the rule or filter that Ashora itself switched on. */
    fun deactivate() {
        if (usesRule) deactivateRule() else restoreFilter()
        refresh()
    }

    // region Android 15 and later: an app-associated automatic rule

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun ruleActive(): Boolean {
        val manager = manager ?: return false
        val id = prefs.getString(KEY_RULE_ID, null) ?: return false
        return runCatching {
            manager.getAutomaticZenRuleState(id) == Condition.STATE_TRUE
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun activateRule(): Boolean {
        val manager = manager ?: return false
        val stored = prefs.getString(KEY_RULE_ID, null)
        if (stored != null) {
            val known = runCatching { manager.automaticZenRules.containsKey(stored) }
                .getOrDefault(false)
            if (known) {
                return runCatching {
                    manager.setAutomaticZenRuleState(stored, condition(Condition.STATE_TRUE))
                }.isSuccess
            }
            prefs.edit().remove(KEY_RULE_ID).apply()
        }
        val id = runCatching { manager.addAutomaticZenRule(focusRule()) }.getOrNull()
            ?: return false
        prefs.edit().putString(KEY_RULE_ID, id).apply()
        return runCatching {
            manager.setAutomaticZenRuleState(id, condition(Condition.STATE_TRUE))
        }.isSuccess
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun focusRule(): AutomaticZenRule = AutomaticZenRule
        .Builder(RULE_NAME, conditionUri())
        .setConfigurationActivity(ComponentName(context, MainActivity::class.java))
        .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        .setZenPolicy(
            ZenPolicy.Builder()
                .disallowAllSounds()
                .allowAlarms(true)
                .allowSystem(true)
                .build(),
        )
        .setEnabled(true)
        .build()

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun deactivateRule() {
        val id = prefs.getString(KEY_RULE_ID, null) ?: return
        prefs.edit().remove(KEY_RULE_ID).apply()
        val manager = manager ?: return
        if (!hasAccess()) return
        runCatching {
            manager.setAutomaticZenRuleState(id, condition(Condition.STATE_FALSE))
        }
        runCatching { manager.removeAutomaticZenRule(id) }
    }

    private fun condition(state: Int): Condition = Condition(conditionUri(), RULE_NAME, state)

    private fun conditionUri(): Uri =
        Uri.parse("${Condition.SCHEME}://${context.packageName}/focus")

    // endregion

    // region Older Android: the notification policy filter, put back afterwards

    private fun activateFilter(): Boolean {
        val manager = manager ?: return false
        if (prefs.getBoolean(KEY_FILTER_SET, false)) {
            // Access may have been revoked since; start over from a clean record.
            if (filterIsAlarms()) return true
            prefs.edit().remove(KEY_FILTER_SET).remove(KEY_PREVIOUS_FILTER).apply()
        }
        val current = runCatching { manager.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
        // Any Do Not Disturb mode the user already has on is left exactly as it is.
        if (current != NotificationManager.INTERRUPTION_FILTER_ALL) return true
        val applied = runCatching {
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        }.isSuccess
        if (applied) {
            prefs.edit()
                .putInt(KEY_PREVIOUS_FILTER, current)
                .putBoolean(KEY_FILTER_SET, true)
                .apply()
        }
        return applied
    }

    private fun filterIsAlarms(): Boolean {
        val manager = manager ?: return false
        return runCatching { manager.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL) ==
            NotificationManager.INTERRUPTION_FILTER_ALARMS
    }

    private fun restoreFilter() {
        if (!prefs.getBoolean(KEY_FILTER_SET, false)) return
        val previous = prefs.getInt(KEY_PREVIOUS_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
        prefs.edit().remove(KEY_FILTER_SET).remove(KEY_PREVIOUS_FILTER).apply()
        val manager = manager ?: return
        if (!hasAccess()) return
        val current = runCatching { manager.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
        // Someone picked another mode during the session; leave their choice alone.
        if (current != NotificationManager.INTERRUPTION_FILTER_ALARMS) return
        runCatching { manager.setInterruptionFilter(previous) }
    }

    // endregion

    companion object {
        private const val PREFS = "ashora_dnd"
        private const val KEY_RULE_ID = "rule_id"
        private const val KEY_FILTER_SET = "filter_set"
        private const val KEY_PREVIOUS_FILTER = "previous_filter"
        private const val RULE_NAME = "Ashora focus session"
    }
}
