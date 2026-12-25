package com.wajahatnaeem.oneplusupdater.ui.kit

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
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

/** A page with COUI's collapsing large title. [content] gets the padding its scrolling body must apply. */
@Composable
fun CouiTitlePage(
    title: String, scrollState: ScrollableState, onBack: (() -> Unit)? = null, bottom: Dp = 104.dp,
    content: @Composable (Modifier, PaddingValues) -> Unit,
) {
    val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(scrollState)
    val density = LocalDensity.current
    val room = bottom + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    CouiScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,   // keeps AMOLED black
        topBar = {
            val navigation: @Composable () -> Unit = {
                if (onBack != null) {
                    if (Build.VERSION.SDK_INT >= 34) {
                        TopAppBarButton(onClick = onBack) { Icon(AppIcons.ArrowBack, "Back", Modifier.size(24.dp)) }
                    } else FilledTonalButton(onClick = onBack) { Icon(AppIcons.ArrowBack, "Back", Modifier.size(20.dp)) }
                }
            }
            LargeTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = navigation, scrollBehavior = behavior,
            )
        },
    ) { inner ->
        val top = remember(behavior, inner, density) { behavior.state.contentPadding(inner, density) }
        val padding = remember(top, room) {
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 16.dp
                override fun calculateRightPadding(layoutDirection: LayoutDirection) = 16.dp
                override fun calculateTopPadding() = top.calculateTopPadding()
                override fun calculateBottomPadding() = room
            }
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content(Modifier.fillMaxSize().nestedScroll(behavior.nestedScrollConnection), padding)
        }
    }
}

@Composable
fun CouiPage(
    title: String, onBack: (() -> Unit)? = null, state: LazyListState = rememberLazyListState(),
    spacing: Dp = 12.dp, subtitle: String? = null, content: LazyListScope.() -> Unit,
) {
    if (onBack == null) {
        // Root tabs: compact large title that scrolls with the page, as in the oppo branch.
        val bottom = 104.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
                state = state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottom),
                verticalArrangement = Arrangement.spacedBy(spacing)) {
                item {
                    Column(Modifier.padding(top = 8.dp, start = 4.dp, bottom = if (subtitle != null) 12.dp else 0.dp)) {
                        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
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
                    kind = CouiTextKind.GroupTitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
            Column(Modifier.fillMaxWidth().clip(AppCardShape)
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
