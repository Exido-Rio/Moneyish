package com.aditya.moneyish.core.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.aditya.moneyish.core.data.GoalRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Lets the user choose whether a Goal widget follows the pinned Focus goal automatically
 * or stays locked to one specific goal. Defaults to Follow Pinned (Auto) when 0 or 1 goals exist.
 */
class GoalWidgetConfigureActivity : ComponentActivity() {

    private val goalRepository: GoalRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var showPicker by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        lifecycleScope.launch {
            val goals = goalRepository.observeGoals().first()
            if (goals.size <= 1) {
                saveGoalPref(VALUE_AUTO_PINNED)
                finishSuccess()
            } else {
                showPicker = true
            }
        }

        setContent {
            val goals by goalRepository.observeGoals().collectAsState(initial = emptyList())
            val boardOrder by goalRepository.observeBoardOrder().collectAsState(initial = emptyList())
            val currency by settingsRepository.observeHomeCurrency().collectAsState(initial = "INR")
            val existingSelection = remember(appWidgetId) {
                getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_GOAL_PREFIX + appWidgetId, null)
            }
            val isAutoSelected = existingSelection.isNullOrBlank() || existingSelection == VALUE_AUTO_PINNED
            val primaryGoal = remember(goals, boardOrder) {
                WidgetUpdater.selectPrimaryGoal(goals, boardOrder)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101014))
                    .systemBarsPadding(),
            ) {
                if (showPicker) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                    ) {
                        Text(
                            text = "Goal Widget",
                            color = Color(0xFFF2F2F4),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Follow your pinned Focus goal automatically or lock this widget to one goal.",
                            color = Color(0xFF8A8A93),
                            fontSize = 13.5.sp,
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            item(key = VALUE_AUTO_PINNED) {
                                val accent = Color(0xFFB79CFF)
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF1B1726),
                                    border = BorderStroke(
                                        width = if (isAutoSelected) 1.5.dp else 1.dp,
                                        color = if (isAutoSelected) accent else Color(0xFF342C4A),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            saveGoalPref(VALUE_AUTO_PINNED)
                                            finishSuccess()
                                        },
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Follow Pinned (Auto)",
                                                color = Color.White,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = accent.copy(alpha = 0.2f),
                                            ) {
                                                Text(
                                                    text = if (isAutoSelected && existingSelection != null) "Current" else "Default",
                                                    color = accent,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (primaryGoal != null) {
                                                "Currently showing ${primaryGoal.name}. Updates whenever you pin or reorder goals in Focus."
                                            } else {
                                                "Updates automatically whenever you pin or reorder goals in Focus."
                                            },
                                            color = Color(0xFFB4B2C2),
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }

                            item(key = "section_specific") {
                                Text(
                                    text = "OR LOCK TO ONE GOAL",
                                    color = Color(0xFF8A8A93),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }

                            items(goals, key = { it.id }) { goal ->
                                val isSelected = existingSelection == goal.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF18181F),
                                    border = if (isSelected) {
                                        BorderStroke(1.25.dp, Color(0xFFB79CFF))
                                    } else {
                                        BorderStroke(0.75.dp, Color(0xFF26262F))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            saveGoalPref(goal.id)
                                            finishSuccess()
                                        },
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = goal.name,
                                                color = Color.White,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (goal.isPinned) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0xFFB79CFF).copy(alpha = 0.16f),
                                                    ) {
                                                        Text(
                                                            text = "Pinned",
                                                            color = Color(0xFFB79CFF),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                }
                                                if (isSelected) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0xFF26262F),
                                                    ) {
                                                        Text(
                                                            text = "Current",
                                                            color = Color.White,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${Money.formatMinorWhole(goal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)} (${goal.progressPercent}%)",
                                            color = Color(0xFF8A8A93),
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun saveGoalPref(goalId: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GOAL_PREFIX + appWidgetId, goalId).apply()
    }

    private fun finishSuccess() {
        WidgetUpdater.updateAll(this)
        val resultValue = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultValue)
        finish()
    }

    companion object {
        const val PREFS_NAME = "moneyish_widget_prefs"
        const val KEY_GOAL_PREFIX = "goal_id_"
        const val VALUE_AUTO_PINNED = "__AUTO_PINNED__"
    }
}
