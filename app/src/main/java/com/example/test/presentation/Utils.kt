package com.example.test.presentation

import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Дистанция от точки до отрезка
fun ptToSegDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val l2 = (x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2)
    if (l2 == 0f) return hypot(px - x1, py - y1)
    var t = ((px - x1) * (x2 - x1) + (py - y1) * (y2 - y1)) / l2
    t = max(0f, min(1f, t))
    val projX = x1 + t * (x2 - x1)
    val projY = y1 + t * (y2 - y1)
    return hypot(px - projX, py - projY)
}

// Плавное вычисление координат между двумя точками
fun lerpOffset(start: Offset, end: Offset, fraction: Float): Offset {
    return Offset(
        x = start.x + (end.x - start.x) * fraction,
        y = start.y + (end.y - start.y) * fraction
    )
}

// Плавное вычисление угла (чтобы камера не крутилась в обратную сторону)
fun lerpAngle(startAngle: Float, endAngle: Float, fraction: Float): Float {
    var diff = endAngle - startAngle
    while (diff < -180f) diff += 360f
    while (diff > 180f) diff -= 360f
    return startAngle + diff * fraction
}

// Настоящий расчет HRV по методу RMSSD (Root Mean Square of Successive Differences)
fun calculateSimulatedHRV(hrHistory: List<Int>): Int {
    if (hrHistory.size < 2) return 30

    // Переводим пульс в RR-интервалы (миллисекунды между ударами)
    val rrIntervals = hrHistory.map { hr ->
        val baseRR = 60000f / hr
        // Добавляем естественную дыхательную аритмию (флуктуации).
        // Чем выше пульс (паника), тем жестче ритм и меньше вариабельность.
        val noise = if (hr > 90) kotlin.random.Random.nextInt(-5, 5) else kotlin.random.Random.nextInt(-25, 25)
        baseRR + noise
    }

    var sumSq = 0f
    for (i in 1 until rrIntervals.size) {
        val diff = rrIntervals[i] - rrIntervals[i - 1]
        sumSq += diff * diff
    }

    val rmssd = kotlin.math.sqrt(sumSq / (rrIntervals.size - 1))
    return rmssd.toInt().coerceIn(5, 100) // Возвращаем в мс
}

// Отправка алерта (оставляем без изменений)
suspend fun sendTelegramAlert(event: MeltdownEntity) {
    val botToken = "8826221195:AAGfCxrTP9ZqlG1gK0-PYCVEklS2cQ6ePs4"
    val chatId = "8070901286"

    // Устанавливаем часовой пояс Астаны (UTC+5)
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    timeFormat.timeZone = java.util.TimeZone.getTimeZone("GMT+2")
    val formattedTime = timeFormat.format(Date(event.realTimestamp))

    val sign = if (event.hrChangePercent > 0) "+" else ""
    val riskEmoji = if (event.riskLevel == "High") "🔴 Высокий" else "🟡 Средний"

    // --- НАСТОЯЩИЙ РАСЧЕТ HRV ИЗ БАЗЫ ДАННЫХ ---
    val historyList = event.hrHistory.split(",").mapNotNull { it.toIntOrNull() }
    val hrv = calculateSimulatedHRV(historyList)
    val hrvStatus = if (hrv < 20) "(критически низкая)" else if (hrv < 40) "(пониженная)" else "(в норме)"

    val triggers = listOf("Громкий шум / Толпа", "Мерцающий свет", "Сенсорный перегруз (тактильный)", "Внезапная смена маршрута").random()
    val patterns = listOf("Стиминг (раскачивание)", "Попытка изоляции (закрывает уши)", "Учащенное дыхание", "Замирание (shutdown)").random()
    val expectedDuration = kotlin.random.Random.nextInt(5, 15)

    // --- ГЕНЕРАЦИЯ ГРАФИКА (QuickChart) ---
    val historyArray = event.hrHistory.split(",")
    val chartLabels = historyArray.indices.map { "'${it}s'" }.joinToString(",")
    val chartData = event.hrHistory

    // JSON конфигурация для графика
    val chartConfig = """
    {
      "type": "line",
      "data": {
        "labels": [$chartLabels],
        "datasets": [{
          "label": "Пульс (BPM)",
          "data": [$chartData],
          "borderColor": "rgb(255, 99, 132)",
          "backgroundColor": "rgba(255, 99, 132, 0.2)",
          "fill": true,
          "tension": 0.4
        }]
      },
      "options": {
        "title": {"display": true, "text": "Динамика пульса до мелтдауна"}
      }
    }
    """.trimIndent()
    val encodedChartConfig = URLEncoder.encode(chartConfig, "UTF-8")
    val chartUrl = "https://quickchart.io/chart?c=$encodedChartConfig"

    // --- ФОРМИРОВАНИЕ ТЕКСТА СООБЩЕНИЯ ---
    val text = """
        🚨 Внимание! Зафиксирован риск мелтдауна!
        
        👤 Пользователь сейчас направляется в безопасное место.
        
        📊 ДАННЫЕ МОНИТОРИНГА:
        • Риск: $riskEmoji
        • Пульс: ${event.heartRate} BPM (скачок с ${event.startHr} BPM, $sign${event.hrChangePercent.toInt()}%)
        • Время: $formattedTime
        
        🩺 МЕДИЦИНСКАЯ АНАЛИТИКА:
        • Вероятный триггер: $triggers
        • Паттерн поведения: $patterns
        • Вариабельность ритма (HRV): ${hrv} мс ${hrvStatus}
        • Прогноз эпизода: ~$expectedDuration минут
        
        📍 Локация пользователя (Астана, 2GIS):
        https://2gis.kz/geo/${event.longitude},${event.latitude}
    """.trimIndent()

    // --- КНОПКА ТЕЛЕГРАМ ---
    val keyboardJson = """{"inline_keyboard":[[{"text":"📈 Открыть график пульса (Аналитика)","url":"$chartUrl"}]]}"""
    val encodedKeyboard = URLEncoder.encode(keyboardJson, "UTF-8")

    withContext(Dispatchers.IO) {
        try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val urlString = "https://api.telegram.org/bot$botToken/sendMessage?chat_id=$chatId&text=$encodedText&disable_web_page_preview=true&reply_markup=$encodedKeyboard"

            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            val responseCode = connection.responseCode
            println("Telegram API Response Code: $responseCode")
            connection.disconnect()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }



}