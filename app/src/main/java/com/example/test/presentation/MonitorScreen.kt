package com.example.test.presentation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.random.Random

@Composable
fun MonitorScreen(
        isCoolingDown: Boolean,
        onNavigateToSafePlace: () -> Unit,
        onTriggerEmergency: (Int, String) -> Unit

) {
    val config = LocalConfiguration.current
    val screenWidthDp = config.screenWidthDp.dp
    val screenHeightDp = config.screenHeightDp.dp
    val textMeasurer = rememberTextMeasurer()

    // --- НАСТРОЙКИ ПУЛЬСА (НОВЫЕ ПОРОГИ) ---
    val normalHeartRate = 60
    val emergencyThreshold = 80 // Порог срабатывания таймера и тревоги (желтая зона)

    var logicalHr by remember { mutableIntStateOf(if (isCoolingDown) emergencyThreshold else normalHeartRate) }

    val animatedHr by animateFloatAsState(
        targetValue = logicalHr.toFloat(),
        animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
        label = "SmoothGraphAnimation"
    )

    var isSequenceTriggered by remember { mutableStateOf(false) }
    var dotsFilled by remember { mutableIntStateOf(0) }

    var isExpanded by remember { mutableStateOf(false) }
    var showText by remember { mutableStateOf(false) }
    var showWarningPhase by remember { mutableStateOf(false) }
    var emergencyMode by remember { mutableStateOf(false) }

    // 1. ИЗМЕНЕННАЯ СИМУЛЯЦИЯ ПУЛЬСА
    val hrHistoryLog = remember { mutableListOf<Int>() } // Хранилище истории

    LaunchedEffect(isSequenceTriggered, isCoolingDown) {
        if (!isSequenceTriggered && !isCoolingDown) {
            var currentFloatHr = 60f
            var ticks = 0

            // 40% шанс на то, что пульс резко улетит в красную зону (115 BPM)
            val isRedSpike = kotlin.random.Random.nextFloat() > 0.6f

            while (true) {
                ticks++

                val targetHr = when {
                    ticks < 8 -> 62f
                    // Если выпал шанс паники - цель 115. Пульс взлетит так быстро,
                    // что к моменту срабатывания тревоги он уже будет в красной зоне (>100).
                    else -> if (isRedSpike) 115f else 88f
                }

                val diff = targetHr - currentFloatHr
                val step = diff * 0.5f
                val noise = kotlin.random.Random.nextInt(-2, 3)

                currentFloatHr += step + noise
                currentFloatHr = currentFloatHr.coerceIn(50f, 150f)
                logicalHr = currentFloatHr.toInt()

                hrHistoryLog.add(logicalHr)

                if (logicalHr >= emergencyThreshold) {
                    dotsFilled++
                    if (dotsFilled >= 3) {
                        isSequenceTriggered = true
                        break
                    }
                } else {
                    dotsFilled = 0
                }
                delay(1000)
            }
        }
    }

    LaunchedEffect(isCoolingDown) {
        if (isCoolingDown) {
            isExpanded = true
            showText = true
            var currentFloatHr = emergencyThreshold.toFloat()
            while (currentFloatHr > normalHeartRate) {
                currentFloatHr -= (currentFloatHr - normalHeartRate) * 0.2f + Random.nextFloat() * 2f
                if (currentFloatHr < normalHeartRate) currentFloatHr = normalHeartRate.toFloat()

                logicalHr = currentFloatHr.toInt()
                delay(1000)
            }
            logicalHr = normalHeartRate
            delay(2000)
            showText = false
            isExpanded = false
        }
    }

    LaunchedEffect(isSequenceTriggered) {
        if (isSequenceTriggered && !isCoolingDown) {
            // Как только система поняла, что пульс высокий, записываем в БД!
            onTriggerEmergency(logicalHr, hrHistoryLog.joinToString(","))

            showWarningPhase = false; isExpanded = true; delay(400); showText = true; delay(2000)
            showText = false; delay(200); isExpanded = false; delay(400)
            showWarningPhase = true; isExpanded = true; delay(400); showText = true; delay(2500)
            showText = false; delay(200); isExpanded = false; delay(400)
            emergencyMode = true

        }
    }

    // НОВЫЕ ЦВЕТА ЗОН: Зеленая (<80), Желтая (80-100), Красная (>100)
    val baseColor = when {
        logicalHr < 80 -> Color(0xFF4ADE80)
        logicalHr in 80 until 100 -> Color(0xFFFBBF24)
        else -> Color(0xFFFF5D5D)
    }

    val textGradient = Brush.verticalGradient(colors = listOf(baseColor, baseColor.copy(alpha = 0.1f)))

    // ТЕКСТЫ В ЗАВИСИМОСТИ ОТ НОВЫХ ЗОН
    val topText = when {
        isCoolingDown && logicalHr <= normalHeartRate + 5 -> "Достигнут безопасный уровень"
        isCoolingDown -> "Пульс уменьшается..."
        showWarningPhase && logicalHr < 80 -> "Низкий риск мелтдауна"
        showWarningPhase && logicalHr in 80 until 100 -> "Средний риск мелтдауна"
        showWarningPhase -> "Высокий риск мелтдауна"
        else -> "Пульс увеличился"
    }

    val percentForGraph = ((animatedHr - normalHeartRate) / (120f - normalHeartRate) * 100f).coerceIn(0f, 150f)
    val graphIntensity = (percentForGraph / 100f).coerceIn(0f, 1.2f)

    // Отображаемые проценты в центре экрана
    val displayedPercent = max(0, ((logicalHr * 100f / normalHeartRate) - 100f).toInt())

    var isHolding by remember { mutableStateOf(false) }
    val holdProgress by animateFloatAsState(targetValue = if (isHolding) 1f else 0f, animationSpec = tween(durationMillis = 500, easing = LinearEasing), label = "Hold")

    LaunchedEffect(holdProgress) {
        if (holdProgress >= 1f && isHolding && !isCoolingDown) {
            isHolding = false
            onNavigateToSafePlace()
        }
    }

    val animSpec = tween<Dp>(durationMillis = 500)
    val topBoxHeight by animateDpAsState(targetValue = if (emergencyMode && !isCoolingDown) screenHeightDp * 0.38f else if (isExpanded) 44.dp else 28.dp, animationSpec = animSpec, label = "")
    val bottomBoxHeight by animateDpAsState(targetValue = if (emergencyMode && !isCoolingDown) screenHeightDp * 0.58f else 0.dp, animationSpec = animSpec, label = "")
    val topTargetWidth = if (isCoolingDown) 150.dp else if (showWarningPhase) 146.dp else 134.dp
    val topBoxWidth by animateDpAsState(targetValue = if (emergencyMode && !isCoolingDown) screenWidthDp else if (isExpanded) topTargetWidth else 28.dp, animationSpec = animSpec, label = "")
    val bottomBoxWidth by animateDpAsState(targetValue = if (emergencyMode && !isCoolingDown) screenWidthDp else 0.dp, animationSpec = animSpec, label = "")
    val topBottomRadius by animateDpAsState(targetValue = if (emergencyMode && !isCoolingDown) 32.dp else if (isExpanded) 24.dp else 100.dp, animationSpec = animSpec, label = "")
    val bottomTopRadius by animateDpAsState(targetValue = if (emergencyMode && !isCoolingDown) 32.dp else 24.dp, animationSpec = animSpec, label = "")
    val bottomBottomRadius by animateDpAsState(targetValue = if (emergencyMode && !isCoolingDown) 100.dp else 24.dp, animationSpec = animSpec, label = "")

    val prevTextLayout = remember {
        textMeasurer.measure(text = normalHeartRate.toString(), style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Bold))
    }
    val currTextLayout = remember(logicalHr, baseColor) {
        textMeasurer.measure(text = logicalHr.toString(), style = TextStyle(color = baseColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = !emergencyMode || isCoolingDown, enter = fadeIn(tween(400)), exit = fadeOut(tween(400)), modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    val startX = w * 0.15f; val endX = w * 0.85f
                    val startY = h * 0.65f; val endY = startY - ((h * 0.25f) * graphIntensity)
                    val controlX1 = startX + (endX - startX) * 0.5f; val controlY1 = startY
                    val controlX2 = startX + (endX - startX) * 0.5f; val controlY2 = endY

                    val path = Path().apply { moveTo(startX, startY); cubicTo(controlX1, controlY1, controlX2, controlY2, endX, endY) }
                    val fillPath = Path().apply { addPath(path); lineTo(endX, h); lineTo(startX, h); close() }

                    drawPath(path = fillPath, brush = Brush.verticalGradient(colors = listOf(baseColor.copy(alpha = 0.25f), Color.Transparent), startY = minOf(startY, endY), endY = h * 0.7f))
                    drawPath(path = path, color = baseColor.copy(alpha = 0.4f), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))

                    val ptOffset = Offset(startX, startY + 6.dp.toPx())
                    drawRoundRect(color = Color.Black, topLeft = Offset(ptOffset.x - 4.dp.toPx(), ptOffset.y - 2.dp.toPx()), size = Size(prevTextLayout.size.width + 8.dp.toPx(), prevTextLayout.size.height + 4.dp.toPx()), cornerRadius = CornerRadius(12f, 12f))
                    drawText(textLayoutResult = prevTextLayout, topLeft = ptOffset)

                    val ctOffset = Offset(endX - currTextLayout.size.width, endY - currTextLayout.size.height - 6.dp.toPx())
                    drawRoundRect(color = Color.Black, topLeft = Offset(ctOffset.x - 4.dp.toPx(), ctOffset.y - 2.dp.toPx()), size = Size(currTextLayout.size.width + 8.dp.toPx(), currTextLayout.size.height + 4.dp.toPx()), cornerRadius = CornerRadius(12f, 12f))
                    drawText(textLayoutResult = currTextLayout, topLeft = ctOffset)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.align(Alignment.Center).offset(y = (-10).dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = "$displayedPercent%", style = TextStyle(color = Color.Black, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.SansSerif))
                        Text(text = "$displayedPercent%", style = TextStyle(brush = textGradient, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.SansSerif))
                    }
                }

                // --- ТОЧКИ ПО ДУГЕ ЦИФЕРБЛАТА (14:00, 15:00, 16:00) ---
                // Вычисляем радиус (чуть меньше половины ширины экрана, чтобы не прилипало к краю)
                val radius = (screenWidthDp.value / 2) - 14

                // Углы: -30° (14:00), 0° (15:00), +30° (16:00)
                val angles = listOf(-10.0, 0.0, 10.0)

                angles.forEachIndexed { index, angleDeg ->
                    val angleRad = angleDeg * Math.PI / 180
                    val offsetX = kotlin.math.cos(angleRad) * radius
                    val offsetY = kotlin.math.sin(angleRad) * radius

                    // Логика заполнения: нижняя точка (16:00) загорается первой (index 2 -> threshold 1)
                    val threshold = 3 - index
                    val isFilled = dotsFilled >= threshold

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(x = offsetX.dp, y = offsetY.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isFilled) baseColor else Color(0xFF333333))
                    )
                }
            }
        }

        Box(
            modifier = Modifier.align(Alignment.TopCenter).width(topBoxWidth).height(topBoxHeight)
                .background(color = baseColor.copy(alpha = if (emergencyMode && !isCoolingDown) 0.3f else 0.15f), shape = RoundedCornerShape(topStart = 100.dp, topEnd = 100.dp, bottomStart = topBottomRadius, bottomEnd = topBottomRadius)),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(targetState = emergencyMode && !isCoolingDown, animationSpec = tween(400), label = "") { isEmergency ->
                if (isEmergency) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.fillMaxSize().padding(bottom = 12.dp)) {
                        Icon(imageVector = TouchIcon, contentDescription = null, tint = baseColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "Нажмите и удерживайте\nкнопку, чтобы быть в безопасности", color = baseColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.offset(y = if (isExpanded) 6.dp else 0.dp)) {
                        Icon(imageVector = if (isCoolingDown) LeafIcon else if (showWarningPhase) WarningIcon else HeartIcon, contentDescription = null, tint = baseColor, modifier = Modifier.size(12.dp))
                        AnimatedVisibility(visible = showText, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                            Row {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = topText, color = baseColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (bottomBoxHeight > 5.dp && !isCoolingDown) {
            Box(
                modifier = Modifier.align(Alignment.BottomCenter).width(bottomBoxWidth).height(bottomBoxHeight)
                    .clip(RoundedCornerShape(topStart = bottomTopRadius, topEnd = bottomTopRadius, bottomStart = bottomBottomRadius, bottomEnd = bottomBottomRadius))
                    .background(Color(0xFF1E1E1E).copy(alpha = 0.8f))
                    .pointerInput(Unit) { detectTapGestures(onPress = { isHolding = true; tryAwaitRelease(); isHolding = false }) }
            ) {
                if (holdProgress > 0f) Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(holdProgress).align(Alignment.BottomCenter).background(baseColor.copy(alpha = 0.7f)))
                Text(text = "HOLD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 28.sp, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}