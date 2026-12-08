package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CharacterRole
import com.example.ui.theme.ComicInk
import com.example.ui.theme.MainHeroCoral
import com.example.ui.theme.SidekickCobalt

@Composable
fun CartoonCharacterAvatar(
  role: CharacterRole,
  isSpeaking: Boolean,
  isSelected: Boolean,
  amplitude: Float,
  modifier: Modifier = Modifier,
  size: Dp = 84.dp,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "blink_bounce")
  val idleBob by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(1600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "idleBob",
    )

  val mouthOpen by
    animateFloatAsState(
      targetValue = if (isSpeaking) amplitude.coerceIn(0.18f, 1.0f) else 0.05f,
      animationSpec = tween(durationMillis = 70),
      label = "mouthOpen",
    )

  val speakOffsetY = if (isSpeaking) -(mouthOpen * 6f) else -(idleBob * 2f)

  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val inkWidth = w * 0.036f
    val bgColor =
      if (role == CharacterRole.MAIN) {
        if (isSelected || isSpeaking) Color(0xFFFFD8C8) else Color(0xFFFFEFE8)
      } else {
        if (isSelected || isSpeaking) Color(0xFFCEE0FF) else Color(0xFFEAF1FF)
      }

    // Comic backdrop circle
    drawCircle(
      color = bgColor,
      radius = w * 0.46f,
      center = Offset(w * 0.5f, h * 0.52f),
    )
    drawCircle(
      color = if (isSpeaking) (if (role == CharacterRole.MAIN) MainHeroCoral else SidekickCobalt) else ComicInk,
      radius = w * 0.46f,
      center = Offset(w * 0.5f, h * 0.52f),
      style = Stroke(width = inkWidth),
    )

    translate(top = speakOffsetY) {
      if (role == CharacterRole.MAIN) {
        drawMainHero(w, h, inkWidth, mouthOpen, isSpeaking)
      } else {
        drawSidekick(w, h, inkWidth, mouthOpen, isSpeaking)
      }
    }
  }
}

private fun DrawScope.drawMainHero(
  w: Float,
  h: Float,
  ink: Float,
  mouthOpen: Float,
  isSpeaking: Boolean,
) {
  val skin = Color(0xFFF7C9A6)
  val hoodie = MainHeroCoral
  val hair = Color(0xFF202026)

  // Shoulders / Hoodie
  val bodyPath =
    Path().apply {
      moveTo(w * 0.22f, h * 0.94f)
      quadraticTo(w * 0.25f, h * 0.72f, w * 0.5f, h * 0.72f)
      quadraticTo(w * 0.75f, h * 0.72f, w * 0.78f, h * 0.94f)
      close()
    }
  drawPath(bodyPath, color = hoodie)
  drawPath(bodyPath, color = ComicInk, style = Stroke(width = ink, join = StrokeJoin.Round))

  // Headphone band
  drawArc(
    color = Color(0xFF27272A),
    startAngle = 190f,
    sweepAngle = 160f,
    useCenter = false,
    topLeft = Offset(w * 0.21f, h * 0.16f),
    size = Size(w * 0.58f, h * 0.50f),
    style = Stroke(width = w * 0.065f, cap = StrokeCap.Round),
  )

  // Ears / Headphone cups
  drawRoundRect(
    color = Color(0xFF3F3F46),
    topLeft = Offset(w * 0.18f, h * 0.41f),
    size = Size(w * 0.09f, h * 0.18f),
    cornerRadius = CornerRadius(w * 0.04f),
  )
  drawRoundRect(
    color = ComicInk,
    topLeft = Offset(w * 0.18f, h * 0.41f),
    size = Size(w * 0.09f, h * 0.18f),
    cornerRadius = CornerRadius(w * 0.04f),
    style = Stroke(width = ink * 0.8f),
  )
  drawRoundRect(
    color = Color(0xFF3F3F46),
    topLeft = Offset(w * 0.73f, h * 0.41f),
    size = Size(w * 0.09f, h * 0.18f),
    cornerRadius = CornerRadius(w * 0.04f),
  )
  drawRoundRect(
    color = ComicInk,
    topLeft = Offset(w * 0.73f, h * 0.41f),
    size = Size(w * 0.09f, h * 0.18f),
    cornerRadius = CornerRadius(w * 0.04f),
    style = Stroke(width = ink * 0.8f),
  )

  // Face oval
  drawRoundRect(
    color = skin,
    topLeft = Offset(w * 0.27f, h * 0.26f),
    size = Size(w * 0.46f, h * 0.49f),
    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
  )
  drawRoundRect(
    color = ComicInk,
    topLeft = Offset(w * 0.27f, h * 0.26f),
    size = Size(w * 0.46f, h * 0.49f),
    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
    style = Stroke(width = ink),
  )

  // Spiky stylized cartoon hair
  val hairPath =
    Path().apply {
      moveTo(w * 0.26f, h * 0.40f)
      lineTo(w * 0.24f, h * 0.28f)
      lineTo(w * 0.34f, h * 0.20f)
      lineTo(w * 0.42f, h * 0.26f)
      lineTo(w * 0.50f, h * 0.17f)
      lineTo(w * 0.60f, h * 0.25f)
      lineTo(w * 0.69f, h * 0.21f)
      lineTo(w * 0.75f, h * 0.32f)
      lineTo(w * 0.73f, h * 0.40f)
      quadraticTo(w * 0.55f, h * 0.30f, w * 0.26f, h * 0.40f)
      close()
    }
  drawPath(hairPath, color = hair)
  drawPath(hairPath, color = ComicInk, style = Stroke(width = ink * 0.85f, join = StrokeJoin.Round))

  // Expressive eyebrows
  val browLift = if (isSpeaking) -w * 0.025f else 0f
  drawLine(
    color = ComicInk,
    start = Offset(w * 0.35f, h * 0.40f + browLift),
    end = Offset(w * 0.45f, h * 0.42f + browLift),
    strokeWidth = ink * 0.9f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = ComicInk,
    start = Offset(w * 0.55f, h * 0.42f + browLift),
    end = Offset(w * 0.65f, h * 0.39f + browLift),
    strokeWidth = ink * 0.9f,
    cap = StrokeCap.Round,
  )

  // Cartoon eyes
  drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.40f, h * 0.49f))
  drawCircle(color = ComicInk, radius = w * 0.055f, center = Offset(w * 0.40f, h * 0.49f), style = Stroke(width = ink * 0.75f))
  drawCircle(color = ComicInk, radius = w * 0.024f, center = Offset(w * 0.41f, h * 0.49f))

  drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.60f, h * 0.49f))
  drawCircle(color = ComicInk, radius = w * 0.055f, center = Offset(w * 0.60f, h * 0.49f), style = Stroke(width = ink * 0.75f))
  drawCircle(color = ComicInk, radius = w * 0.024f, center = Offset(w * 0.59f, h * 0.49f))

  // Animated talking mouth
  if (mouthOpen > 0.14f) {
    val mouthH = (h * 0.04f) + (h * 0.10f * mouthOpen)
    drawOval(
      color = Color(0xFF7F1D1D),
      topLeft = Offset(w * 0.42f, h * 0.59f),
      size = Size(w * 0.16f, mouthH),
    )
    drawOval(
      color = ComicInk,
      topLeft = Offset(w * 0.42f, h * 0.59f),
      size = Size(w * 0.16f, mouthH),
      style = Stroke(width = ink * 0.75f),
    )
  } else {
    // Confident smirk
    val smirk =
      Path().apply {
        moveTo(w * 0.42f, h * 0.62f)
        quadraticTo(w * 0.51f, h * 0.67f, w * 0.59f, h * 0.61f)
      }
    drawPath(smirk, color = ComicInk, style = Stroke(width = ink * 0.85f, cap = StrokeCap.Round))
  }
}

private fun DrawScope.drawSidekick(
  w: Float,
  h: Float,
  ink: Float,
  mouthOpen: Float,
  isSpeaking: Boolean,
) {
  val skin = Color(0xFFF3BF99)
  val shirt = SidekickCobalt
  val capColor = Color(0xFF1D4ED8)

  // Tee shirt
  val bodyPath =
    Path().apply {
      moveTo(w * 0.24f, h * 0.94f)
      quadraticTo(w * 0.27f, h * 0.73f, w * 0.5f, h * 0.73f)
      quadraticTo(w * 0.73f, h * 0.73f, w * 0.76f, h * 0.94f)
      close()
    }
  drawPath(bodyPath, color = shirt)
  drawPath(bodyPath, color = ComicInk, style = Stroke(width = ink, join = StrokeJoin.Round))

  // Ears
  drawCircle(color = skin, radius = w * 0.06f, center = Offset(w * 0.25f, h * 0.51f))
  drawCircle(color = ComicInk, radius = w * 0.06f, center = Offset(w * 0.25f, h * 0.51f), style = Stroke(width = ink * 0.8f))
  drawCircle(color = skin, radius = w * 0.06f, center = Offset(w * 0.75f, h * 0.51f))
  drawCircle(color = ComicInk, radius = w * 0.06f, center = Offset(w * 0.75f, h * 0.51f), style = Stroke(width = ink * 0.8f))

  // Round goofy face
  drawRoundRect(
    color = skin,
    topLeft = Offset(w * 0.27f, h * 0.28f),
    size = Size(w * 0.46f, h * 0.47f),
    cornerRadius = CornerRadius(w * 0.23f, w * 0.23f),
  )
  drawRoundRect(
    color = ComicInk,
    topLeft = Offset(w * 0.27f, h * 0.28f),
    size = Size(w * 0.46f, h * 0.47f),
    cornerRadius = CornerRadius(w * 0.23f, w * 0.23f),
    style = Stroke(width = ink),
  )

  // Backwards baseball cap
  val capPath =
    Path().apply {
      moveTo(w * 0.26f, h * 0.36f)
      quadraticTo(w * 0.50f, h * 0.14f, w * 0.74f, h * 0.36f)
      close()
    }
  drawPath(capPath, color = capColor)
  drawPath(capPath, color = ComicInk, style = Stroke(width = ink * 0.9f, join = StrokeJoin.Round))

  // Side cap brim
  drawRoundRect(
    color = Color(0xFFFACC15),
    topLeft = Offset(w * 0.62f, h * 0.31f),
    size = Size(w * 0.22f, h * 0.07f),
    cornerRadius = CornerRadius(w * 0.03f),
  )
  drawRoundRect(
    color = ComicInk,
    topLeft = Offset(w * 0.62f, h * 0.31f),
    size = Size(w * 0.22f, h * 0.07f),
    cornerRadius = CornerRadius(w * 0.03f),
    style = Stroke(width = ink * 0.75f),
  )

  // Big round comic glasses
  drawCircle(color = Color.White, radius = w * 0.085f, center = Offset(w * 0.39f, h * 0.49f))
  drawCircle(color = ComicInk, radius = w * 0.085f, center = Offset(w * 0.39f, h * 0.49f), style = Stroke(width = ink * 0.9f))
  drawCircle(color = Color.White, radius = w * 0.085f, center = Offset(w * 0.61f, h * 0.49f))
  drawCircle(color = ComicInk, radius = w * 0.085f, center = Offset(w * 0.61f, h * 0.49f), style = Stroke(width = ink * 0.9f))
  drawLine(
    color = ComicInk,
    start = Offset(w * 0.475f, h * 0.49f),
    end = Offset(w * 0.525f, h * 0.49f),
    strokeWidth = ink * 0.85f,
  )

  // Goofy wide pupils
  val pupilOffset = if (isSpeaking) -w * 0.01f else 0f
  drawCircle(color = ComicInk, radius = w * 0.030f, center = Offset(w * 0.40f, h * 0.49f + pupilOffset))
  drawCircle(color = ComicInk, radius = w * 0.030f, center = Offset(w * 0.60f, h * 0.49f + pupilOffset))

  // Animated goofy mouth
  if (mouthOpen > 0.14f) {
    val mouthH = (h * 0.045f) + (h * 0.11f * mouthOpen)
    drawOval(
      color = Color(0xFF991B1B),
      topLeft = Offset(w * 0.41f, h * 0.60f),
      size = Size(w * 0.18f, mouthH),
    )
    drawOval(
      color = ComicInk,
      topLeft = Offset(w * 0.41f, h * 0.60f),
      size = Size(w * 0.18f, mouthH),
      style = Stroke(width = ink * 0.75f),
    )
  } else {
    val grin =
      Path().apply {
        moveTo(w * 0.41f, h * 0.62f)
        quadraticTo(w * 0.50f, h * 0.69f, w * 0.59f, h * 0.62f)
      }
    drawPath(grin, color = ComicInk, style = Stroke(width = ink * 0.85f, cap = StrokeCap.Round))
  }
}

@Composable
fun AudioWaveformRow(
  bars: List<Float>,
  progress: Float,
  accentColor: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val safeBars = if (bars.isEmpty()) List(32) { 0.25f } else bars
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .height(36.dp)
        .clip(RoundedCornerShape(8.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    safeBars.forEachIndexed { index, amplitude ->
      val barProgress = index.toFloat() / safeBars.size.toFloat()
      val isPlayed = barProgress <= progress && progress > 0f
      val barHeightFraction = amplitude.coerceIn(0.14f, 1.0f)
      Box(
        modifier =
          Modifier
            .weight(1f)
            .height((32f * barHeightFraction).dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (isPlayed) accentColor else Color(0xFFD6D3C9))
      )
    }
  }
}
