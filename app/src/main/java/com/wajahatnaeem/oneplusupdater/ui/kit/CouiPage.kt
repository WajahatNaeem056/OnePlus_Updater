package com.wajahatnaeem.oneplusupdater.ui.kit

import com.wajahatnaeem.oneplusupdater.R
import com.wajahatnaeem.oneplusupdater.flasher.Str
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.text.CouiTextKind
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.topappbar.TopAppBarButton
import com.wajahatnaeem.oneplusupdater.ui.AppIcons
import com.itos.coui.text.Text as CouiText

/** COUI's round back button on Android 14+ (press motion and light), a plain circle below that. */
@Composable
private fun BackButton(onBack: () -> Unit) {
    val background = AppTheme.colorScheme.background
    if (Build.VERSION.SDK_INT >= 34) {
        val backdrop = rememberCouiBackdrop()
        val style = CouiTopAppBarButtonDefaults.style(dark = background.luminance() <= 0.5f)
        Box {
            // The button samples what is behind it, so the source is a sibling and not its parent.
            Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(background))
            TopAppBarButton(onClick = onBack, backdrop = backdrop,
                style = style.copy(contentColor = AppTheme.colorScheme.onSurface)) {
                Icon(AppIcons.ArrowBack, Str.get(R.string.back), Modifier.size(24.dp))
            }
        }
    } else {
        IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(AppTheme.colorScheme.surfaceContainerHigh)) {
            Icon(AppIcons.ArrowBack, Str.get(R.string.back), Modifier.size(24.dp))
        }
    }
}

/** A sub page with the back button and large title on one line. [content] gets the padding its scrolling body must apply. */
@Composable
fun CouiTitlePage(
    title: String, scrollState: ScrollableState, onBack: (() -> Unit)? = null, bottom: Dp = 104.dp,
    content: @Composable (Modifier, PaddingValues) -> Unit,
) {
    val room = bottom + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val padding = PaddingValues(start = 16.dp, end = 16.dp, bottom = room)
    CompositionLocalProvider(LocalContentColor provides AppTheme.colorScheme.onSurface) {
        Column(Modifier.fillMaxSize().background(AppTheme.colorScheme.background).statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    BackButton(onBack)
                    Spacer(Modifier.width(14.dp))
                }
                Text(title, style = AppTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            content(Modifier.weight(1f).fillMaxWidth(), padding)
        }
    }
}

@Composable
fun CouiPage(
    title: String, onBack: (() -> Unit)? = null, state: LazyListState = rememberLazyListState(),
    spacing: Dp = 12.dp, subtitle: String? = null, hideHeader: Boolean = false, content: LazyListScope.() -> Unit,
) {
    if (onBack == null) {
        // Root tabs: compact large title that scrolls with the page, as in the oppo branch.
        val bottom = 104.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        CompositionLocalProvider(LocalContentColor provides AppTheme.colorScheme.onSurface) {
            LazyColumn(Modifier.fillMaxSize().background(AppTheme.colorScheme.background).statusBarsPadding(),
                state = state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottom),
                verticalArrangement = Arrangement.spacedBy(spacing)) {
                item {
                    if (!hideHeader) Column(Modifier.padding(top = 8.dp, start = 4.dp, bottom = if (subtitle != null) 12.dp else 0.dp)) {
                        Text(title, style = AppTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        if (subtitle != null) Text(subtitle, style = AppTheme.typography.bodyMedium,
                            color = AppTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                content()
            }
        }
    } else CouiTitlePage(title, state, onBack) { modifier, padding ->
        LazyColumn(modifier, state = state, contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(spacing)) {
            if (subtitle != null) item {
                CouiText(modifier = Modifier.padding(start = 16.dp), text = subtitle,
                    kind = CouiTextKind.GroupTitle, color = AppTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

/** COUI's group title. */
@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier) {
    CouiText(modifier = modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), text = text,
        kind = CouiTextKind.GroupTitle, color = AppTheme.colorScheme.onSurfaceVariant)
}

/** COUI's Group card. The page already has the side margin, so only the card itself is drawn here. */
@Composable
fun Group(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides AppTheme.colorScheme.onSurface) {
        Column(modifier.fillMaxWidth()) {
            if (title != null) GroupTitle(title)
            Column(Modifier.fillMaxWidth().clip(AppCardShape)
                .background(AppTheme.colorScheme.surfaceContainer), content = content)
        }
    }
}

@Composable
fun ItemTitle(text: String, color: androidx.compose.ui.graphics.Color = AppTheme.colorScheme.onSurface) {
    CouiText(text = text, kind = CouiTextKind.ItemTitle, color = color)
}

@Composable
fun ItemSummary(text: String, maxLines: Int = Int.MAX_VALUE) {
    CouiText(text = text, kind = CouiTextKind.ItemSummary, color = AppTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}
