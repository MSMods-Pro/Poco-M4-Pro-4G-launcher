package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.IconPackStyle
import com.example.data.preferences.IconShapeOption
import com.example.system.AppRepository
import com.example.ui.theme.LocalAetherPalette
import com.example.ui.theme.LocalAetherSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun iconShapeFor(option: IconShapeOption): Shape = when (option) {
  IconShapeOption.SQUIRCLE -> RoundedCornerShape(percent = 28)
  IconShapeOption.CIRCLE -> CircleShape
  IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
  IconShapeOption.TEARDROP -> RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 50,
    bottomEndPercent = 14
  )
  IconShapeOption.HEXAGON -> GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(cx, cy)
    for (i in 0 until 6) {
      val angle = (PI / 3.0) * i - (PI / 2.0)
      val x = cx + (r * cos(angle)).toFloat()
      val y = cy + (r * sin(angle)).toFloat()
      if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconItem(
  packageName: String,
  activityName: String?,
  label: String,
  appRepository: AppRepository,
  showLabel: Boolean,
  iconSizeDp: Dp = LocalAetherSettings.current.iconSizeDp.dp,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val settings = LocalAetherSettings.current
  val palette = LocalAetherPalette.current
  val shape = remember(settings.iconShape) { iconShapeFor(settings.iconShape) }

  var iconBitmap by remember(packageName, activityName) { mutableStateOf<ImageBitmap?>(null) }
  LaunchedEffect(packageName, activityName) {
    iconBitmap = appRepository.getAppIcon(packageName, activityName.orEmpty())
  }

  val monochromeFilter = remember(settings.iconPackStyle, palette.accent) {
    if (settings.iconPackStyle == IconPackStyle.MONOCHROME_TINT) {
      val matrix = ColorMatrix().apply { setToSaturation(0.15f) }
      ColorFilter.colorMatrix(matrix)
    } else {
      null
    }
  }

  val cellHeight = if (showLabel) iconSizeDp + 28.dp else iconSizeDp + 8.dp

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier = modifier
      .fillMaxWidth()
      .height(cellHeight)
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(16.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick
      )
      .padding(horizontal = 2.dp, vertical = 2.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(iconSizeDp)
        .clip(shape)
        .then(
          when (settings.iconPackStyle) {
            IconPackStyle.GLASS_FRAME -> Modifier
              .background(palette.glassBase)
              .border(1.dp, palette.glassBorderStart, shape)
            IconPackStyle.MONOCHROME_TINT -> Modifier
              .background(palette.accent.copy(alpha = 0.18f))
              .border(1.dp, palette.accent.copy(alpha = 0.45f), shape)
            IconPackStyle.SYSTEM -> Modifier
          }
        )
    ) {
      val bmp = iconBitmap
      if (bmp != null) {
        val pad = when (settings.iconPackStyle) {
          IconPackStyle.SYSTEM -> 0.dp
          IconPackStyle.GLASS_FRAME -> 4.dp
          IconPackStyle.MONOCHROME_TINT -> 5.dp
        }
        Image(
          bitmap = bmp,
          contentDescription = label,
          contentScale = ContentScale.Crop,
          colorFilter = monochromeFilter,
          modifier = Modifier
            .fillMaxSize()
            .padding(pad)
            .clip(shape)
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.Apps,
          contentDescription = label,
          tint = palette.accent,
          modifier = Modifier.size(iconSizeDp * 0.52f)
        )
      }
    }

    if (showLabel) {
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = palette.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 2.dp)
      )
    }
  }
}
