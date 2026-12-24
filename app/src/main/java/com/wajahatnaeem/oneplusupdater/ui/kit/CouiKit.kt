package com.wajahatnaeem.oneplusupdater.ui.kit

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
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CardColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldColors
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
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.theme.CouiTheme
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.progressbar.ProgressBar as CouiProgressBar
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.textfield.TextField as CouiTextField
import androidx.compose.material3.LinearProgressIndicator as MaterialLinearProgress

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
            LocalTextStyle provides MaterialTheme.typography.labelLarge,
        ) { content() }
    }
}

@Composable
fun Button(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, colors: ButtonColors? = null, content: @Composable RowScope.() -> Unit,
) = AppButtonBase(onClick, modifier, enabled, CouiButtonStyle.Primary,
    CouiButtonDefaults.primaryColors(dark = CouiTheme.isDark), CouiButtonDefaults.contentPadding, content)

@Composable
fun FilledTonalButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, colors: ButtonColors? = null, contentPadding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) = AppButtonBase(onClick, modifier, enabled, CouiButtonStyle.Secondary,
    CouiButtonDefaults.secondaryColors(CouiTheme.isDark), contentPadding ?: CouiButtonDefaults.contentPadding, content)

@Composable
fun OutlinedButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, colors: ButtonColors? = null, content: @Composable RowScope.() -> Unit,
) = FilledTonalButton(onClick, modifier, enabled, content = content)

@Composable
fun TextButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape? = null, colors: ButtonColors? = null, content: @Composable RowScope.() -> Unit,
) = AppButtonBase(onClick, modifier, enabled, CouiButtonStyle.Transparent,
    CouiButtonDefaults.transparentColors(CouiTheme.isDark).copy(content = MaterialTheme.colorScheme.primary), CouiButtonDefaults.contentPadding, content)

@Composable
fun AssistChip(onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null, shape: Shape? = null) {
    FilledTonalButton(onClick, modifier) { leadingIcon?.invoke(); label() }
}

@Composable
fun Card(
    modifier: Modifier = Modifier, shape: Shape? = null, colors: CardColors? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val container = colors?.containerColor ?: MaterialTheme.colorScheme.surfaceContainer
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(modifier.clip(CouiPageDefaults.shape).background(container), content = content)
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
    shape: Shape? = null, colors: TextFieldColors? = null, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(modifier.clip(CouiPageDefaults.shape).background(MaterialTheme.colorScheme.surfaceContainer)) {
            CouiTextField(
                modifier = Modifier.fillMaxWidth(), value = value, onValueChange = onValueChange, enabled = enabled,
                maxLines = if (singleLine) 1 else 6, title = label, placeholder = placeholder,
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

/** COUI-Kit has no indeterminate bar, so this one stays Material with COUI colours. */
@Composable
fun LinearProgressIndicator(modifier: Modifier = Modifier,
    color: Color = Color.Unspecified, trackColor: Color = Color.Unspecified,
    gapSize: Dp = 0.dp, drawStopIndicator: Any? = null) {
    MaterialLinearProgress(modifier = modifier)
}

@Composable
fun PillDropdown(expanded: Boolean, onDismiss: () -> Unit, labels: List<String>, selectedIndex: Int, onPick: (Int) -> Unit) {
    CouiMenu(
        expanded = expanded, onDismissRequest = onDismiss,
        items = labels.mapIndexed { i, text -> CouiMenuItem(value = i, text = text, selected = i == selectedIndex) },
        onItemClick = { onPick(it.value) },
    )
}
