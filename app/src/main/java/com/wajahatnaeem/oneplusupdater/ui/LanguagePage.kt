package com.wajahatnaeem.oneplusupdater.ui

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wajahatnaeem.oneplusupdater.R

/** Language tag to its own name; "" follows the phone. Keep in step with res/xml/locales_config.xml. */
private val Languages = listOf("" to "", "en" to "English", "tr" to "Türkçe", "ru" to "Русский", "zh-CN" to "简体中文", "ar" to "العربية")

/** The entry that matches the app's current language setting. */
@Composable
private fun currentLanguage(): Pair<String, String> {
    val tag = LocalContext.current.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
    val lang = tag.substringBefore('-').substringBefore(',')
    return Languages.firstOrNull { it.first.isNotEmpty() && it.first.substringBefore('-') == lang } ?: Languages.first()
}

@Composable
fun currentLanguageName(): String = currentLanguage().second.ifEmpty { stringResource(R.string.system_default) }

@Composable
fun LanguagePage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val selected = currentLanguage().first
    // pointerInput stops touches from reaching the Settings page underneath.
    Column(Modifier.fillMaxSize().background(cs.surface).pointerInput(Unit) {}
        .statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ToolBackButton(onBack)
        Text(stringResource(R.string.language), style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth()) {
                Languages.forEachIndexed { i, (tag, name) ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = cs.outline)
                    Row(Modifier.fillMaxWidth().clickable {
                        ctx.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
                        onBack()
                    }.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name.ifEmpty { stringResource(R.string.system_default) }, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        if (tag == selected) Icon(AppIcons.Check, null, Modifier.size(22.dp), tint = cs.primary)
                    }
                }
            }
        }
    }
}
