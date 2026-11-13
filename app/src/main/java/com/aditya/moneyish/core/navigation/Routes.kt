package com.aditya.moneyish.core.navigation

/**
 * Top-level destinations. Only [HOME] is wired for Phase 0; the others get
 * their composables in later phases (activity 3, insights 4, outlook 5,
 * travel 7, capture 6, settings 8).
 */
object Routes {
    const val HOME = "home"
    const val ACTIVITY = "activity"
    const val INSIGHTS = "insights"
    const val MONEY_FLOW = "money_flow"
    const val OUTLOOK = "outlook"
    const val TRAVEL = "travel"
    const val CAPTURE = "capture"
    const val SETTINGS = "settings"
    const val SETTINGS_YOUR_MONEY = "settings/your_money"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_LOGGING = "settings/logging"
    const val SETTINGS_BANK_APPS = "settings/logging/bank_apps"
    const val SETTINGS_REMINDERS = "settings/reminders"
    const val SETTINGS_PRIVACY = "settings/privacy"
    const val SETTINGS_HELP = "settings/help"
}
