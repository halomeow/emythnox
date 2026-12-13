/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.setting

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.ui.components.rite.riteEdgeLine
import kotlinx.serialization.json.Json
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.ui.ColorPickerDialog
import dev.emyth.app.ui.components.ui.toComposeColor
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.CustomTheme
import dev.emyth.app.ui.theme.PresetThemes
import dev.emyth.app.utils.plus
import org.koin.androidx.compose.koinViewModel
import kotlin.uuid.Uuid
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.font.FontFamily
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.theme.RitePanelShape

private val themeJson = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
}

@Composable
fun SettingThemePage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val context = LocalContext.current

    var editingTheme by remember { mutableStateOf<CustomTheme?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showPrimaryPicker by remember { mutableStateOf(false) }
    var showSecondaryPicker by remember { mutableStateOf(false) }
    var showTertiaryPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.5.sp,
                    fontSize = 14.sp,
                    text = "自定义主题管理"
                ) },
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors
            )
        },
        modifier = Modifier,
        containerColor = CustomColors.topBarColors.containerColor
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        shape = RoundedCornerShape(1.dp),
                        onClick = { editingTheme = CustomTheme(name = "新主题") },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                    ) { Text("新建", style = MaterialTheme.typography.labelMedium) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        shape = RoundedCornerShape(1.dp),
                        onClick = { showImportDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                    ) { Text("导入", style = MaterialTheme.typography.labelMedium) }
                }
            }

            item {
                Text(
                    text = "预设主题",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PresetThemes.forEach { preset ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { vm.updateSettings(settings.copy(themeId = preset.id)) }) {
                            Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(1.dp)).background(preset.standardLight.primary).then(if (settings.themeId == preset.id) Modifier.riteEdgeLine(MaterialTheme.colorScheme.primary) else Modifier.riteEdgeLine(MaterialTheme.colorScheme.outlineVariant)))
                            Spacer(Modifier.height(4.dp))
                            Text(text = preset.id, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }

            if (settings.customThemes.isNotEmpty()) {
                item {
                    Text(
                        text = "自定义主题",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                    )
                }
                item {
                    Surface(shape = RoundedCornerShape(1.dp), color = Rite.Slate.copy(alpha = 0.62f)) {
                        Column {
                            settings.customThemes.forEachIndexed { index, custom ->
                                if (index > 0) { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
                                val lightScheme = remember(custom.id, custom.primaryColorArgb, custom.secondaryColorArgb, custom.tertiaryColorArgb) { custom.generateColorScheme(dark = false) }
                                Row(modifier = Modifier.fillMaxWidth().clickable { vm.updateSettings(settings.copy(themeId = custom.id)) }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box {
                                        Box(Modifier.offset(x = 0.dp).size(16.dp).clip(RoundedCornerShape(1.dp)).background(lightScheme.primary).riteEdgeLine(Rite.SilverLine.copy(alpha = 0.4f)))
                                        Box(Modifier.offset(x = 10.dp).size(16.dp).clip(RoundedCornerShape(1.dp)).background(lightScheme.secondary).riteEdgeLine(Rite.SilverLine.copy(alpha = 0.4f)))
                                        Box(Modifier.offset(x = 20.dp).size(16.dp).clip(RoundedCornerShape(1.dp)).background(lightScheme.tertiary).riteEdgeLine(Rite.SilverLine.copy(alpha = 0.4f)))
                                    }
                                    Spacer(Modifier.width(44.dp))
                                    Text(custom.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    if (settings.themeId == custom.id) {
                                        Surface(shape = RoundedCornerShape(1.dp), color = Rite.SilverBlueDeep) {
                                            Text("当前", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, letterSpacing = 1.5.sp, color = Rite.Silver, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    TextButton(shape = RoundedCornerShape(1.dp), onClick = { editingTheme = custom }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("编辑", style = MaterialTheme.typography.labelMedium) }
                                    TextButton(shape = RoundedCornerShape(1.dp), onClick = {
                                        val json = themeJson.encodeToString(custom)
                                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("theme", json))
                                        Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
                                    }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("导出", style = MaterialTheme.typography.labelMedium) }
                                    TextButton(shape = RoundedCornerShape(1.dp), onClick = { vm.deleteCustomTheme(custom.id) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("删除", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTheme?.let { theme ->
        AlertDialog(
            onDismissRequest = { editingTheme = null },
            title = {
                Text(
                    text = if (settings.customThemes.any { it.id == theme.id }) "编辑主题" else "新建主题",
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = theme.name,
                        onValueChange = { editingTheme = theme.copy(name = it) },
                        label = { Text("主题名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = RiteCtl.outlined(),
                    )
                    Row(modifier=Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,) {
                        Text("主色", Modifier.weight(1f))
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(1.dp)).background(theme.primaryColorArgb.toComposeColor()).clickable { showPrimaryPicker = true })
                    }
                    Row(modifier=Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,) {
                        Text("二级色", Modifier.weight(1f))
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(1.dp)).background(theme.secondaryColorArgb?.toComposeColor() ?: Color.Gray.copy(alpha = 0.3f)).riteEdgeLine(MaterialTheme.colorScheme.outline).clickable { showSecondaryPicker = true })
                        if (theme.secondaryColorArgb != null) {
                            TextButton(shape = RoundedCornerShape(1.dp), onClick = { editingTheme = theme.copy(secondaryColorArgb = null) }) { Text("重置") }
                        }
                    }
                    Row(modifier=Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,) {
                        Text("三级色", Modifier.weight(1f))
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(1.dp)).background(theme.tertiaryColorArgb?.toComposeColor() ?: Color.Gray.copy(alpha = 0.3f)).riteEdgeLine(MaterialTheme.colorScheme.outline).clickable { showTertiaryPicker = true })
                        if (theme.tertiaryColorArgb != null) {
                            TextButton(shape = RoundedCornerShape(1.dp), onClick = { editingTheme = theme.copy(tertiaryColorArgb = null) }) { Text("重置") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(shape = RoundedCornerShape(1.dp), onClick = {
                    val t = editingTheme!!
                    if (settings.customThemes.any { it.id == t.id }) vm.updateCustomTheme(t) else vm.addCustomTheme(t)
                    editingTheme = null
                }) { Text("保存") }
            },
            dismissButton = { TextButton(shape = RoundedCornerShape(1.dp), onClick = { editingTheme = null }) { Text("取消") } },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    if (showPrimaryPicker) {
        editingTheme?.let { theme ->
            ColorPickerDialog(
                initialColor = theme.primaryColorArgb,
                defaultColor = MaterialTheme.colorScheme.primary,
                onConfirm = { color -> editingTheme = theme.copy(primaryColorArgb = color ?: 0xFF6750A4L) },
                onDismiss = { showPrimaryPicker = false }
            )
        }
    }
    if (showSecondaryPicker) {
        editingTheme?.let { theme ->
            ColorPickerDialog(
                initialColor = theme.secondaryColorArgb,
                defaultColor = MaterialTheme.colorScheme.secondary,
                onConfirm = { color -> editingTheme = theme.copy(secondaryColorArgb = color) },
                onDismiss = { showSecondaryPicker = false }
            )
        }
    }
    if (showTertiaryPicker) {
        editingTheme?.let { theme ->
            ColorPickerDialog(
                initialColor = theme.tertiaryColorArgb,
                defaultColor = MaterialTheme.colorScheme.tertiary,
                onConfirm = { color -> editingTheme = theme.copy(tertiaryColorArgb = color) },
                onDismiss = { showTertiaryPicker = false }
            )
        }
    }

    if (showImportDialog) {
        var jsonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.5.sp,
                    fontSize = 14.sp,
                    text = "导入主题"
                ) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("粘贴主题JSON（从导出的剪贴板内容粘贴）：")
                    OutlinedTextField(value = jsonText, onValueChange = { jsonText = it }, modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 6,
    colors = RiteCtl.outlined(), )
                }
            },
            confirmButton = {
                TextButton(shape = RoundedCornerShape(1.dp), onClick = {
                    try {
                        val imported = themeJson.decodeFromString<CustomTheme>(jsonText).copy(id = Uuid.random().toString())
                        vm.addCustomTheme(imported)
                        Toast.makeText(context, "主题导入成功", Toast.LENGTH_SHORT).show()
                        showImportDialog = false
                    } catch (e: Exception) {
                        Toast.makeText(context, "导入失败: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("导入") }
            },
            dismissButton = { TextButton(shape = RoundedCornerShape(1.dp), onClick = { showImportDialog = false }) { Text("取消") } },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }
}