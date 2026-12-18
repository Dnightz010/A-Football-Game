package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.game.FootballEngine
import com.example.model.MatchState
import com.example.model.PitchPlayer
import com.example.model.PlayerRole
import com.example.model.TeamSide
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.GoldTrophy
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TurfDark
import com.example.ui.theme.TurfLight
import com.example.ui.theme.TurfStripe
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun PitchCanvas(
    matchState: MatchState,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize()) {
        val totalWorldW = FootballEngine.PITCH_WIDTH + 10f
        val totalWorldH = FootballEngine.PITCH_HEIGHT + 20f
        val scale = min(size.width / totalWorldW, size.height / totalWorldH)
        val pitchW = FootballEngine.PITCH_WIDTH * scale
        val pitchH = FootballEngine.PITCH_HEIGHT * scale
        val originX = (size.width - pitchW) / 2f
        val originY = (size.height - pitchH) / 2f

        fun toScreen(wx: Float, wy: Float): Offset = Offset(originX + wx * scale, originY + wy * scale)

        // Stadium surround backdrop
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF132D21), StadiumNight),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension * 0.72f
            )
        )

        // Perimeter LED advertising boards glow
        drawRoundRect(
            color = ElectricLime.copy(alpha = 0.22f),
            topLeft = Offset(originX - 3.2f * scale, originY - 3.2f * scale),
            size = Size(pitchW + 6.4f * scale, pitchH + 6.4f * scale),
            cornerRadius = CornerRadius(4f * scale),
            style = Stroke(width = 1.8f * scale)
        )

        // Mowed turf grass stripes
        val stripeCount = 10
        val stripeH = pitchH / stripeCount
        for (i in 0 until stripeCount) {
            drawRect(
                color = if (i % 2 == 0) TurfLight else TurfStripe,
                topLeft = Offset(originX, originY + i * stripeH),
                size = Size(pitchW, stripeH + 1f)
            )
        }

        // Subtle floodlight sheen across midfield
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(originX + pitchW / 2f, originY + pitchH / 2f),
                radius = pitchW * 0.75f
            ),
            topLeft = Offset(originX, originY),
            size = Size(pitchW, pitchH)
        )

        // Pitch chalk markings
        drawPitchMarkings(originX, originY, pitchW, pitchH, scale)

        // Goals (Top = Away defends, Bottom = Home defends)
        drawGoalNet(
            originX = originX,
            originY = originY,
            scale = scale,
            isTop = true,
            ripple = matchState.netRippleTop,
            accentColor = matchState.awayTeam.primaryColor
        )
        drawGoalNet(
            originX = originX,
            originY = originY,
            scale = scale,
            isTop = false,
            ripple = matchState.netRippleBottom,
            accentColor = matchState.homeTeam.primaryColor
        )

        // Pass target guide line & indicator ring
        val controlled = matchState.players.firstOrNull { it.id == matchState.controlledPlayerId }
        val passTarget = matchState.passTargetId?.let { id ->
            matchState.players.firstOrNull { it.id == id }
        }
        if (controlled != null && passTarget != null && matchState.ball.ownerId == controlled.id) {
            val from = toScreen(controlled.x, controlled.y)
            val to = toScreen(passTarget.x, passTarget.y)
            drawLine(
                color = SkyCyan.copy(alpha = 0.55f),
                start = from,
                end = to,
                strokeWidth = 0.65f * scale,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * scale, 2.5f * scale))
            )
            drawCircle(
                color = SkyCyan.copy(alpha = 0.85f),
                radius = (FootballEngine.PLAYER_RADIUS + 1.4f) * scale,
                center = to,
                style = Stroke(width = 0.7f * scale)
            )
        }

        // Draw all players (sorted by Y for clean overlap)
        val sortedPlayers = matchState.players.sortedBy { it.y }
        for (player in sortedPlayers) {
            val isControlled = player.id == matchState.controlledPlayerId
            val club = if (player.side == TeamSide.HOME) matchState.homeTeam else matchState.awayTeam
            val jerseyColor = if (player.role == PlayerRole.GK) club.gkColor else club.primaryColor
            val trimColor = club.secondaryColor

            drawPitchPlayer(
                player = player,
                center = toScreen(player.x, player.y),
                scale = scale,
                jerseyColor = jerseyColor,
                trimColor = trimColor,
                isControlled = isControlled,
                hasBall = matchState.ball.ownerId == player.id,
                shotCharge = if (isControlled) matchState.shotCharge else 0f,
                textMeasurer = textMeasurer
            )
        }

        // Ball trail on power shots
        val trail = matchState.ball.trail
        if (trail.size >= 2) {
            for (i in trail.indices) {
                val pt = trail[i]
                val fraction = (i + 1).toFloat() / trail.size
                val trailCenter = toScreen(pt.x, pt.y - pt.z * 0.45f)
                drawCircle(
                    color = (if (matchState.ball.isPowerShot) ElectricLime else ChalkWhite).copy(alpha = fraction * 0.36f),
                    radius = FootballEngine.BALL_RADIUS * scale * (0.45f + fraction * 0.5f),
                    center = trailCenter
                )
            }
        }

        // Draw Football with shadow & height lift
        drawFootball(
            ballX = matchState.ball.x,
            ballY = matchState.ball.y,
            ballZ = matchState.ball.z,
            rotationDeg = matchState.ball.rotationDeg,
            isPowerShot = matchState.ball.isPowerShot,
            toScreen = ::toScreen,
            scale = scale
        )

        // Draw particles (confetti, post sparks, save bursts)
        for (pt in matchState.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = Color(pt.colorValue).copy(alpha = alpha),
                radius = pt.size * scale,
                center = toScreen(pt.x, pt.y)
            )
        }
    }
}

private fun DrawScope.drawPitchMarkings(
    originX: Float,
    originY: Float,
    pitchW: Float,
    pitchH: Float,
    scale: Float
) {
    val lineColor = ChalkWhite.copy(alpha = 0.78f)
    val strokeW = 0.75f * scale

    // Outer boundary
    drawRect(
        color = lineColor,
        topLeft = Offset(originX, originY),
        size = Size(pitchW, pitchH),
        style = Stroke(width = strokeW)
    )

    // Halfway line
    val midY = originY + pitchH / 2f
    drawLine(
        color = lineColor,
        start = Offset(originX, midY),
        end = Offset(originX + pitchW, midY),
        strokeWidth = strokeW
    )

    // Center circle & spot
    drawCircle(
        color = lineColor,
        radius = 15f * scale,
        center = Offset(originX + pitchW / 2f, midY),
        style = Stroke(width = strokeW)
    )
    drawCircle(
        color = lineColor,
        radius = 1.2f * scale,
        center = Offset(originX + pitchW / 2f, midY)
    )

    // Top penalty box (y: 0..24, x: 20..80)
    val penBoxW = 60f * scale
    val penBoxH = 24f * scale
    val penBoxX = originX + 20f * scale
    drawRect(
        color = lineColor,
        topLeft = Offset(penBoxX, originY),
        size = Size(penBoxW, penBoxH),
        style = Stroke(width = strokeW)
    )
    // Bottom penalty box
    drawRect(
        color = lineColor,
        topLeft = Offset(penBoxX, originY + pitchH - penBoxH),
        size = Size(penBoxW, penBoxH),
        style = Stroke(width = strokeW)
    )

    // Top & bottom 6-yard boxes
    val sixBoxW = 36f * scale
    val sixBoxH = 9.5f * scale
    val sixBoxX = originX + 32f * scale
    drawRect(
        color = lineColor,
        topLeft = Offset(sixBoxX, originY),
        size = Size(sixBoxW, sixBoxH),
        style = Stroke(width = strokeW)
    )
    drawRect(
        color = lineColor,
        topLeft = Offset(sixBoxX, originY + pitchH - sixBoxH),
        size = Size(sixBoxW, sixBoxH),
        style = Stroke(width = strokeW)
    )

    // Penalty spots
    drawCircle(
        color = lineColor,
        radius = 0.9f * scale,
        center = Offset(originX + pitchW / 2f, originY + 16.5f * scale)
    )
    drawCircle(
        color = lineColor,
        radius = 0.9f * scale,
        center = Offset(originX + pitchW / 2f, originY + pitchH - 16.5f * scale)
    )

    // Corner arcs
    val arcR = 4.5f * scale
    drawArc(lineColor, 0f, 90f, false, Offset(originX - arcR, originY - arcR), Size(arcR * 2, arcR * 2), style = Stroke(strokeW))
    drawArc(lineColor, 90f, 90f, false, Offset(originX + pitchW - arcR, originY - arcR), Size(arcR * 2, arcR * 2), style = Stroke(strokeW))
    drawArc(lineColor, 270f, 90f, false, Offset(originX - arcR, originY + pitchH - arcR), Size(arcR * 2, arcR * 2), style = Stroke(strokeW))
    drawArc(lineColor, 180f, 90f, false, Offset(originX + pitchW - arcR, originY + pitchH - arcR), Size(arcR * 2, arcR * 2), style = Stroke(strokeW))
}

private fun DrawScope.drawGoalNet(
    originX: Float,
    originY: Float,
    scale: Float,
    isTop: Boolean,
    ripple: Float,
    accentColor: Color
) {
    val left = originX + FootballEngine.GOAL_LEFT * scale
    val right = originX + FootballEngine.GOAL_RIGHT * scale
    val depth = (FootballEngine.GOAL_DEPTH + ripple * 2.2f) * scale
    val lineY = if (isTop) originY else originY + FootballEngine.PITCH_HEIGHT * scale
    val backY = if (isTop) lineY - depth else lineY + depth

    val netRectTop = min(lineY, backY)
    val netW = right - left

    // Net backdrop fill
    drawRect(
        color = Color.Black.copy(alpha = 0.36f),
        topLeft = Offset(left, netRectTop),
        size = Size(netW, depth)
    )

    // Crosshatch net mesh
    val meshColor = ChalkWhite.copy(alpha = 0.32f + ripple * 0.35f)
    val cols = 10
    for (i in 1 until cols) {
        val mx = left + (netW / cols) * i
        drawLine(meshColor, Offset(mx, lineY), Offset(mx, backY), strokeWidth = 0.45f * scale)
    }
    val rows = 3
    for (j in 1..rows) {
        val my = lineY + ((backY - lineY) / rows) * j
        drawLine(meshColor, Offset(left, my), Offset(right, my), strokeWidth = 0.45f * scale)
    }

    // Goal frame & accent crossbar glow
    val framePath = Path().apply {
        moveTo(left, lineY)
        lineTo(left, backY)
        lineTo(right, backY)
        lineTo(right, lineY)
    }
    drawPath(framePath, color = ChalkWhite, style = Stroke(width = 1.2f * scale, cap = StrokeCap.Round))

    // Posts
    val postR = FootballEngine.POST_RADIUS * scale * 1.15f
    drawCircle(accentColor, radius = postR * 1.3f, center = Offset(left, lineY))
    drawCircle(ChalkWhite, radius = postR, center = Offset(left, lineY))
    drawCircle(accentColor, radius = postR * 1.3f, center = Offset(right, lineY))
    drawCircle(ChalkWhite, radius = postR, center = Offset(right, lineY))
}

private fun DrawScope.drawPitchPlayer(
    player: PitchPlayer,
    center: Offset,
    scale: Float,
    jerseyColor: Color,
    trimColor: Color,
    isControlled: Boolean,
    hasBall: Boolean,
    shotCharge: Float,
    textMeasurer: TextMeasurer
) {
    val r = FootballEngine.PLAYER_RADIUS * scale

    // Tackle dust streak
    if (player.tackleTimer > 0f) {
        val tailX = center.x - cos(player.facingAngle) * r * 2.4f
        val tailY = center.y - sin(player.facingAngle) * r * 2.4f
        drawLine(
            color = ChalkWhite.copy(alpha = 0.45f),
            start = Offset(tailX, tailY),
            end = center,
            strokeWidth = r * 1.2f,
            cap = StrokeCap.Round
        )
    }

    // Controlled player glowing ring + directional pointer
    if (isControlled) {
        drawCircle(
            color = ElectricLime.copy(alpha = 0.25f),
            radius = r * 1.75f,
            center = center
        )
        drawCircle(
            color = ElectricLime,
            radius = r * 1.48f,
            center = center,
            style = Stroke(width = 0.85f * scale)
        )
        // Directional chevron ahead of active player
        val arrowDist = r * 1.9f
        val ax = center.x + cos(player.facingAngle) * arrowDist
        val ay = center.y + sin(player.facingAngle) * arrowDist
        drawCircle(color = ElectricLime, radius = 0.85f * scale, center = Offset(ax, ay))
    }

    // Shot charge radial bar around player
    if (isControlled && shotCharge > 0.02f) {
        val chargeColor = when {
            shotCharge > 0.78f -> CoralCrimson
            shotCharge > 0.45f -> ElectricLime
            else -> SkyCyan
        }
        drawArc(
            color = chargeColor,
            startAngle = -90f,
            sweepAngle = 360f * shotCharge,
            useCenter = false,
            topLeft = Offset(center.x - r * 2.0f, center.y - r * 2.0f),
            size = Size(r * 4.0f, r * 4.0f),
            style = Stroke(width = 1.15f * scale, cap = StrokeCap.Round)
        )
    }

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(center.x - r * 0.95f, center.y + r * 0.35f),
        size = Size(r * 1.9f, r * 0.9f)
    )

    // Animated running feet
    val stride = sin(player.stridePhase) * r * 0.42f
    val perpX = -sin(player.facingAngle)
    val perpY = cos(player.facingAngle)
    val fwdX = cos(player.facingAngle)
    val fwdY = sin(player.facingAngle)
    drawCircle(
        color = Color(0xFF1A1A1A),
        radius = r * 0.32f,
        center = Offset(center.x + perpX * r * 0.45f + fwdX * stride, center.y + perpY * r * 0.45f + fwdY * stride)
    )
    drawCircle(
        color = Color(0xFF1A1A1A),
        radius = r * 0.32f,
        center = Offset(center.x - perpX * r * 0.45f - fwdX * stride, center.y - perpY * r * 0.45f - fwdY * stride)
    )

    // Player torso / jersey circle
    drawCircle(
        color = if (player.stunTimer > 0f) jerseyColor.copy(alpha = 0.55f) else jerseyColor,
        radius = r,
        center = center
    )
    // Trim border
    drawCircle(
        color = if (hasBall) GoldTrophy else trimColor,
        radius = r,
        center = center,
        style = Stroke(width = 0.7f * scale)
    )

    // Goalkeeper gloves
    if (player.role == PlayerRole.GK) {
        drawCircle(
            color = ChalkWhite,
            radius = r * 0.28f,
            center = Offset(center.x + perpX * r * 0.95f + fwdX * r * 0.3f, center.y + perpY * r * 0.95f + fwdY * r * 0.3f)
        )
        drawCircle(
            color = ChalkWhite,
            radius = r * 0.28f,
            center = Offset(center.x - perpX * r * 0.95f + fwdX * r * 0.3f, center.y - perpY * r * 0.95f + fwdY * r * 0.3f)
        )
    }

    // Jersey number
    val numText = player.jerseyNumber.toString()
    val style = TextStyle(
        color = if (jerseyColor == ElectricLime || jerseyColor == GoldTrophy) TurfDark else ChalkWhite,
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (r * 0.72f).toSp()
    )
    val measured = textMeasurer.measure(numText, style)
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(
            center.x - measured.size.width / 2f,
            center.y - measured.size.height / 2f
        )
    )
}

private fun DrawScope.drawFootball(
    ballX: Float,
    ballY: Float,
    ballZ: Float,
    rotationDeg: Float,
    isPowerShot: Boolean,
    toScreen: (Float, Float) -> Offset,
    scale: Float
) {
    val groundPos = toScreen(ballX, ballY)
    val r = FootballEngine.BALL_RADIUS * scale

    // Ground shadow
    val shadowScale = (1f - (ballZ / 24f)).coerceIn(0.45f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.42f * shadowScale),
        topLeft = Offset(groundPos.x - r * shadowScale, groundPos.y + r * 0.25f),
        size = Size(r * 2f * shadowScale, r * 1.15f * shadowScale)
    )

    // Elevated visual position
    val visualCenter = toScreen(ballX, ballY - ballZ * 0.45f)
    val visualR = r * (1f + (ballZ / 28f).coerceAtMost(0.45f))

    if (isPowerShot) {
        drawCircle(
            color = ElectricLime.copy(alpha = 0.45f),
            radius = visualR * 1.65f,
            center = visualCenter
        )
    }

    drawCircle(
        color = ChalkWhite,
        radius = visualR,
        center = visualCenter
    )

    // Rotating pentagon panels
    rotate(degrees = rotationDeg, pivot = visualCenter) {
        val patchColor = Color(0xFF141B18)
        drawCircle(color = patchColor, radius = visualR * 0.34f, center = visualCenter)
        for (i in 0 until 5) {
            val angle = i * (2f * PI.toFloat() / 5f)
            val px = visualCenter.x + cos(angle) * visualR * 0.72f
            val py = visualCenter.y + sin(angle) * visualR * 0.72f
            drawCircle(color = patchColor, radius = visualR * 0.22f, center = Offset(px, py))
        }
    }

    drawCircle(
        color = Color(0xFF0D1512),
        radius = visualR,
        center = visualCenter,
        style = Stroke(width = 0.35f * scale)
    )
}
