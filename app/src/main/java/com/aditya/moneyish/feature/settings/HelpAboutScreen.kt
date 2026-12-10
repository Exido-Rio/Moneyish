package com.aditya.moneyish.feature.settings

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.BuildConfig
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.BrandMark
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass

@Immutable
private data class HelpBullet(
    val lead: String? = null,
    val body: String,
)

@Composable
fun HelpAboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onReplayOnboarding: (() -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    var expandedKey by remember { mutableStateOf<String?>("screens") }

    fun toggle(key: String) {
        expandedKey = if (expandedKey == key) null else key
    }

    fun badgeBg(accent: Color): Color =
        accent.copy(alpha = if (isDark) 0.20f else 0.13f)

    fun badgeTint(darkTint: Color, lightTint: Color): Color =
        if (isDark) darkTint else lightTint

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background)),
    ) {
        SettingTopBar(title = "Help & about", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Identity & Trust Hero Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = glassSurfaceColor(colors.surface),
                border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(24.dp)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrandMark(size = 38.dp)
                        Column {
                            Text(
                                text = "Moneyish",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                fontSize = 20.sp,
                            )
                            Text(
                                text = "Your money, lowkey",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.income,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Text(
                        text = "An offline-first money tracker built to show what you can comfortably spend today — without bank logins, cloud accounts, or noise.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HelpTrustPill(text = "100% Offline", modifier = Modifier.weight(1f))
                        HelpTrustPill(text = "Encrypted Vault", modifier = Modifier.weight(1f))
                        HelpTrustPill(text = "Open Source", modifier = Modifier.weight(1f))
                    }
                }
            }

            // 1. Getting Around
            Column {
                SettingSectionHeader("Getting Around")
                SettingSectionCard {
                    SettingExpandableRow(
                        title = "The 4 screens & quick dock",
                        subtitle = "Home · Focus · Calendar · Insights",
                        icon = Icons.Rounded.TouchApp,
                        iconBgColor = badgeBg(Color(0xFF8B5CF6)),
                        iconTint = badgeTint(Color(0xFFC4B5FD), Color(0xFF6D28D9)),
                        expanded = expandedKey == "screens",
                        onToggle = { toggle("screens") },
                    ) {
                        HelpContentCard(
                            summary = "Moneyish keeps your four daily screens in a single swipeable dock, with Settings tucked in Home's top-right corner.",
                            points = listOf(
                                HelpBullet("Swipe or tap: ", "Swipe left or right between Home, Focus, Calendar, and Insights, or jump straight there from the floating dock."),
                                HelpBullet("Center + button: ", "Tap + from any screen to log an entry right where you are."),
                                HelpBullet("Fast repeat: ", "Long-press + to pick from your 3 most recent notes or payees."),
                                HelpBullet("Settings & Back: ", "Tap the gear button on the top-right of Home for Settings, or press system Back on any other tab to return Home."),
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Logging & editing transactions",
                        subtitle = "Flick-to-save keypad, categories & edits",
                        icon = Icons.Rounded.SwipeVertical,
                        iconBgColor = badgeBg(Color(0xFF10B981)),
                        iconTint = badgeTint(Color(0xFF6EE7B7), Color(0xFF047857)),
                        expanded = expandedKey == "logging",
                        onToggle = { toggle("logging") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Type an amount: ", "Tap +, enter the number, and optionally pick a category or quick-note chip."),
                                HelpBullet("Flick to save: ", "Flick the card DOWN to log an Expense, or flick UP to log Income — with an instant Undo option."),
                                HelpBullet("Custom categories: ", "Tap + New to create a category. Its icon suggests itself as you type (or tap the pencil to pick one), and you can swipe the curved color wheel."),
                                HelpBullet("Edit anytime: ", "Tap any saved transaction on Home, Calendar, or Breakdown to change its amount, date & time, category, One-off status, or delete it."),
                            ),
                        )
                    }
                }
            }

            // 2. Home & Daily Pace
            Column {
                SettingSectionHeader("Home & Daily Pace")
                SettingSectionCard {
                    SettingExpandableRow(
                        title = "Reading the Home screen",
                        subtitle = "Spend gauge, left-to-spend & next bill",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconBgColor = badgeBg(Color(0xFF06B6D4)),
                        iconTint = badgeTint(Color(0xFF67E8F9), Color(0xFF0E7490)),
                        expanded = expandedKey == "home_ui",
                        onToggle = { toggle("home_ui") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Monthly spend gauge: ", "The half-circle fan shows how much of your monthly budget is used so far, alongside a pace badge comparing spending to days elapsed."),
                                HelpBullet("Set your budget: ", "Tap the center of the gauge (or open Your money) to set or update your monthly budget."),
                                HelpBullet("Left-to-spend card: ", "Shows what remains until month-end, days left, your daily pace, and a bar tracking today's spending."),
                                HelpBullet("Top Spend & Next Bill: ", "See your highest spending category and next upcoming or overdue recurring bill at a glance."),
                                HelpBullet("Full breakdown: ", "Tap See all next to Recent (or the category overflow chip) to inspect every category and your biggest expenses."),
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Safe-to-Spend & One-off expenses",
                        subtitle = "How daily pace stays realistic",
                        icon = Icons.Rounded.AutoAwesome,
                        iconBgColor = badgeBg(Color(0xFF2ED8A3)),
                        iconTint = badgeTint(Color(0xFF6EE7B7), Color(0xFF047857)),
                        expanded = expandedKey == "safe_to_spend",
                        onToggle = { toggle("safe_to_spend") },
                    ) {
                        HelpContentCard(
                            summary = "Your daily allowance is designed so bills are covered first and numbers never over-promise.",
                            points = listOf(
                                HelpBullet("Unpaid bills reserved first: ", "Upcoming or overdue recurring bills due this month are set aside before dividing what is left."),
                                HelpBullet("Conservative rounding: ", "Today's allowance is rounded down to a whole unit so you never accidentally overspend."),
                                HelpBullet("Going over today: ", "If you spend past today's allowance, tomorrow's pace calmly recalculates from what remains in the month."),
                                HelpBullet("One-off expenses: ", "Mark unusual or large one-time purchases as One-off inside the transaction editor so they don't distort your daily pace or Home gauge — they still count in Cash Flow and Net Worth."),
                            ),
                        )
                    }
                }
            }

            // 3. Plan & Understand
            Column {
                SettingSectionHeader("Plan & Understand")
                SettingSectionCard {
                    SettingExpandableRow(
                        title = "Control: Goals, Caps & Streaks",
                        subtitle = "Pin up to 3 priorities to your board",
                        icon = Icons.Rounded.PushPin,
                        iconBgColor = badgeBg(Color(0xFFF59E0B)),
                        iconTint = badgeTint(Color(0xFFFCD34D), Color(0xFFB45309)),
                        expanded = expandedKey == "control",
                        onToggle = { toggle("control") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Four focus tools: ", "Track Savings Goals, monthly Category Caps, Spending Habits, and Quit Trackers (days clean & money saved)."),
                                HelpBullet("Pin your top 3: ", "Pin up to 3 items so they appear on your main Control board and inside Insights."),
                                HelpBullet("Quick updates: ", "Use quick-add chips on Goals to contribute in one tap, or long-press any card (or tap Edit) to reorder and swap pinned items."),
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Activity Calendar",
                        subtitle = "Spend bubbles, no-spend rings & day timeline",
                        icon = Icons.Rounded.CalendarMonth,
                        iconBgColor = badgeBg(Color(0xFF6366F1)),
                        iconTint = badgeTint(Color(0xFFA5B4FC), Color(0xFF4338CA)),
                        expanded = expandedKey == "calendar",
                        onToggle = { toggle("calendar") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Color-coded days: ", "Filled circles mark days with spending, colored by your main category that day. The deep purple circle highlights your highest-spend day of the month."),
                                HelpBullet("No-spend rings: ", "Past days with zero spending show a mint ring and add to your monthly no-spend banner."),
                                HelpBullet("Payment bubbles & timeline: ", "Below the calendar, larger bubbles represent bigger payments. Tap any bubble to edit, or tap a date (or tap a selected spend day again) to swipe through the full Day Timeline."),
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Insights & Money Flow",
                        subtitle = "Cash flow, net worth runway & ribbon chart",
                        icon = Icons.Rounded.Insights,
                        iconBgColor = badgeBg(Color(0xFFEC4899)),
                        iconTint = badgeTint(Color(0xFFF9A8D4), Color(0xFFBE185D)),
                        expanded = expandedKey == "insights",
                        onToggle = { toggle("insights") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Week, Month & Year: ", "Switch between W, M, and Y at the top of Insights and step backward or forward through past periods."),
                                HelpBullet("Cash Flow & Where it went: ", "Compare money in vs money out, and flip Hide one-offs to see regular spending without one-time spikes."),
                                HelpBullet("Net Worth & Runway: ", "Tracks your opening balance plus all income minus spending, and estimates how many months your net worth could last at your current pace."),
                                HelpBullet("Money Flow chart: ", "Tap Money Flow inside Where it went to see ribbons connecting income to categories and top spends. Toggle Live/Demo or amount/%, swipe between months, or export a shareable card image."),
                            ),
                        )
                    }
                }
            }

            // 4. Customize, Bills & Widgets
            Column {
                SettingSectionHeader("Customize, Bills & Widgets")
                SettingSectionCard {
                    SettingExpandableRow(
                        title = if (com.aditya.moneyish.core.design.LIQUID_GLASS_FEATURE_ENABLED) {
                            "Themes, currency & Liquid Glass"
                        } else {
                            "Themes, currency & language"
                        },
                        subtitle = if (com.aditya.moneyish.core.design.LIQUID_GLASS_FEATURE_ENABLED) {
                            "Dark, Light, System & optical glass styling"
                        } else {
                            "Dark, Light, System & home currency"
                        },
                        icon = Icons.Rounded.Palette,
                        iconBgColor = badgeBg(Color(0xFF2DD4BF)),
                        iconTint = badgeTint(Color(0xFF5EEAD4), Color(0xFF0F766E)),
                        expanded = expandedKey == "appearance",
                        onToggle = { toggle("appearance") },
                    ) {
                        HelpContentCard(
                            points = buildList {
                                add(HelpBullet("Themes & currency: ", "Pick Match system, Light, or Dark in How it looks, along with your preferred currency (INR, USD, EUR, GBP, and more)."))
                                if (com.aditya.moneyish.core.design.LIQUID_GLASS_FEATURE_ENABLED) {
                                    add(HelpBullet("Liquid Glass UI: ", "Enable translucent blurred cards and floating dock with Pure, Silk Glow, or Aurora backdrops, Subtle / Balanced / Crystal presets, and an optional battery mode."))
                                } else {
                                    add(HelpBullet("Liquid Glass UI (Coming later): ", "Experimental translucent glass styling is currently paused in the UI while it is refined to focus on floating controls."))
                                }
                                add(HelpBullet("Opening balance & accounts: ", "Set your starting balance, monthly budget, recurring bills, and custom categories anytime in Your money."))
                            },
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Bill reminders & home widgets",
                        subtitle = "Due alerts, Mark Paid & widget privacy",
                        icon = Icons.Rounded.NotificationsActive,
                        iconBgColor = badgeBg(Color(0xFFF87171)),
                        iconTint = badgeTint(Color(0xFFFCA5A5), Color(0xFFB91C1C)),
                        expanded = expandedKey == "reminders_widgets",
                        onToggle = { toggle("reminders_widgets") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Recurring bills: ", "Add monthly bills with their due day. Mark them paid from the Next Bill card (with Undo) or from a reminder notification."),
                                HelpBullet("Flexible alerts: ", "In Reminders & widgets, choose 0–7 days notice before due dates and whether to be reminded if a bill is late."),
                                HelpBullet("Home screen widgets: ", "Pin widgets for Left to spend, Remaining & Next bill, Goals, Bill Cap, Clean streak, or Focus List."),
                                HelpBullet("Hide widget numbers: ", "Turn on Hide amounts on widgets to mask rupee/dollar figures on your home screen while keeping progress rings visible."),
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Auto-capture & duplicate review",
                        subtitle = "Local notification parsing & 1-tap conflict pills",
                        icon = Icons.Rounded.AutoAwesome,
                        iconBgColor = badgeBg(Color(0xFFF59E0B)),
                        iconTint = badgeTint(Color(0xFFFCD34D), Color(0xFFB45309)),
                        expanded = expandedKey == "auto_capture",
                        onToggle = { toggle("auto_capture") },
                    ) {
                        HelpContentCard(
                            summary = "Auto-capture reads payment alerts locally on your phone with zero cloud calls.",
                            points = listOf(
                                HelpBullet("Pick only needed apps: ", "Choose which UPI or banking apps Moneyish listens to under Settings → Auto-capture payments."),
                                HelpBullet("Watch for multi-app duplicates: ", "Because parsing relies on local notifications/SMS, getting alerts from both a UPI app and your bank for the same transfer can occasionally create duplicates or miss unusual formats."),
                                HelpBullet("1-tap review on Home: ", "Matching amounts within 3 minutes or opposite-direction alerts are flagged as Possible duplicate or Self-transfer? right under the Recent row so you can Keep both, Exclude, or Remove."),
                                HelpBullet("Parser Tester & cleanup: ", "Test any sample notification or run Clean notes inside Logging faster to tidy older captured titles."),
                            ),
                        )
                    }
                }
            }

            // 5. Privacy, Security & Backups
            Column {
                SettingSectionHeader("Privacy, Security & Backups")
                SettingSectionCard {
                    SettingExpandableRow(
                        title = "100% offline & encrypted vault",
                        subtitle = "No internet permission, Keystore & App Lock",
                        icon = Icons.Rounded.Lock,
                        iconBgColor = badgeBg(Color(0xFFA78BFA)),
                        iconTint = badgeTint(Color(0xFFC4B5FD), Color(0xFF6D28D9)),
                        expanded = expandedKey == "vault",
                        onToggle = { toggle("vault") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("No network access: ", "Moneyish does not declare Android's INTERNET permission — it physically cannot send your data anywhere."),
                                HelpBullet("Hardware-backed encryption: ", "All transactions, budgets, and goals live inside an encrypted SQLCipher database locked by a key in Android Keystore, with system cloud backup disabled."),
                                HelpBullet("App lock: ", "Require your device PIN, pattern, or biometrics in Settings — immediately, or after 1, 2, or 5 minutes away."),
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Auto-backups & moving phones",
                        subtitle = "Encrypted local snapshots vs JSON transfer",
                        icon = Icons.Rounded.Backup,
                        iconBgColor = badgeBg(Color(0xFF38BDF8)),
                        iconTint = badgeTint(Color(0xFF7DD3FC), Color(0xFF0369A1)),
                        expanded = expandedKey == "backups",
                        onToggle = { toggle("backups") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Automatic daily backups: ", "Keeps up to 3 rolling hardware-encrypted snapshots (.mbak, AES-256-GCM) locally on this phone so you can restore recent state from Settings → Data backup."),
                                HelpBullet("Moving to a new phone: ", "Tap Export JSON file to save a portable backup, transfer it to your new phone, and use Restore from JSON file (which replaces existing records cleanly)."),
                            ),
                            tip = "JSON exports are plain readable files so any phone can open them — store your exported file somewhere safe and delete temporary copies once restored.",
                        )
                    }
                }
            }

            // 6. About Moneyish
            Column {
                SettingSectionHeader("About Moneyish")
                SettingSectionCard {
                    SettingRow(
                        title = "App version",
                        subtitle = "${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) • 100% Offline",
                        icon = Icons.Rounded.Info,
                        iconBgColor = badgeBg(Color(0xFF6366F1)),
                        iconTint = badgeTint(Color(0xFFA5B4FC), Color(0xFF4338CA)),
                        showChevron = false,
                        onClick = null,
                    )
                    if (onReplayOnboarding != null) {
                        SettingDivider(startIndent = 66.dp)
                        SettingRow(
                            title = "Welcome tour",
                            subtitle = "Replay setup & quick-start guide",
                            icon = Icons.Rounded.PlayCircle,
                            iconBgColor = badgeBg(Color(0xFF2ED8A3)),
                            iconTint = badgeTint(Color(0xFF6EE7B7), Color(0xFF047857)),
                            showChevron = true,
                            onClick = onReplayOnboarding,
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Open-source license",
                        subtitle = "GNU General Public License v3.0",
                        icon = Icons.Rounded.Gavel,
                        iconBgColor = badgeBg(Color(0xFF10B981)),
                        iconTint = badgeTint(Color(0xFF6EE7B7), Color(0xFF047857)),
                        expanded = expandedKey == "license",
                        onToggle = { toggle("license") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Free & open source: ", "Moneyish is released under GPL-3.0 (or later)."),
                                HelpBullet("Transparent by design: ", "Anyone can inspect, audit, modify, and build the source code."),
                                HelpBullet("No catch: ", "No ads, no subscriptions, and no hidden monetization."),
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Privacy promise",
                        subtitle = "Zero accounts, zero analytics, zero trackers",
                        icon = Icons.Rounded.VerifiedUser,
                        iconBgColor = badgeBg(Color(0xFF14B8A6)),
                        iconTint = badgeTint(Color(0xFF5EEAD4), Color(0xFF0F766E)),
                        expanded = expandedKey == "privacy",
                        onToggle = { toggle("privacy") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                HelpBullet("Nothing collected: ", "Moneyish never collects, tracks, or uploads personal or financial activity."),
                                HelpBullet("Offline forever: ", "Zero INTERNET permission in AndroidManifest.xml."),
                                HelpBullet("You stay in control: ", "Data leaves your phone only when you explicitly export a backup or share an image card."),
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(115.dp))
        }
    }
}

@Composable
private fun HelpTrustPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isGlass) colors.surfaceHigh.copy(alpha = 0.55f) else colors.surfaceHigh,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun HelpContentCard(
    points: List<HelpBullet>,
    modifier: Modifier = Modifier,
    summary: String? = null,
    tip: String? = null,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isGlass) {
            colors.surfaceHigh.copy(alpha = 0.44f)
        } else {
            colors.surfaceHigh.copy(alpha = if (isDark) 0.56f else 0.72f)
        },
        border = BorderStroke(0.75.dp, colors.surfaceHigh),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (summary != null) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }

            points.forEach { bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(colors.income),
                    )
                    Text(
                        text = buildAnnotatedString {
                            if (bullet.lead != null) {
                                withStyle(
                                    SpanStyle(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                ) {
                                    append(bullet.lead)
                                }
                            }
                            withStyle(
                                SpanStyle(
                                    color = colors.textSecondary,
                                ),
                            ) {
                                append(bullet.body)
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (tip != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.income.copy(alpha = if (isDark) 0.12f else 0.10f),
                    border = BorderStroke(0.75.dp, colors.income.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Help & About - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HelpAboutScreenDarkPreview() {
    MoneyishTheme(themeMode = "DARK") {
        HelpAboutScreen(onBack = {})
    }
}

@Preview(
    name = "Help & About - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
)
@Composable
private fun HelpAboutScreenLightPreview() {
    MoneyishTheme(themeMode = "LIGHT") {
        HelpAboutScreen(onBack = {})
    }
}

@Preview(
    name = "Help & About - Liquid Glass",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HelpAboutScreenGlassPreview() {
    MoneyishTheme(themeMode = "DARK", isLiquidGlassEnabled = true) {
        HelpAboutScreen(onBack = {})
    }
}
