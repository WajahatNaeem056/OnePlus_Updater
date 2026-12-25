package com.wajahatnaeem.oneplusupdater.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.font.FontWeight
import com.wajahatnaeem.oneplusupdater.ui.ToolHeader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText

/** The app's page header: large title with an optional tagline, or a back button and title on sub pages. */
@Composable
private fun PageHeader(title: String, subtitle: String?, onBack: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth()) {
        if (onBack != null) ToolHeader(title, onBack)
        else Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp))
    }
}

/** Room for the floating bar plus the system navigation inset. */
@Composable
private fun bottomRoom(bottom: Dp): Dp = bottom + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** A header that stays put above a body that scrolls. [content] gets the padding its body must apply. */
@Composable
fun CouiTitlePage(
    title: String, onBack: (() -> Unit)? = null, bottom: Dp = 104.dp,
    content: @Composable (Modifier, PaddingValues) -> Unit,
) {
    // statusBarsPadding adds nothing where a parent already applied it.
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)) { PageHeader(title, null, onBack) }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content(Modifier.fillMaxWidth().weight(1f), PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomRoom(bottom)))
        }
    }
}

@Composable
fun CouiPage(
    title: String, onBack: (() -> Unit)? = null, state: LazyListState = rememberLazyListState(),
    spacing: Dp = 12.dp, subtitle: String? = null, content: LazyListScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = state,
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomRoom(104.dp)),
            verticalArrangement = Arrangement.spacedBy(spacing)) {
            item { PageHeader(title, subtitle, onBack) }
            content()
        }
    }
}

/** COUI's group title. */
@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier) {
    CouiText(modifier = modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), text = text,
        kind = CouiTextKind.GroupTitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** COUI's Group card. The page already has the side margin, so only the card itself is drawn here. */
@Composable
fun Group(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(modifier.fillMaxWidth()) {
            if (title != null) GroupTitle(title)
            Column(Modifier.fillMaxWidth().clip(CouiPageDefaults.shape)
                .background(MaterialTheme.colorScheme.surfaceContainer), content = content)
        }
    }
}

@Composable
fun ItemTitle(text: String, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    CouiText(text = text, kind = CouiTextKind.ItemTitle, color = color)
}

@Composable
fun ItemSummary(text: String, maxLines: Int = Int.MAX_VALUE) {
    CouiText(text = text, kind = CouiTextKind.ItemSummary, color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}
