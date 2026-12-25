package com.example.motionwakesleep

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.service.notification.Condition
import android.service.notification.ZenDeviceEffects
import android.service.notification.ZenPolicy

object SleepModeController {
    private const val PREFS = "motion_wake_prefs"
    private const val KEY_RULE_ID = "sleep_rule_id"
    private val CONDITION_URI: Uri = Uri.parse("condition://com.example.motionwakesleep/sleep")

    fun ensureRule(context: Context): String? {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return null

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_RULE_ID, null)
        if (existing != null && nm.getAutomaticZenRule(existing) != null) {
            return existing
        }

        val zenPolicy = ZenPolicy.Builder()
            .allowAlarms(true)
            .allowRepeatCallers(true)
            .build()

        val deviceEffects = ZenDeviceEffects.Builder()
            .setShouldDisplayGrayscale(true)
            .setShouldDimWallpaper(true)
            .setShouldUseNightMode(true)
            .setShouldSuppressAmbientDisplay(true)
            .build()

        val rule = AutomaticZenRule.Builder("Motion Sleep", CONDITION_URI)
            .setOwner(ComponentName(context, MotionWakeService::class.java))
            .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            .setZenPolicy(zenPolicy)
            .setDeviceEffects(deviceEffects)
            .setEnabled(true)
            .build()

        val newId = nm.addAutomaticZenRule(rule)
        prefs.edit().putString(KEY_RULE_ID, newId).apply()
        return newId
    }

    fun setSleepActive(context: Context, active: Boolean) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return

        val ruleId = ensureRule(context) ?: return
        val state = if (active) Condition.STATE_TRUE else Condition.STATE_FALSE
        val summary = if (active) "Sleeping until motion" else "Awake (motion detected)"
        nm.setAutomaticZenRuleState(ruleId, Condition(CONDITION_URI, summary, state))
    }
}
