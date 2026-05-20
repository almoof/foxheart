package com.example.test.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val HeartIcon: ImageVector get() = ImageVector.Builder(name = "Heart", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
    path(fill = SolidColor(Color.Black)) { moveTo(12f, 21.35f); lineTo(10.55f, 20.03f); curveTo(5.4f, 15.36f, 2f, 12.28f, 2f, 8.5f); curveTo(2f, 5.42f, 4.42f, 3f, 7.5f, 3f); curveTo(9.24f, 3f, 10.91f, 3.81f, 12f, 5.09f); curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f); curveTo(19.58f, 3f, 22f, 5.42f, 22f, 8.5f); curveTo(22f, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f); lineTo(12f, 21.35f); close() }
}.build()

val WarningIcon: ImageVector get() = ImageVector.Builder(name = "Warning", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
    path(fill = SolidColor(Color.Black)) { moveTo(12f, 2f); curveTo(11f, 2f, 10f, 3f, 10f, 4f); lineTo(10f, 14f); curveTo(10f, 15f, 11f, 16f, 12f, 16f); curveTo(13f, 16f, 14f, 15f, 14f, 14f); lineTo(14f, 4f); curveTo(14f, 3f, 13f, 2f, 12f, 2f); close(); moveTo(12f, 18f); curveTo(10.9f, 18f, 10f, 18.9f, 10f, 20f); curveTo(10f, 21.1f, 10.9f, 22f, 12f, 22f); curveTo(13.1f, 22f, 14f, 21.1f, 14f, 20f); curveTo(14f, 18.9f, 13.1f, 18f, 12f, 18f); close() }
}.build()

val TouchIcon: ImageVector get() = ImageVector.Builder(name = "Touch", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
    path(fill = SolidColor(Color.Black)) { moveTo(18.19f, 12.44f); lineTo(13.47f, 10.81f); lineTo(13.47f, 3.5f); curveTo(13.47f, 2.67f, 12.8f, 2f, 11.97f, 2f); curveTo(11.14f, 2f, 10.47f, 2.67f, 10.47f, 3.5f); lineTo(10.47f, 13.56f); lineTo(7.56f, 12.96f); curveTo(7.28f, 12.9f, 6.99f, 12.96f, 6.78f, 13.14f); lineTo(5f, 14.68f); lineTo(10.05f, 20.31f); curveTo(10.5f, 20.82f, 11.18f, 21.13f, 11.9f, 21.13f); lineTo(17.47f, 21.13f); curveTo(18.73f, 21.13f, 19.8f, 20.2f, 19.95f, 18.96f); lineTo(20.47f, 14.15f); curveTo(20.57f, 13.19f, 19.46f, 12.44f, 18.19f, 12.44f); close() }
}.build()

val ArrowUpIcon: ImageVector get() = ImageVector.Builder(name = "ArrowUp", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
    path(fill = SolidColor(Color.White)) { moveTo(12f, 2f); lineTo(2f, 12f); lineTo(8f, 12f); lineTo(8f, 22f); lineTo(16f, 22f); lineTo(16f, 12f); lineTo(22f, 12f); close() }
}.build()

val LeafIcon: ImageVector get() = ImageVector.Builder(name = "Leaf", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
    path(fill = SolidColor(Color.Black)) { moveTo(17f, 8f); curveTo(17f, 5.24f, 14.76f, 3f, 12f, 3f); curveTo(6.48f, 3f, 2f, 7.48f, 2f, 13f); curveTo(2f, 15.76f, 4.24f, 18f, 7f, 18f); lineTo(11f, 18f); lineTo(11f, 21f); lineTo(13f, 21f); lineTo(13f, 18f); lineTo(17f, 18f); curveTo(19.76f, 18f, 22f, 15.76f, 22f, 13f); curveTo(22f, 10.24f, 19.76f, 8f, 17f, 8f); close() }
}.build()