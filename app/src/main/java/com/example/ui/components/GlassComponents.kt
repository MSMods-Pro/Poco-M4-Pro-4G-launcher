package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.WallpaperSource
import com.example.ui.theme.LocalAetherPalette
import com.example.ui.theme.LocalAetherSettings

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(24.dp),
  elevated: Boolean = false,
  borderWidth: Dp = 1.dp,
  content: @Composable BoxScope.() -> Unit
) {
  val palette = LocalAetherPalette.current
  val settings = LocalAetherSettings.current
  val bg = if (elevated) palette.glassElevated else palette.glassBase
  val shadowElevation = if (settings.effectiveShadowsEnabled) {
    if (elevated) 10.dp else 4.dp
  } else {
    0.dp
  }

  val borderBrush = Brush.linearGradient(
    colors = listOf(palette.glassBorderStart, palette.glassBorderEnd)
  )

  val sheenBrush = if (!settings.reduceShadows && settings.experienceMode != com.example.data.preferences.ExperienceMode.PERFORMANCE) {
    Brush.verticalGradient(
      colors = listOf(
        Color.White.copy(alpha = if (palette.isLight) 0.24f else 0.09f),
        Color.Transparent,
        palette.accent.copy(alpha = if (elevated) 0.06f else 0.02f)
      )
    )
  } else {
    null
  }

  Box(
    modifier = modifier
      .then(
        if (shadowElevation > 0.dp) {
          Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = palette.accent.copy(alpha = 0.2f),
            spotColor = palette.accent.copy(alpha = 0.25f)
          )
        } else {
          Modifier
        }
      )
      .clip(shape)
      .background(bg)
      .then(if (sheenBrush != null) Modifier.background(sheenBrush) else Modifier)
      .border(borderWidth, borderBrush, shape),
    content = content
  )
}

@Composable
fun GlassPill(
  modifier: Modifier = Modifier,
  elevated: Boolean = false,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit
) {
  val palette = LocalAetherPalette.current
  val shape = RoundedCornerShape(50)
  val borderBrush = Brush.linearGradient(
    colors = listOf(palette.glassBorderStart, palette.glassBorderEnd)
  )
  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier,
      shape = shape,
      color = if (elevated) palette.glassElevated else palette.glassBase,
      border = BorderStroke(1.dp, borderBrush)
    ) {
      Box(content = content)
    }
  } else {
    GlassCard(modifier = modifier, shape = shape, elevated = elevated, content = content)
  }
}

fun wallpaperDrawableRes(source: WallpaperSource): Int? = when (source) {
  WallpaperSource.AURORA -> R.drawable.img_wallpaper_aurora
  WallpaperSource.OBSIDIAN -> R.drawable.img_wallpaper_obsidian
  WallpaperSource.CRYSTAL -> R.drawable.img_wallpaper_crystal
  WallpaperSource.MIDNIGHT -> R.drawable.img_wallpaper_midnight
  WallpaperSource.CUSTOM_GALLERY, WallpaperSource.SYSTEM_WALLPAPER -> null
}

@Composable
fun AetherWallpaperBackground(
  settings: LauncherSettings,
  pageOffsetFraction: Float = 0f,
  applyOverlayBlur: Boolean = false,
  modifier: Modifier = Modifier
) {
  val palette = LocalAetherPalette.current
  val drawableRes = wallpaperDrawableRes(settings.wallpaperSource)

  val parallaxShiftX = if (settings.wallpaperParallax) {
    (-pageOffsetFraction * 44f)
  } else {
    0f
  }
  val blurDp = if (applyOverlayBlur && settings.effectiveBlurDp > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    settings.effectiveBlurDp.dp
  } else {
    0.dp
  }

  Box(modifier = modifier.fillMaxSize()) {
    when {
      settings.wallpaperSource == WallpaperSource.SYSTEM_WALLPAPER -> {
        // Window shows live/system wallpaper transparently; apply a gentle atmospheric vignette
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.30f))
              )
            )
        )
      }
      settings.wallpaperSource == WallpaperSource.CUSTOM_GALLERY && !settings.customWallpaperUri.isNullOrBlank() -> {
        AsyncImage(
          model = Uri.parse(settings.customWallpaperUri),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              if (settings.wallpaperParallax) {
                scaleX = 1.12f
                scaleY = 1.12f
                translationX = parallaxShiftX
              }
            }
            .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
        )
      }
      drawableRes != null -> {
        Image(
          painter = painterResource(id = drawableRes),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              if (settings.wallpaperParallax) {
                scaleX = 1.10f
                scaleY = 1.10f
                translationX = parallaxShiftX
              }
            }
            .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
        )
      }
    }

    // Subtle legibility gradient at top and bottom edges
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              if (palette.isLight) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.25f),
              Color.Transparent,
              if (palette.isLight) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.38f)
            )
          )
        )
    )
  }
}
