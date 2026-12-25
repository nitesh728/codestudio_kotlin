package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Css
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Html
import androidx.compose.material.icons.filled.Javascript
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.SyntaxLanguage
import com.example.ui.theme.CodeStudioThemeTokens

@Composable
fun CodeStudioLogoMark(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val palette = CodeStudioThemeTokens.palette
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF4F37B8), Color(0xFF211C42))
                )
            )
            .border(1.dp, palette.accentBorder.copy(alpha = 0.65f), RoundedCornerShape(9.dp)),
    ) {
        Canvas(modifier = Modifier.size(size * 0.68f)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.12f
            val leftBracket = Path().apply {
                moveTo(w * 0.34f, h * 0.24f)
                lineTo(w * 0.10f, h * 0.50f)
                lineTo(w * 0.34f, h * 0.76f)
            }
            val rightBracket = Path().apply {
                moveTo(w * 0.66f, h * 0.24f)
                lineTo(w * 0.90f, h * 0.50f)
                lineTo(w * 0.66f, h * 0.76f)
            }
            drawPath(leftBracket, color = Color(0xFFA78BFA), style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(rightBracket, color = Color(0xFF4FC3F7), style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(
                color = Color(0xFFEDE9FE),
                start = Offset(w * 0.56f, h * 0.16f),
                end = Offset(w * 0.44f, h * 0.84f),
                strokeWidth = sw * 0.95f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Custom Jetpack Compose Canvas artwork evoking the glowing laptop & violet crystal motif
 * from the design reference without external bitmap assets.
 */
@Composable
fun HeroStudioIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Ambient violet & cyan radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x667C5CFC), Color.Transparent),
                center = Offset(w * 0.58f, h * 0.50f),
                radius = w * 0.55f,
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.58f, h * 0.50f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x404FC3F7), Color.Transparent),
                center = Offset(w * 0.74f, h * 0.36f),
                radius = w * 0.35f,
            ),
            radius = w * 0.35f,
            center = Offset(w * 0.74f, h * 0.36f),
        )

        // Back crystal shard
        val crystalLeft = Path().apply {
            moveTo(w * 0.24f, h * 0.82f)
            lineTo(w * 0.18f, h * 0.40f)
            lineTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.36f, h * 0.44f)
            lineTo(w * 0.33f, h * 0.82f)
            close()
        }
        drawPath(
            crystalLeft,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xAA8B5CF6), Color(0x443B248A)),
                start = Offset(w * 0.22f, h * 0.18f),
                end = Offset(w * 0.34f, h * 0.82f),
            ),
        )
        drawPath(crystalLeft, color = Color(0x66C4B5FD), style = Stroke(1.5f))

        // Secondary right shard
        val crystalRight = Path().apply {
            moveTo(w * 0.80f, h * 0.84f)
            lineTo(w * 0.86f, h * 0.52f)
            lineTo(w * 0.94f, h * 0.62f)
            lineTo(w * 0.90f, h * 0.84f)
            close()
        }
        drawPath(
            crystalRight,
            brush = Brush.linearGradient(listOf(Color(0x884FC3F7), Color(0x333D2985))),
        )

        // Laptop screen lid
        val lidX = w * 0.32f
        val lidY = h * 0.18f
        val lidW = w * 0.50f
        val lidH = h * 0.50f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF28264A), Color(0xFF161529))),
            topLeft = Offset(lidX, lidY),
            size = Size(lidW, lidH),
            cornerRadius = CornerRadius(14f, 14f),
        )
        drawRoundRect(
            color = Color(0xFF7C5CFC),
            topLeft = Offset(lidX, lidY),
            size = Size(lidW, lidH),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(2.2f),
        )

        // Inner screen glow
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF3E2BA8), Color(0xFF1D4E89)),
                start = Offset(lidX, lidY),
                end = Offset(lidX + lidW, lidY + lidH),
            ),
            topLeft = Offset(lidX + 10f, lidY + 10f),
            size = Size(lidW - 20f, lidH - 20f),
            cornerRadius = CornerRadius(8f, 8f),
        )

        // Glowing </> inside laptop screen
        val cx = lidX + lidW / 2f
        val cy = lidY + lidH / 2f
        val g = lidH * 0.16f
        val lPath = Path().apply {
            moveTo(cx - g * 0.7f, cy - g * 0.8f)
            lineTo(cx - g * 1.5f, cy)
            lineTo(cx - g * 0.7f, cy + g * 0.8f)
        }
        val rPath = Path().apply {
            moveTo(cx + g * 0.7f, cy - g * 0.8f)
            lineTo(cx + g * 1.5f, cy)
            lineTo(cx + g * 0.7f, cy + g * 0.8f)
        }
        drawPath(lPath, color = Color(0xFF7DD3FC), style = Stroke(5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(rPath, color = Color(0xFFC4B5FD), style = Stroke(5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(
            color = Color.White,
            start = Offset(cx + g * 0.25f, cy - g * 0.95f),
            end = Offset(cx - g * 0.25f, cy + g * 0.95f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )

        // Laptop base deck
        val basePath = Path().apply {
            moveTo(lidX - 18f, lidY + lidH + 2f)
            lineTo(lidX + lidW + 18f, lidY + lidH + 2f)
            lineTo(lidX + lidW + 46f, lidY + lidH + h * 0.16f)
            lineTo(lidX - 46f, lidY + lidH + h * 0.16f)
            close()
        }
        drawPath(
            basePath,
            brush = Brush.verticalGradient(listOf(Color(0xFF3A3566), Color(0xFF19172E))),
        )
        drawPath(basePath, color = Color(0xFF6D5BD0), style = Stroke(1.6f))
    }
}

@Composable
fun FileTypeIcon(
    name: String,
    isDirectory: Boolean,
    isExpanded: Boolean = false,
    size: Dp = 18.dp,
) {
    val palette = CodeStudioThemeTokens.palette
    val icon = when {
        isDirectory && isExpanded -> Icons.Filled.FolderOpen
        isDirectory -> Icons.Filled.Folder
        else -> when (SyntaxLanguage.fromFileName(name)) {
            SyntaxLanguage.DART, SyntaxLanguage.KOTLIN, SyntaxLanguage.JAVA -> Icons.Filled.Code
            SyntaxLanguage.JSON, SyntaxLanguage.YAML -> Icons.Filled.DataObject
            SyntaxLanguage.HTML, SyntaxLanguage.XML -> Icons.Filled.Html
            SyntaxLanguage.CSS -> Icons.Filled.Css
            SyntaxLanguage.JAVASCRIPT -> Icons.Filled.Javascript
            SyntaxLanguage.GRADLE -> Icons.Filled.Settings
            SyntaxLanguage.SHELL -> Icons.Filled.Terminal
            else -> Icons.Filled.Description
        }
    }
    val tint = when {
        isDirectory -> palette.folderColor
        else -> when (SyntaxLanguage.fromFileName(name)) {
            SyntaxLanguage.DART -> Color(0xFF40C4FF)
            SyntaxLanguage.KOTLIN -> Color(0xFFB388FF)
            SyntaxLanguage.JAVA -> Color(0xFFFF8A65)
            SyntaxLanguage.XML -> Color(0xFFFFB74D)
            SyntaxLanguage.GRADLE -> Color(0xFF4DD0E1)
            SyntaxLanguage.JSON -> Color(0xFFFFD54F)
            SyntaxLanguage.YAML -> Color(0xFFE040FB)
            SyntaxLanguage.HTML -> Color(0xFFFF6E40)
            SyntaxLanguage.CSS -> Color(0xFF448AFF)
            SyntaxLanguage.JAVASCRIPT -> Color(0xFFFFEE58)
            SyntaxLanguage.PYTHON -> Color(0xFF66BB6A)
            SyntaxLanguage.MARKDOWN -> Color(0xFF90CAF9)
            SyntaxLanguage.SHELL -> Color(0xFF80CBC4)
            SyntaxLanguage.PLAIN -> palette.textSecondary
        }
    }
    Icon(
        imageVector = icon,
        contentDescription = name,
        tint = tint,
        modifier = Modifier.size(size),
    )
}
