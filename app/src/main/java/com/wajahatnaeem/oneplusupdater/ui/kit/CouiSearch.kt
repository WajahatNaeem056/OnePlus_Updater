package com.wajahatnaeem.oneplusupdater.ui.kit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.search.CouiSearchBarDefaults
import com.itos.coui.search.SearchBar
import com.itos.coui.search.rememberCouiSearchBarState
import com.wajahatnaeem.oneplusupdater.R
import com.wajahatnaeem.oneplusupdater.flasher.Str

/** COUI-Kit's own search bar, pinned to the top of a list, with its Cancel capsule. */
@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.couiSearchHeader(
    searching: Boolean, onSearchingChange: (Boolean) -> Unit,
    query: String, onQueryChange: (String) -> Unit, hint: () -> String,
) {
    stickyHeader {
        val background = AppTheme.colorScheme.background
        val backdrop = rememberCouiBackdrop()
        val state = rememberCouiSearchBarState(searching)
        fun change(open: Boolean) {
            onSearchingChange(open)
            if (!open) onQueryChange("")
        }
        BackHandler(enabled = searching) { change(false) }
        // Dragging the bar plays COUI's stretch effect; it must not also scroll the list.
        Box(Modifier.fillMaxWidth().pointerInput(Unit) { detectDragGestures { change, _ -> change.consume() } }) {
            // The bar samples what is behind it, so the source is a sibling and not its parent.
            Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(background))
            SearchBar(
                // The bar adds its own side margin; cancel the page's so it lines up with the cards.
                modifier = Modifier.layout { measurable, constraints ->
                    val margin = CouiSearchBarDefaults.horizontalMargin.roundToPx()
                    val width = constraints.maxWidth + margin * 2
                    val bar = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                    layout(constraints.maxWidth, bar.height) { bar.place(-margin, 0) }
                }.height(CouiSearchBarDefaults.height),
                state = state, query = query, onQueryChange = onQueryChange,
                onExpandedChange = ::change, placeholder = hint(),
                cancelText = Str.get(R.string.dl_cancel), clearDescription = Str.get(R.string.dl_cancel),
                dark = background.luminance() <= 0.5f, backdrop = backdrop,
            )
        }
    }
}
