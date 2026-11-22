package com.aditya.moneyish.core.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
 * Lets the user choose which Spending Cap to display when placing a Bill Cap widget on the home screen.
 * Defaults to the pinned or first cap if 0 or 1 caps exist.
 */
class CapWidgetConfigureActivity : ComponentActivity() {

    private val goalRepository: GoalRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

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
            val caps = goalRepository.observeCaps().first()
            if (caps.size <= 1) {
                if (caps.isNotEmpty()) {
                    saveCapPref(caps.first().id)
                }
                finishSuccess()
            }
        }

        setContent {
            val caps by goalRepository.observeCaps().collectAsState(initial = emptyList())
            val currency by settingsRepository.observeHomeCurrency().collectAsState(initial = "INR")

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101014))
                    .padding(24.dp),
            ) {
                Text(
                    text = "Select Bill Cap for Widget",
                    color = Color(0xFFF2F2F4),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 16.dp),
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(caps) { cap ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF18181F), RoundedCornerShape(16.dp))
                                .clickable {
                                    saveCapPref(cap.id)
                                    finishSuccess()
                                }
                                .padding(16.dp),
                        ) {
                            Column {
                                Text(
                                    text = cap.categoryName,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Limit: ${Money.formatMinorWhole(cap.limitMinor, currency)}",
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

    private fun saveCapPref(capId: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CAP_PREFIX + appWidgetId, capId).apply()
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
        const val KEY_CAP_PREFIX = "cap_id_"
    }
}

