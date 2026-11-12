package com.aditya.moneyish

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.navigation.MoneyishNavHost
import com.aditya.moneyish.core.widget.WidgetUpdater

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoneyishTheme {
                MoneyishNavHost(navController = rememberNavController())
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WidgetUpdater.updateAll(this)
    }
}
