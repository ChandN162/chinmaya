package com.example.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalInk

@Composable
fun DiceView(
    value: Int,
    accentColor: Color,
    isRolling: Boolean,
    enabled: Boolean,
    onRoll: () -> Unit,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isRolling) 360f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 260f),
        label = "dice_rotation"
    )
    val scale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.92f,
        animationSpec = spring(),
        label = "dice_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .rotate(rotation)
            .size(size)
            .shadow(elevation = if (enabled) 6.dp else 1.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Color.White else Color(0xFFEDE9DF))
            .border(
                width = if (enabled) 2.5.dp else 1.5.dp,
                color = if (enabled) accentColor else Color(0xFFBDB6A6),
                shape = RoundedCornerShape(16.dp)
            )
            .semantics {
                contentDescription = if (enabled) "Roll dice, showing $value" else "Dice showing $value"
            }
            .testTag("dice_roll_button")
            .clickable(enabled = enabled, role = Role.Button, onClick = onRoll),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.72f)) {
            val pipColor = if (value == 6) accentColor else CharcoalInk
            val r = this.size.minDimension * 0.115f
            val lo = this.size.minDimension * 0.22f
            val mid = this.size.minDimension * 0.50f
            val hi = this.size.minDimension * 0.78f

            val pips = when (value) {
                1 -> listOf(Offset(mid, mid))
                2 -> listOf(Offset(lo, lo), Offset(hi, hi))
                3 -> listOf(Offset(lo, lo), Offset(mid, mid), Offset(hi, hi))
                4 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, hi), Offset(hi, hi))
                5 -> listOf(
                    Offset(lo, lo), Offset(hi, lo), Offset(mid, mid),
                    Offset(lo, hi), Offset(hi, hi)
                )
                else -> listOf(
                    Offset(lo, lo), Offset(hi, lo),
                    Offset(lo, mid), Offset(hi, mid),
                    Offset(lo, hi), Offset(hi, hi)
                )
            }
            pips.forEach { drawCircle(color = pipColor, radius = r, center = it) }
        }
    }
}
