// MainActivity.kt
package com.example.test.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {

    private lateinit var database: AppDatabase
    private val appStartTime = System.currentTimeMillis() // Засекаем старт программы
    private val startHeartRate = 60 // Начальный пульс для расчетов

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Инициализация базы данных
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java, "meltdown_db"
        ).fallbackToDestructiveMigration().build()

        setContent {
            var currentScreen by remember { mutableStateOf(AppScreen.MONITOR) }
            var isCoolingDown by remember { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                Crossfade(targetState = currentScreen, animationSpec = tween(700), label = "ScreenTransition") { screen ->
                    when (screen) {
                        AppScreen.MONITOR -> MonitorScreen(
                            isCoolingDown = isCoolingDown,
                            onNavigateToSafePlace = { currentScreen = AppScreen.NAVIGATION },
                            onTriggerEmergency = { triggerHr, history ->
                                saveEventToDatabase(triggerHr, history)
                            }
                        )
                        AppScreen.NAVIGATION -> NavigationScreen(
                            onNavigationComplete = {
                                isCoolingDown = true
                                currentScreen = AppScreen.MONITOR
                            }
                        )
                    }
                }
            }
        }
    }

    private fun saveEventToDatabase(currentHr: Int, history: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val dao = database.meltdownDao()

            val maxSession = dao.getMaxSessionId() ?: 0
            val currentSession = maxSession + 1

            val secondsPassed = (System.currentTimeMillis() - appStartTime) / 1000
            val risk = if (currentHr >= 100) "High" else "Medium"
            val changePercent = ((currentHr - startHeartRate) / startHeartRate.toFloat()) * 100f

            // Координаты Астаны (центр города + случайный разброс)
            val fakeLat = 51.1282 + Random.nextDouble(-0.03, 0.03)
            val fakeLon = 71.4304 + Random.nextDouble(-0.03, 0.03)

            val event = MeltdownEntity(
                sessionId = currentSession,
                secondsSinceAppStart = secondsPassed,
                heartRate = currentHr,
                riskLevel = risk,
                startHr = startHeartRate,
                endHr = currentHr,
                hrChangePercent = changePercent,
                latitude = fakeLat,
                longitude = fakeLon,
                realTimestamp = System.currentTimeMillis(),
                hrHistory = history // Сохраняем массив пульса
            )

            dao.insert(event)
            sendTelegramAlert(event)
        }
    }
}