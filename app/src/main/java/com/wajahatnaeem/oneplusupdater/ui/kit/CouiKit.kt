package com.wajahatnaeem.oneplusupdater.ui.kit

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonColors
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.menu.CouiMenuDefaults
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.theme.CouiTheme
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.progressbar.ProgressBar as CouiProgressBar
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.textfield.TextField as CouiTextField

// COUI-Kit components behind the call shapes the screens already use.

@Composable
private fun AppButtonBase(
    onClick: () -> Unit, modifier: Modifier, enabled: Boolean, style: CouiButtonStyle,
    colors: CouiButtonColors, padding: PaddingValues, content: @Composable RowScope.() -> Unit,
) {
    CouiButton(modifier = modifier, onClick = onClick, enabled = enabled, style = style, colors = colors,
        contentPadding = padding) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) colors.content else colors.disabledContent,
            LocalTextStyle provides AppTheme.typography.labelLarge,
        ) { content() }
    }
}

@Composable
fun Button(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, content: @Composable RowScope.() -> Unit,
) = AppButtonBase(onClick, modifier, enabled, CouiButtonStyle.Primary,
    CouiButtonDefaults.primaryColors(dark = CouiTheme.isDark), CouiButtonDefaults.contentPadding, content)

@Composable
fun FilledTonalButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, contentPadding: PaddingValues? = null, colors: CouiButtonColors? = null,
    content: @Composable RowScope.() -> Unit,
) = AppButtonBase(onClick, modifier, enabled, CouiButtonStyle.Secondary,
    colors ?: CouiButtonDefaults.secondaryColors(CouiTheme.isDark), contentPadding ?: CouiButtonDefaults.contentPadding, content)

@Composable
fun OutlinedButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, content: @Composable RowScope.() -> Unit,
) = FilledTonalButton(onClick, modifier, enabled, content = content)

/** Plain text action: no pill, glass or ripple behind it. */
@Composable
fun TextButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val color = AppTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.4f)
    Row(
        modifier.clickable(interactionSource = null, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides color, LocalTextStyle provides AppTheme.typography.labelLarge) { content() }
    }
}

@Composable
fun AssistChip(onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null, shape: Shape? = null) {
    FilledTonalButton(onClick, modifier) { leadingIcon?.invoke(); label() }
}

/** Corner radius of every card, as round as before the COUI change. */
val AppCardShape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp)

@Composable
fun Card(
    modifier: Modifier = Modifier, shape: Shape? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val container = AppTheme.colorScheme.surfaceContainer
    CompositionLocalProvider(LocalContentColor provides AppTheme.colorScheme.onSurface) {
        Column(modifier.clip(AppCardShape).background(container), content = content)
    }
}

@Composable
fun Switch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    CouiSwitch(modifier = modifier, checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
}

@Composable
fun Checkbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier.size(44.dp).toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center,
    ) { CouiCheckbox(modifier = Modifier.size(22.dp), checked = checked, enabled = enabled) }
}

@Composable
fun HorizontalDivider(modifier: Modifier = Modifier, thickness: Dp = 0.5.dp, color: Color = Color.Unspecified) {
    CouiDivider(modifier = modifier, startIndent = 0.dp, endIndent = 0.dp)
}

@Composable
fun OutlinedTextField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    singleLine: Boolean = false, label: String? = null, placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null, trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape? = null, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    CompositionLocalProvider(LocalContentColor provides AppTheme.colorScheme.onSurface) {
        val fieldShape = shape ?: androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
        Box(modifier.clip(fieldShape).border(1.dp, AppTheme.colorScheme.outline, fieldShape)) {
            CouiTextField(
                modifier = Modifier.fillMaxWidth(), value = value, onValueChange = onValueChange, enabled = enabled,
                maxLines = if (singleLine) 1 else 6, placeholder = label ?: placeholder,
                leading = leadingIcon, trailing = trailingIcon, keyboardOptions = keyboardOptions,
            )
        }
    }
}

@Composable
fun LinearProgressIndicator(progress: () -> Float, modifier: Modifier = Modifier,
    color: Color = Color.Unspecified, trackColor: Color = Color.Unspecified,
    gapSize: Dp = 0.dp, drawStopIndicator: Any? = null) {
    val value = progress().let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
    CouiProgressBar(modifier = modifier, progress = value, playing = false, thickness = 6.dp)
}

/** COUI-Kit has no indeterminate bar, so this draws one in COUI's accent and track colours. */
@Composable
fun LinearProgressIndicator(modifier: Modifier = Modifier,
    color: Color = Color.Unspecified, trackColor: Color = Color.Unspecified,
    gapSize: Dp = 0.dp, drawStopIndicator: Any? = null) {
    val accent = CouiTheme.colorScheme.controlAccent
    val track = AppTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val x by rememberInfiniteTransition(label = "bar").animateFloat(
        initialValue = -0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing)), label = "x",
    )
    Canvas(modifier.height(6.dp).clip(CircleShape)) {
        drawRect(track)
        drawRoundRect(accent, topLeft = Offset(size.width * x, 0f), size = Size(size.width * 0.4f, size.height),
            cornerRadius = CornerRadius(size.height / 2f))
    }
}

/** ColorOS style loading ring: a faint track with a rounded accent arc turning on it. */
@Composable
fun CircularProgressIndicator(modifier: Modifier = Modifier, strokeWidth: Dp = 4.dp, color: Color = Color.Unspecified) {
    val accent = CouiTheme.colorScheme.controlAccent
    val track = AppTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val angle by rememberInfiniteTransition(label = "spin").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing)), label = "angle",
    )
    Canvas(modifier.size(40.dp)) {
        val width = strokeWidth.toPx()
        val arcSize = Size(size.width - width, size.height - width)
        val origin = Offset(width / 2f, width / 2f)
        drawArc(track, 0f, 360f, false, origin, arcSize, style = Stroke(width))
        drawArc(accent, angle - 90f, 100f, false, origin, arcSize, style = Stroke(width, cap = StrokeCap.Round))
    }
}

@Composable
fun PillDropdown(expanded: Boolean, onDismiss: () -> Unit, labels: List<String>, selectedIndex: Int, onPick: (Int) -> Unit) {
    CouiMenu(
        expanded = expanded, onDismissRequest = onDismiss,
        items = labels.mapIndexed { i, text -> CouiMenuItem(value = i, text = text) },
        onItemClick = { onPick(it.value) },
        style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape),
    )
}

/** Filled capsule search field in the style of the COUI-Kit demo search bar. */
@Composable
fun CouiSearchField(value: String, onValueChange: (String) -> Unit, hint: String,
    leading: @Composable () -> Unit) {
    val colors = com.itos.coui.search.CouiSearchBarDefaults.colors()
    val style = AppTheme.typography.bodyLarge
    BasicTextField(
        value = value, onValueChange = onValueChange, singleLine = true,
        textStyle = style.copy(color = colors.foreground),
        cursorBrush = SolidColor(CouiTheme.colorScheme.controlAccent),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { field ->
            Row(Modifier.fillMaxWidth().height(47.dp)
                .background(colors.fallbackBackground, CircleShape)
                .border(1.dp, colors.foreground.copy(alpha = 0.08f), CircleShape)
                .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                leading()
                Spacer(Modifier.width(10.dp))
                Box {
                    if (value.isEmpty()) androidx.compose.foundation.text.BasicText(hint, style = style.copy(color = colors.secondary))
                    field()
                }
            }
        },
    )
}
