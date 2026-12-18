package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.MutedMint
import com.example.ui.theme.OnElectricLime
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceElevated
import kotlin.math.hypot

@Composable
fun MatchControlDeck(
    teamHasBall: Boolean,
    shotCharge: Float,
    onMoveInput: (Float, Float) -> Unit,
    onPassPressed: () -> Unit,
    onShootHoldChanged: (Boolean) -> Unit,
    onTacklePressed: () -> Unit,
    onSwitchPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StadiumSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: 360-degree Analog Dribble & Sprint Joystick
            VirtualJoystick(
                size = 126.dp,
                onMove = onMoveInput,
                modifier = Modifier.testTag("virtual_joystick")
            )

            // Center hint badge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Text(
                    text = if (teamHasBall) "ATTACK" else "DEFEND",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (teamHasBall) ElectricLime else SkyCyan,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (teamHasBall) "Hold Shoot\nfor Power" else "Switch &\nTackle",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedMint
                )
            }

            // Right: Dual Context-Aware Football Action Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (teamHasBall) {
                    ActionRoundButton(
                        label = stringResource(R.string.label_pass),
                        icon = Icons.Rounded.CompareArrows,
                        containerColor = SkyCyan.copy(alpha = 0.18f),
                        contentColor = SkyCyan,
                        borderColor = SkyCyan,
                        size = 66.dp,
                        onTap = onPassPressed,
                        modifier = Modifier.testTag("pass_button")
                    )
                    ShootChargeButton(
                        label = stringResource(R.string.label_shoot),
                        shotCharge = shotCharge,
                        onHoldChanged = onShootHoldChanged,
                        modifier = Modifier.testTag("shoot_button")
                    )
                } else {
                    ActionRoundButton(
                        label = stringResource(R.string.label_switch),
                        icon = Icons.Rounded.SwapHoriz,
                        containerColor = StadiumSurfaceElevated,
                        contentColor = ChalkWhite,
                        borderColor = OutlineSubtle,
                        size = 66.dp,
                        onTap = onSwitchPressed,
                        modifier = Modifier.testTag("switch_button")
                    )
                    ActionRoundButton(
                        label = stringResource(R.string.label_tackle),
                        icon = Icons.Rounded.Bolt,
                        containerColor = CoralCrimson.copy(alpha = 0.2f),
                        contentColor = CoralCrimson,
                        borderColor = CoralCrimson,
                        size = 78.dp,
                        onTap = onTacklePressed,
                        modifier = Modifier.testTag("tackle_button")
                    )
                }
            }
        }
    }
}

@Composable
fun VirtualJoystick(
    size: Dp,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .pointerInput(Unit) {
                val radius = this.size.width / 2f
                val maxKnobTravel = radius * 0.68f
                val center = Offset(radius, radius)

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isActive = true

                    fun updateFromPos(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxKnobTravel && dist > 0.001f) {
                            delta * (maxKnobTravel / dist)
                        } else {
                            delta
                        }
                        knobOffset = clamped
                        val normX = (clamped.x / maxKnobTravel).coerceIn(-1f, 1f)
                        val normY = (clamped.y / maxKnobTravel).coerceIn(-1f, 1f)
                        onMove(normX, normY)
                    }

                    updateFromPos(down.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            break
                        }
                        change.consume()
                        updateFromPos(change.position)
                    }

                    isActive = false
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(r, r)

            // Outer stadium ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StadiumSurfaceElevated, Color(0xFF0E1814))
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = if (isActive) ElectricLime.copy(alpha = 0.8f) else OutlineSubtle,
                radius = r - 2.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Subtle crosshairs
            val tick = 7.dp.toPx()
            val edge = r - 10.dp.toPx()
            val guideColor = MutedMint.copy(alpha = 0.3f)
            drawLine(guideColor, Offset(center.x, center.y - edge), Offset(center.x, center.y - edge + tick), 1.5.dp.toPx())
            drawLine(guideColor, Offset(center.x, center.y + edge), Offset(center.x, center.y + edge - tick), 1.5.dp.toPx())
            drawLine(guideColor, Offset(center.x - edge, center.y), Offset(center.x - edge + tick, center.y), 1.5.dp.toPx())
            drawLine(guideColor, Offset(center.x + edge, center.y), Offset(center.x + edge - tick, center.y), 1.5.dp.toPx())

            // Active thumb knob
            val knobPos = center + knobOffset
            val knobR = r * 0.36f
            drawCircle(
                color = if (isActive) ElectricLime else Color(0xFF2B463B),
                radius = knobR,
                center = knobPos
            )
            drawCircle(
                color = if (isActive) OnElectricLime else ChalkWhite.copy(alpha = 0.45f),
                radius = knobR * 0.42f,
                center = knobPos
            )
        }
    }
}

@Composable
private fun ActionRoundButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    size: Dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) borderColor.copy(alpha = 0.38f) else containerColor)
            .border(2.dp, borderColor, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    onTap()
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ShootChargeButton(
    label: String,
    shotCharge: Float,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var holding by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(82.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    holding = true
                    onHoldChanged(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            break
                        }
                        change.consume()
                    }
                    holding = false
                    onHoldChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(
                color = if (holding) ElectricLime else ElectricLime.copy(alpha = 0.22f),
                radius = r - 3.dp.toPx()
            )
            drawCircle(
                color = ElectricLime,
                radius = r - 3.dp.toPx(),
                style = Stroke(width = 2.dp.toPx())
            )
            if (shotCharge > 0.01f) {
                drawArc(
                    color = if (shotCharge > 0.78f) CoralCrimson else ChalkWhite,
                    startAngle = -90f,
                    sweepAngle = 360f * shotCharge,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.SportsSoccer,
                contentDescription = label,
                tint = if (holding) OnElectricLime else ElectricLime,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (holding) OnElectricLime else ElectricLime,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
