package com.wajahatnaeem.oneplusupdater.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** App theme values without Material. Colours are filled from COUI presets. */
data class ColorScheme(
    val primary: Color, val onPrimary: Color, val secondary: Color,
    val secondaryContainer: Color, val onSecondaryContainer: Color, val tertiary: Color,
    val background: Color, val onBackground: Color, val surface: Color, val onSurface: Color,
    val surfaceVariant: Color, val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color, val surfaceContainerLow: Color, val surfaceContainer: Color,
    val surfaceContainerHigh: Color, val surfaceContainerHighest: Color,
    val primaryContainer: Color, val onPrimaryContainer: Color,
    val outline: Color, val outlineVariant: Color, val error: Color, val onError: Color,
)

// Same metrics as the Material 3 type scale the screens were laid out with.
private fun style(size: Int, line: Int, spacing: Float = 0f, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp, fontWeight = weight,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

data class Typography(
    val headlineMedium: TextStyle = style(28, 36),
    val titleLarge: TextStyle = style(22, 28),
    val titleMedium: TextStyle = style(16, 24, 0.1f, FontWeight.Medium),
    val titleSmall: TextStyle = style(14, 20, 0.1f, FontWeight.Medium),
    val bodyLarge: TextStyle = style(16, 24, 0.5f),
    val bodyMedium: TextStyle = style(14, 20, 0.2f),
    val bodySmall: TextStyle = style(12, 16, 0.3f),
    val labelLarge: TextStyle = style(14, 20, 0.1f, FontWeight.Medium),
    val labelMedium: TextStyle = style(12, 16, 0.4f, FontWeight.Medium),
    val labelSmall: TextStyle = style(11, 16, 0.5f, FontWeight.Medium),
)

private val LocalColors = staticCompositionLocalOf<ColorScheme> { error("AppTheme is missing") }
private val LocalType = staticCompositionLocalOf { Typography() }
val LocalContentColor = compositionLocalOf { Color.Black }
val LocalTextStyle = compositionLocalOf { TextStyle.Default }

object AppTheme {
    val colorScheme: ColorScheme @Composable get() = LocalColors.current
    val typography: Typography @Composable get() = LocalType.current
}

@Composable
fun AppTheme(colorScheme: ColorScheme, typography: Typography = Typography(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalColors provides colorScheme, LocalType provides typography,
        LocalTextStyle provides typography.bodyLarge, LocalContentColor provides colorScheme.onSurface,
        content = content,
    )
}

@Composable
fun Text(
    text: AnnotatedString, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, fontStyle: FontStyle? = null, fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null, letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null, textAlign: TextAlign? = null, lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip, softWrap: Boolean = true, maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1, onTextLayout: (TextLayoutResult) -> Unit = {}, style: TextStyle = LocalTextStyle.current,
) {
    val resolved = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    val merged = style.merge(
        TextStyle(
            color = resolved, fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight,
            fontFamily = fontFamily, letterSpacing = letterSpacing, textDecoration = textDecoration,
            textAlign = textAlign ?: TextAlign.Unspecified, lineHeight = lineHeight,
        ),
    )
    BasicText(text, modifier, merged, onTextLayout, overflow, softWrap, maxLines, minLines)
}

@Composable
fun Text(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, fontStyle: FontStyle? = null, fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null, letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null, textAlign: TextAlign? = null, lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip, softWrap: Boolean = true, maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1, onTextLayout: (TextLayoutResult) -> Unit = {}, style: TextStyle = LocalTextStyle.current,
) = Text(AnnotatedString(text), modifier, color, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing,
    textDecoration, textAlign, lineHeight, overflow, softWrap, maxLines, minLines, onTextLayout, style)

@Composable
fun Icon(painter: Painter, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    val label = if (contentDescription == null) Modifier else Modifier.semantics {
        this.contentDescription = contentDescription
        role = Role.Image
    }
    val fallback = if (painter.intrinsicSize == Size.Unspecified) Modifier.size(24.dp) else Modifier
    Image(
        painter, null, modifier.then(fallback).then(label), contentScale = ContentScale.Fit,
        colorFilter = if (tint.isSpecified) ColorFilter.tint(tint) else null,
    )
}

@Composable
fun Icon(imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) =
    Icon(rememberVectorPainter(imageVector), contentDescription, modifier, tint)
