package com.example.test.presentation

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp // Встроенная функция Compose для интерполяции Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// Расширенная модель сообщений (с коротким и подробным текстом)
data class QuickMessage(val shortText: String, val fullText: String, val color: Color, val icon: ImageVector)

val quickMessages = listOf(
    QuickMessage("НУЖНО\nПРОСТРАНСТВО", "Пожалуйста, дайте мне немного личного пространства. Я перегружен(а) и мне нужно прийти в себя.", Color(0xFFE53935), Icons.Default.LocationOff),
    QuickMessage("НЕ\nТРОГАТЬ", "Пожалуйста, не трогайте меня. Сейчас я испытываю сенсорную перегрузку.", Color(0xFFFB8C00), Icons.Default.PanTool),
    QuickMessage("НЕ МОГУ\nГОВОРИТЬ", "Я слышу и понимаю вас, но пока не могу говорить.", Color(0xFF1E88E5), Icons.Default.VolumeOff),
    QuickMessage("ТИХОЕ\nМЕСТО", "Мне нужно найти тихое место, чтобы успокоиться. Пожалуйста, помогите добраться до него.", Color(0xFF43A047), LeafIcon),
    QuickMessage("ПОЗОВИТЕ\nПОМОЩЬ", "Я испытываю мелтдаун и мне нужна помощь. Пожалуйста, сообщите кому-то, кто может меня сопровождать.", Color(0xFF8E24AA), Icons.Default.Call)
)

// Вспомогательная функция для плавного поворота камеры
fun lerpAngleLocal(start: Float, stop: Float, fraction: Float): Float {
    val delta = ((stop - start + 180f) % 360f + 360f) % 360f - 180f
    return start + delta * fraction
}

// Вычисление дистанции от точки до отрезка (для зданий)
fun distPointToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val l2 = (x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2)
    if (l2 == 0f) return hypot(px - x1, py - y1)
    var t = ((px - x1) * (x2 - x1) + (py - y1) * (y2 - y1)) / l2
    t = t.coerceIn(0f, 1f)
    return hypot(px - (x1 + t * (x2 - x1)), py - (y1 + t * (y2 - y1)))
}

@Composable
fun NavigationScreen(onNavigationComplete: () -> Unit) {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val widthPx = with(density) { config.screenWidthDp.dp.toPx() }
    val heightPx = with(density) { config.screenHeightDp.dp.toPx() }

    val navColor = Color(0xFF38BDF8)
    val pastRouteColor = Color(0xFF333333)

    var isNavPaused by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var showPieMenu by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<QuickMessage?>(null) }

    val distanceRemaining = remember { Animatable(500f) }

    LaunchedEffect(Unit) {
        distanceRemaining.animateTo(
            targetValue = 250f,
            animationSpec = tween(durationMillis = 7500, easing = LinearEasing)
        )

        isNavPaused = true
        showHint = true

        snapshotFlow { isNavPaused }.first { !it }

        distanceRemaining.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 7500, easing = LinearEasing)
        )

        delay(500)
        onNavigationComplete()
    }

    LaunchedEffect(selectedMessage) {
        if (selectedMessage != null) {
            delay(5000)
            selectedMessage = null
            showPieMenu = false
            isNavPaused = false
        }
    }

    // --- ГЕНЕРАЦИЯ МАРШРУТА С ОДНИМ ПОВОРОТОМ (РАНДОМНЫЕ ДЛИНЫ И УГЛЫ) ---
    val worldData = remember {
        val p0 = Offset(0f, 0f)

        // Рандомная длина отрезков (от 1.2 до 2.5 экранов)
        val len1 = widthPx * Random.nextFloat().coerceIn(1.2f, 2.5f)
        val len2 = widthPx * Random.nextFloat().coerceIn(1.2f, 2.5f)

        // Случайный стартовый угол (в любую сторону)
        val angle1 = Random.nextFloat() * 360f
        val dir1 = Offset(cos(angle1 * PI.toFloat() / 180f), sin(angle1 * PI.toFloat() / 180f))
        val p1 = p0 + Offset(dir1.x * len1, dir1.y * len1)

        // Поворот на 90 градусов в случайную сторону
        val turnRight = Random.nextBoolean()
        val angle2 = angle1 + if (turnRight) 90f else -90f
        val dir2 = Offset(cos(angle2 * PI.toFloat() / 180f), sin(angle2 * PI.toFloat() / 180f))
        val p2 = p1 + Offset(dir2.x * len2, dir2.y * len2)

        val generatedBuildings = mutableListOf<Building>()
        val numBuildings = Random.nextInt(30, 45) // Плотная застройка

        val maxLen = maxOf(len1, len2)

        for (i in 0 until numBuildings) {
            // Разбрасываем здания вокруг точки поворота
            val bx = Random.nextFloat() * (maxLen * 2.5f) - (maxLen * 1.25f) + p1.x
            val by = Random.nextFloat() * (maxLen * 2.5f) - (maxLen * 1.25f) + p1.y

            val isSkyscraper = Random.nextBoolean()
            val bw = if (isSkyscraper) Random.nextFloat() * 50f + 60f else Random.nextFloat() * 120f + 100f
            val bh = if (isSkyscraper) Random.nextFloat() * 50f + 60f else Random.nextFloat() * 120f + 100f
            val bDepth = if (isSkyscraper) Random.nextFloat() * 400f + 250f else Random.nextFloat() * 100f + 50f

            val d1 = distPointToSegment(bx, by, p0.x, p0.y, p1.x, p1.y)
            val d2 = distPointToSegment(bx, by, p1.x, p1.y, p2.x, p2.y)

            if (minOf(d1, d2) > (bw + 90f)) {
                generatedBuildings.add(Building(x = bx, y = by, w = bw, h = bh, depth = bDepth))
            }
        }
        Triple(listOf(p0, p1, p2), listOf(len1, len2), listOf(angle1, angle2) to generatedBuildings)
    }

    val points = worldData.first
    val lengths = worldData.second
    val angles = worldData.third.first
    val buildings = worldData.third.second

    val totalLength = lengths[0] + lengths[1]
    val progress = (500f - distanceRemaining.value) / 500f
    val currentPixelDist = progress * totalLength

    var currentPos = points[0]
    var currentAngle = angles[0]
    val turnDist = 40f

    // Логика перемещения для двух отрезков (используем встроенный lerp)
    if (currentPixelDist <= lengths[0]) {
        currentPos = lerp(points[0], points[1], currentPixelDist / lengths[0])
        currentAngle = angles[0]
    } else {
        val leg2Px = currentPixelDist - lengths[0]
        currentPos = lerp(points[1], points[2], leg2Px / lengths[1])
        if (leg2Px < turnDist) {
            currentAngle = lerpAngleLocal(angles[0], angles[1], leg2Px / turnDist)
        } else {
            currentAngle = angles[1]
        }
    }

    val worldRotationAngle = -currentAngle - 90f

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)

            withTransform({
                translate(left = center.x - currentPos.x, top = center.y - currentPos.y)
                rotate(degrees = worldRotationAngle, pivot = currentPos)
                scale(scaleX = 0.25f, scaleY = 0.25f, pivot = currentPos)
            }) {

                // --- 1. ОТРИСОВКА МАРШРУТА ---
                val pathStroke = Stroke(width = 42.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

                if (currentPixelDist < lengths[0]) {
                    drawLine(pastRouteColor, points[0], currentPos, strokeWidth = pathStroke.width, cap = StrokeCap.Round)
                    drawLine(navColor, currentPos, points[1], strokeWidth = pathStroke.width, cap = StrokeCap.Round)
                    drawLine(navColor, points[1], points[2], strokeWidth = pathStroke.width, cap = StrokeCap.Round)
                } else {
                    drawLine(pastRouteColor, points[0], points[1], strokeWidth = pathStroke.width, cap = StrokeCap.Round)
                    drawLine(pastRouteColor, points[1], currentPos, strokeWidth = pathStroke.width, cap = StrokeCap.Round)
                    drawLine(navColor, currentPos, points[2], strokeWidth = pathStroke.width, cap = StrokeCap.Round)
                }

                // --- 2. ОТРИСОВКА ЗДАНИЙ ---
                val invAngleRad = -worldRotationAngle * (PI.toFloat() / 180f)
                val angleRad = worldRotationAngle * (PI.toFloat() / 180f)
                val cosA = cos(angleRad)
                val sinA = sin(angleRad)

                val sortedBuildings = buildings.sortedBy { b ->
                    val cx = b.x + b.w / 2
                    val cy = b.y + b.h / 2
                    ((cx - currentPos.x) * sinA) + ((cy - currentPos.y) * cosA)
                }

                val strokeColor = Color(0xFF0A0A0A)

                sortedBuildings.forEach { b ->
                    val dx = b.depth * sin(invAngleRad)
                    val dy = -b.depth * cos(invAngleRad)

                    val x1 = b.x;          val y1 = b.y
                    val x2 = b.x + b.w;    val y2 = b.y
                    val x3 = b.x + b.w;    val y3 = b.y + b.h
                    val x4 = b.x;          val y4 = b.y + b.h

                    val rx1 = x1 + dx; val ry1 = y1 + dy
                    val rx2 = x2 + dx; val ry2 = y2 + dy
                    val rx3 = x3 + dx; val ry3 = y3 + dy
                    val rx4 = x4 + dx; val ry4 = y4 + dy

                    val isTall = b.depth > 200f
                    val baseColor = if (isTall) Color(0xFF1E2D3D) else Color(0xFF2A2A2A)

                    val walls = listOf(
                        Triple(Path().apply { moveTo(x1, y1); lineTo(x2, y2); lineTo(rx2, ry2); lineTo(rx1, ry1); close() }, baseColor, dy),
                        Triple(Path().apply { moveTo(x2, y2); lineTo(x3, y3); lineTo(rx3, ry3); lineTo(rx2, ry2); close() }, Color(baseColor.red * 0.8f, baseColor.green * 0.8f, baseColor.blue * 0.8f), -dx),
                        Triple(Path().apply { moveTo(x3, y3); lineTo(x4, y4); lineTo(rx4, ry4); lineTo(rx3, ry3); close() }, Color(baseColor.red * 0.6f, baseColor.green * 0.6f, baseColor.blue * 0.6f), -dy),
                        Triple(Path().apply { moveTo(x4, y4); lineTo(x1, y1); lineTo(rx1, ry1); lineTo(rx4, ry4); close() }, Color(baseColor.red * 0.4f, baseColor.green * 0.4f, baseColor.blue * 0.4f), dx)
                    )

                    walls.sortedBy { it.third }.forEach { wall ->
                        drawPath(wall.first, wall.second)
                        drawPath(wall.first, strokeColor, style = Stroke(width = 3f, join = StrokeJoin.Round))
                    }

                    val roofColor = if (isTall) Color(0xFF2C3E50) else Color(0xFF3D3D3D)
                    val roof = Path().apply { moveTo(rx1, ry1); lineTo(rx2, ry2); lineTo(rx3, ry3); lineTo(rx4, ry4); close() }
                    drawPath(roof, roofColor)
                    drawPath(roof, strokeColor, style = Stroke(width = 3f, join = StrokeJoin.Round))
                }
            }
        }

        // КУРСОР
        Icon(imageVector = ArrowUpIcon, contentDescription = "Player", tint = Color.White, modifier = Modifier.align(Alignment.Center).size(32.dp))
        Text(text = "${distanceRemaining.value.toInt()}m", color = navColor, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))

        // --- ИНТЕРФЕЙС БЫСТРЫХ СООБЩЕНИЙ ---
        AnimatedVisibility(
            visible = isNavPaused && !showPieMenu && selectedMessage == null,
            enter = fadeIn(tween(300)) + expandVertically(),
            exit = fadeOut(tween(300)) + shrinkVertically(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFE53935))
                        .clickable { showHint = false; showPieMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ChatBubble, contentDescription = "Chat", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                if (showHint) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("Нажмите для быстрых сообщений", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showPieMenu,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            val sliceAngle = 360f / 5f

            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f))) {
                Canvas(
                    modifier = Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val dx = offset.x - center.x
                                val dy = offset.y - center.y
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                if (angle < 0) angle += 360f

                                var adjustedAngle = (angle + 90f) % 360f
                                if (adjustedAngle < 0) adjustedAngle += 360f

                                val selectedIndex = (adjustedAngle / sliceAngle).toInt()
                                if (selectedIndex in quickMessages.indices) {
                                    selectedMessage = quickMessages[selectedIndex]
                                }
                            }
                        }
                ) {
                    val radius = size.width / 2f
                    quickMessages.forEachIndexed { index, msg ->
                        val startAngle = -90f + (index * sliceAngle)
                        drawArc(color = msg.color, startAngle = startAngle, sweepAngle = sliceAngle - 2f, useCenter = true, size = Size(radius * 2, radius * 2))
                    }
                }

                quickMessages.forEachIndexed { index, msg ->
                    val angleRad = (-90f + (index * sliceAngle) + (sliceAngle / 2f)) * (PI / 180f)
                    val r = widthPx / 3.2f
                    val x = (widthPx / 2f) + r * cos(angleRad)
                    val y = (heightPx / 2f) + r * sin(angleRad)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset(x = (x / density.density).dp - 24.dp, y = (y / density.density).dp - 24.dp).size(48.dp)
                    ) {
                        Icon(msg.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(msg.shortText, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 9.sp)
                    }
                }

                Box(modifier = Modifier.align(Alignment.Center).size(40.dp).background(Color.Black, CircleShape), contentAlignment = Alignment.Center) {
                    Text("TAP", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(
            visible = selectedMessage != null,
            enter = scaleIn(tween(300)) + fadeIn(tween(300)),
            exit = scaleOut(tween(300)) + fadeOut(tween(300))
        ) {
            selectedMessage?.let { msg ->
                Box(
                    modifier = Modifier.fillMaxSize().background(msg.color),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(msg.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = msg.fullText,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}