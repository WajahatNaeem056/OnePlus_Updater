package com.wajahatnaeem.oneplusupdater.flasher.ui

import androidx.compose.runtime.Composable
import com.itos.coui.icons.CouiIcons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.wajahatnaeem.oneplusupdater.ui.AppIcons

/** Icons used by Flasher Builder; drawn from path data to avoid adding the material-icons-extended dependency. */
object FlasherIcons {
    private fun icon(name: String, path: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
            autoMirror = name.startsWith("ArrowBack") || name == "ChevronRight")
            .addPath(pathData = PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.Black))
            .build()

    val ArrowBack: ImageVector @Composable get() = CouiIcons.Filled.Back
    val Close: ImageVector @Composable get() = CouiIcons.Filled.Close
    val Add: ImageVector @Composable get() = CouiIcons.Filled.Add
    val Build: ImageVector @Composable get() = CouiIcons.Outlined.SliderCustom
    val Check by lazy { icon("Check", "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z") }
    val ChevronRight: ImageVector @Composable get() = CouiIcons.Filled.Next
    val Description by lazy { icon("Description", "M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z") }
    val PhoneAndroid: ImageVector @Composable get() = CouiIcons.Filled.Phone
    val Public by lazy { icon("Public", "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 17.93c-3.95-.49-7-3.85-7-7.93 0-.62.08-1.21.21-1.79L9 15v1c0 1.1.9 2 2 2v1.93zm6.9-2.54c-.26-.81-1-1.39-1.9-1.39h-1v-3c0-.55-.45-1-1-1H8v-2h2c.55 0 1-.45 1-1V7h2c1.1 0 2-.9 2-2v-.41c2.93 1.19 5 4.06 5 7.41 0 2.08-.8 3.97-2.1 5.39z") }
    val Link: ImageVector @Composable get() = CouiIcons.Outlined.CloudLink
    val Paste by lazy { icon("Paste", "M19 2h-4.18C14.4.84 13.3 0 12 0c-1.3 0-2.4.84-2.82 2H5c-1.1 0-2 .9-2 2v16c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm-7 0c.55 0 1 .45 1 1s-.45 1-1 1-1-.45-1-1 .45-1 1-1zm7 18H5V4h2v3h10V4h2v16z") }
    val Image: ImageVector @Composable get() = CouiIcons.Filled.Photo
    val ImageEdit: ImageVector @Composable get() = CouiIcons.Filled.Pen
    val Storage: ImageVector @Composable get() = CouiIcons.Filled.CloudData
    val DeleteSweep: ImageVector @Composable get() = CouiIcons.Filled.Delete
    val Download by lazy { icon("Download", "M5 20h14v-2H5v2zM19 9h-4V3H9v6H5l7 7 7-7z") }
    val Play by lazy { icon("Play", "M8 5v14l11-7z") }
    val FolderOpen by lazy { icon("FolderOpen", "M20 6h-8l-2-2H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm0 12H4V8h16v10z") }
    val ExpandLess get() = AppIcons.ExpandLess
    val ExpandMore get() = AppIcons.ExpandMore
    val Search: ImageVector @Composable get() = CouiIcons.Outlined.Search
}
