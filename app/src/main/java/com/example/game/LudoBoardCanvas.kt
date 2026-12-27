package com.example.game

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueSoft
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowSoft
import com.example.ui.theme.WarmOutline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun LudoBoardCanvas(
    state: LudoGameState,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "token_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.0f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val canHumanTap = state.hasRolled &&
        state.winner == null &&
        !(state.isVsBot && state.currentPlayer == LudoPlayer.GREEN)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(2.5.dp, Color(0xFF5D4037), RoundedCornerShape(18.dp))
            .padding(2.dp)
            .testTag("ludo_board_canvas")
            .pointerInput(state.tokens, state.movableTokenIds, canHumanTap) {
                if (!canHumanTap) return@pointerInput
                detectTapGestures { tapOffset ->
                    val cell = size.width / 15f
                    val movableTokens = state.tokens.filter { it.id in state.movableTokenIds }
                    val hit = movableTokens.minByOrNull { token ->
                        val pos = LudoEngine.tokenGridPosition(token)
                        val cx = (pos.col + 0.5f) * cell
                        val cy = (pos.row + 0.5f) * cell
                        hypot(tapOffset.x - cx, tapOffset.y - cy)
                    }
                    if (hit != null) {
                        val pos = LudoEngine.tokenGridPosition(hit)
                        val dist = hypot(tapOffset.x - (pos.col + 0.5f) * cell, tapOffset.y - (pos.row + 0.5f) * cell)
                        if (dist <= cell * 1.45f) {
                            onTokenTapped(hit.id)
                        }
                    }
                }
            }
    ) {
        val cell = size.width / 15f

        // Base grid background
        drawRect(color = Color(0xFFFCFBF7))

        // 4 classic corner bases
        drawBaseYard(0f, 0f, cell, LudoYellow.copy(alpha = 0.72f), LudoYellowSoft, showCircles = false)
        drawBaseYard(9f, 0f, cell, LudoGreen, LudoGreenSoft, showCircles = true)
        drawBaseYard(0f, 9f, cell, LudoRed, LudoRedSoft, showCircles = true)
        drawBaseYard(9f, 9f, cell, LudoBlue.copy(alpha = 0.72f), LudoBlueSoft, showCircles = false)

        // Active lanes & home paths
        LudoEngine.RED_HOME_LANE.forEach { (r, c) ->
            drawCell(r, c, cell, LudoRed.copy(alpha = 0.85f))
        }
        LudoEngine.GREEN_HOME_LANE.forEach { (r, c) ->
            drawCell(r, c, cell, LudoGreen.copy(alpha = 0.85f))
        }
        // Decorative inactive home lanes
        for (c in 1..5) drawCell(7, c, cell, LudoYellowSoft)
        for (c in 9..13) drawCell(7, c, cell, LudoBlueSoft)

        // Highlight start squares
        drawCell(13, 6, cell, LudoRed.copy(alpha = 0.82f))
        drawCell(1, 8, cell, LudoGreen.copy(alpha = 0.82f))
        drawCell(6, 1, cell, LudoYellowSoft)
        drawCell(8, 13, cell, LudoBlueSoft)

        // Draw track cell borders
        LudoEngine.OUTER_RING.forEachIndexed { index, (r, c) ->
            drawCellBorder(r, c, cell)
            if (index in LudoEngine.SAFE_RING_INDICES) {
                val starColor = when (index) {
                    0, 26 -> Color.White
                    else -> Color(0xFF7D6B52)
                }
                drawStar(
                    center = Offset((c + 0.5f) * cell, (r + 0.5f) * cell),
                    radius = cell * 0.28f,
                    color = starColor
                )
            }
        }
        LudoEngine.RED_HOME_LANE.forEach { (r, c) -> drawCellBorder(r, c, cell) }
        LudoEngine.GREEN_HOME_LANE.forEach { (r, c) -> drawCellBorder(r, c, cell) }
        for (c in 1..5) drawCellBorder(7, c, cell)
        for (c in 9..13) drawCellBorder(7, c, cell)

        // Center finish triangles (6..9, 6..9)
        drawCenterHome(cell)

        // Group tokens occupying the same cell so stacks spread slightly & stay visible
        val grouped = state.tokens.groupBy { token ->
            val p = LudoEngine.tokenGridPosition(token)
            "${(p.row * 10).toInt()}_${(p.col * 10).toInt()}"
        }

        grouped.values.forEach { stack ->
            val spread = if (stack.size > 1) cell * 0.16f else 0f
            stack.forEachIndexed { idx, token ->
                val basePos = LudoEngine.tokenGridPosition(token)
                val offsetX = when {
                    stack.size == 1 -> 0f
                    idx % 2 == 0 -> -spread
                    else -> spread
                }
                val offsetY = when {
                    stack.size <= 2 -> 0f
                    idx < 2 -> -spread * 0.85f
                    else -> spread * 0.85f
                }
                val center = Offset(
                    x = (basePos.col + 0.5f) * cell + offsetX,
                    y = (basePos.row + 0.5f) * cell + offsetY
                )
                val isMovable = token.id in state.movableTokenIds && canHumanTap
                val color = if (token.owner == LudoPlayer.RED) LudoRed else LudoGreen
                val radius = cell * (if (stack.size > 1) 0.30f else 0.37f)

                drawToken(
                    center = center,
                    radius = radius,
                    color = color,
                    isMovable = isMovable,
                    pulse = pulse
                )
            }
        }
    }
}

private fun DrawScope.drawBaseYard(
    startCol: Float,
    startRow: Float,
    cell: Float,
    accent: Color,
    softBg: Color,
    showCircles: Boolean
) {
    val topLeft = Offset(startCol * cell, startRow * cell)
    val yardSize = Size(6f * cell, 6f * cell)
    drawRect(color = accent, topLeft = topLeft, size = yardSize)
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(topLeft.x + cell * 0.85f, topLeft.y + cell * 0.85f),
        size = Size(cell * 4.3f, cell * 4.3f),
        cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
    )
    drawRoundRect(
        color = softBg.copy(alpha = 0.55f),
        topLeft = Offset(topLeft.x + cell * 1.0f, topLeft.y + cell * 1.0f),
        size = Size(cell * 4.0f, cell * 4.0f),
        cornerRadius = CornerRadius(cell * 0.42f, cell * 0.42f)
    )
    if (showCircles) {
        val offsets = listOf(
            Offset(2.2f, 2.2f), Offset(3.8f, 2.2f),
            Offset(2.2f, 3.8f), Offset(3.8f, 3.8f)
        )
        offsets.forEach { pt ->
            val center = Offset(topLeft.x + pt.x * cell, topLeft.y + pt.y * cell)
            drawCircle(color = accent.copy(alpha = 0.2f), radius = cell * 0.52f, center = center)
            drawCircle(
                color = accent.copy(alpha = 0.85f),
                radius = cell * 0.52f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawCell(row: Int, col: Int, cell: Float, color: Color) {
    drawRect(
        color = color,
        topLeft = Offset(col * cell, row * cell),
        size = Size(cell, cell)
    )
}

private fun DrawScope.drawCellBorder(row: Int, col: Int, cell: Float) {
    drawRect(
        color = WarmOutline,
        topLeft = Offset(col * cell, row * cell),
        size = Size(cell, cell),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawCenterHome(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val center = Offset(7.5f * cell, 7.5f * cell)

    // Top (Green)
    drawPath(
        path = Path().apply {
            moveTo(left, top); lineTo(right, top); lineTo(center.x, center.y); close()
        },
        color = LudoGreen
    )
    // Bottom (Red)
    drawPath(
        path = Path().apply {
            moveTo(left, bottom); lineTo(right, bottom); lineTo(center.x, center.y); close()
        },
        color = LudoRed
    )
    // Left (Yellow muted)
    drawPath(
        path = Path().apply {
            moveTo(left, top); lineTo(left, bottom); lineTo(center.x, center.y); close()
        },
        color = LudoYellow.copy(alpha = 0.72f)
    )
    // Right (Blue muted)
    drawPath(
        path = Path().apply {
            moveTo(right, top); lineTo(right, bottom); lineTo(center.x, center.y); close()
        },
        color = LudoBlue.copy(alpha = 0.72f)
    )
    // Subtle crisp borders
    drawRect(
        color = CharcoalInk.copy(alpha = 0.35f),
        topLeft = Offset(left, top),
        size = Size(3f * cell, 3f * cell),
        style = Stroke(width = 1.5.dp.toPx())
    )
    drawCircle(color = Color.White.copy(alpha = 0.9f), radius = cell * 0.25f, center = center)
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val inner = radius * 0.45f
    for (i in 0 until 10) {
        val angle = (-PI / 2.0) + i * (PI / 5.0)
        val r = if (i % 2 == 0) radius else inner
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawToken(
    center: Offset,
    radius: Float,
    color: Color,
    isMovable: Boolean,
    pulse: Float
) {
    if (isMovable) {
        drawCircle(
            color = Color(0xFFFFC107).copy(alpha = 0.55f + 0.4f * pulse),
            radius = radius * (1.35f + 0.25f * pulse),
            center = center
        )
        drawCircle(
            color = Color.White,
            radius = radius * (1.18f + 0.12f * pulse),
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
    // Shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.22f),
        radius = radius,
        center = Offset(center.x, center.y + radius * 0.2f)
    )
    // Outer ring
    drawCircle(
        color = Color.White,
        radius = radius,
        center = center
    )
    // Main pawn body
    drawCircle(
        color = color,
        radius = radius * 0.80f,
        center = center
    )
    // Gloss highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.35f),
        radius = radius * 0.30f,
        center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f)
    )
}
