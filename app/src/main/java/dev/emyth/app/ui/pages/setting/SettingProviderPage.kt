/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.setting

import android.net.Uri
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Camera01
import me.rerere.hugeicons.stroke.DragDropHorizontal
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.FileImport
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.Cancel01
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.svg.css
import dev.emyth.app.utils.computeAIIconByName
import dev.emyth.app.utils.toCssHex
import dev.emyth.app.ui.components.rite.clickableNoRipple
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokar.sonner.ToastType
import io.github.g00fy2.quickie.QRResult
import io.github.g00fy2.quickie.ScanQRCode
import me.rerere.ai.provider.ProviderSetting
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.ui.AutoAIIcon
import dev.emyth.app.ui.components.ui.Tag
import dev.emyth.app.ui.components.ui.TagType
import dev.emyth.app.ui.components.ui.decodeProviderSetting
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalToaster
import dev.emyth.app.ui.hooks.useEditState
import dev.emyth.app.ui.pages.setting.components.ProviderConfigure
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.utils.ImageUtils
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyStaggeredGridState
import java.util.Locale
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import dev.emyth.app.ui.components.rite.RiteCard
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.components.rite.RiteSearchField
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.theme.RitePanelShape
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.rite.GhostKeyContent
import dev.emyth.app.ui.components.rite.SolidKeyContent

@Composable
fun SettingProviderPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var searchQuery by remember { mutableStateOf("") }
    val lazyListState = rememberLazyStaggeredGridState()
    val reorderableState = rememberReorderableLazyStaggeredGridState(lazyListState) { from, to ->
        val newProviders = settings.providers.toMutableList().apply {
            add(to.index, removeAt(from.index))
        }
        vm.updateSettings(settings.copy(providers = newProviders))
    }

    val filteredProviders = remember(settings.providers, searchQuery) {
        if (searchQuery.isBlank()) {
            settings.providers
        } else {
            settings.providers.filter { provider ->
                provider.name.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 3.sp,
                        fontSize = 18.sp,
                        text = stringResource(R.string.setting_provider_page_title),
                    )
                },
                navigationIcon = {
                    BackButton()
                },
                actions = {
                    if(Locale.getDefault().language == "zh") {
                        IconButton(
                            shape = RoundedCornerShape(1.dp),
                            onClick = {
                                val aihubmixIndex = filteredProviders.indexOfFirst {
                                    it.id.toString() == "1b1395ed-b702-4aeb-8bc1-b681c4456953"
                                }
                                if (aihubmixIndex != -1) {
                                    scope.launch {
                                        lazyListState.animateScrollToItem(aihubmixIndex)
                                    }
                                }
                            }
                        ) {
                            AutoAIIcon("AiHubMix")
                        }
                    }
                    ImportProviderButton {
                        vm.updateSettings(
                            settings.copy(
                                providers = listOf(it.copyProvider(Uuid.random())) + settings.providers
                            )
                        )
                    }
                    AddButton {
                        vm.updateSettings(
                            settings.copy(
                                providers = listOf(it) + settings.providers
                            )
                        )
                    }
                },
                colors = CustomColors.topBarColors
            )
        },
        modifier = Modifier,
        containerColor = CustomColors.topBarColors.containerColor,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search bar：不再是一个四边闭合的输入框，只一道底线
            RiteSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(R.string.setting_provider_page_search_providers),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                leading = {
                    RiteGlyph(
                        imageVector = HugeIcons.Search01,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = Rite.SilverDim.copy(alpha = 0.7f),
                    )
                },
                trailing = {
                    if (searchQuery.isNotEmpty()) {
                        RiteGlyph(
                            imageVector = HugeIcons.Cancel01,
                            contentDescription = "Clear",
                            modifier = Modifier
                                .size(15.dp)
                                .clickableNoRipple { searchQuery = "" },
                            tint = Rite.SilverDim.copy(alpha = 0.6f),
                        )
                    }
                },
            )


            // 一列长清单：两列并排时每张卡都挤成一小块，
            // 厂商名和说明挤在一起，看不出这是个名字。
            // 一列排下来才像一份名录。
            LazyVerticalStaggeredGrid(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .imePadding(),
                contentPadding = PaddingValues(start = 18.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
                verticalItemSpacing = 2.dp,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                state = lazyListState,
                columns = StaggeredGridCells.Fixed(1)
            ) {
                items(filteredProviders, key = { it.id }) { provider ->
                    ReorderableItem(
                        state = reorderableState,
                        key = provider.id
                    ) { isDragging ->
                        ProviderItem(
                            modifier = Modifier
                                .scale(if (isDragging) 0.95f else 1f)
                                .fillMaxWidth(),
                            provider = provider,
                            dragHandle = {
                                val haptic = LocalHapticFeedback.current
                                IconButton(
                                    shape = RoundedCornerShape(1.dp),
                                    onClick = {},
                                    modifier = Modifier
                                        .longPressDraggableHandle(
                                            onDragStarted = {
                                                haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                            },
                                            onDragStopped = {
                                                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                            }
                                        )
                                ) {
                                    RiteGlyph(
                                        imageVector = HugeIcons.DragDropHorizontal,
                                        contentDescription = null
                                    )
                                }
                            },
                            onClick = {
                                navController.navigate(Screen.SettingProviderDetail(providerId = provider.id.toString()))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportProviderButton(
    onAdd: (ProviderSetting) -> Unit
) {
    val toaster = LocalToaster.current
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }

    val scanQrCodeLauncher = rememberLauncherForActivityResult(ScanQRCode()) { result ->
        handleQRResult(result, onAdd, toaster, context)
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            handleImageQRCode(it, onAdd, toaster, context)
        }
    }

    IconButton(
        shape = RoundedCornerShape(1.dp),
        onClick = {
            showImportDialog = true
        }
    ) {
        RiteGlyph(HugeIcons.FileImport, null)
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = stringResource(R.string.setting_provider_page_import_dialog_title),
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.setting_provider_page_import_dialog_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 主要操作：扫描二维码
                        SolidKeyContent(onClick = {
                            showImportDialog = false
                            scanQrCodeLauncher.launch(null)
                        }, modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp), shape = MaterialTheme.shapes.large) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RiteGlyph(
                                    imageVector = HugeIcons.Camera01,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.setting_provider_page_scan_qr_code),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        // 次要操作：从相册选择
                        GhostKeyContent(onClick = {
                            showImportDialog = false
                            pickImageLauncher.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        }, modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp), shape = MaterialTheme.shapes.large) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RiteGlyph(
                                    imageVector = HugeIcons.Image02,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.setting_provider_page_select_from_gallery),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                GhostKeyContent(onClick = { showImportDialog = false }, shape = MaterialTheme.shapes.large) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            containerColor = Rite.Panel,
        )
    }
}

private fun handleQRResult(
    result: QRResult,
    onAdd: (ProviderSetting) -> Unit,
    toaster: com.dokar.sonner.ToasterState,
    context: android.content.Context
) {
    runCatching {
        when (result) {
            is QRResult.QRError -> {
                toaster.show(
                    context.getString(
                        R.string.setting_provider_page_scan_error,
                        result
                    ), type = ToastType.Error
                )
            }

            QRResult.QRMissingPermission -> {
                toaster.show(
                    context.getString(R.string.setting_provider_page_no_permission),
                    type = ToastType.Error
                )
            }

            is QRResult.QRSuccess -> {
                val setting = decodeProviderSetting(result.content.rawValue ?: "")
                onAdd(setting)
                toaster.show(
                    context.getString(R.string.setting_provider_page_import_success),
                    type = ToastType.Success
                )
            }

            QRResult.QRUserCanceled -> {}
        }
    }.onFailure { error ->
        toaster.show(
            context.getString(R.string.setting_provider_page_qr_decode_failed, error.message ?: ""),
            type = ToastType.Error
        )
    }
}

private fun handleImageQRCode(
    uri: Uri,
    onAdd: (ProviderSetting) -> Unit,
    toaster: com.dokar.sonner.ToasterState,
    context: android.content.Context
) {
    runCatching {
        // 使用ImageUtils解析二维码
        val qrContent = ImageUtils.decodeQRCodeFromUri(context, uri)

        if (qrContent.isNullOrEmpty()) {
            toaster.show(
                context.getString(R.string.setting_provider_page_no_qr_found),
                type = ToastType.Error
            )
            return
        }

        val setting = decodeProviderSetting(qrContent)
        onAdd(setting)
        toaster.show(
            context.getString(R.string.setting_provider_page_import_success),
            type = ToastType.Success
        )
    }.onFailure { error ->
        toaster.show(
            context.getString(R.string.setting_provider_page_image_qr_decode_failed, error.message ?: ""),
            type = ToastType.Error
        )
    }
}


@Composable
private fun AddButton(onAdd: (ProviderSetting) -> Unit) {
    val dialogState = useEditState<ProviderSetting> {
        onAdd(it)
    }

    IconButton(
        shape = RoundedCornerShape(1.dp),
        onClick = {
            dialogState.open(ProviderSetting.OpenAI())
        }
    ) {
        RiteGlyph(HugeIcons.Add01, "Add")
    }

    if (dialogState.isEditing) {
        AlertDialog(
            onDismissRequest = {
                dialogState.dismiss()
            },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = stringResource(R.string.setting_provider_page_add_provider),
                )
            },
            text = {
                dialogState.currentState?.let {
                    ProviderConfigure(it) { newState ->
                        dialogState.currentState = newState
                    }
                }
            },
            confirmButton = {
                GhostKey(text = stringResource(R.string.setting_provider_page_add), onClick = {
                    dialogState.confirm()
                })
            },
            dismissButton = {
                GhostKey(text = stringResource(R.string.cancel), onClick = {
                    dialogState.dismiss()
                })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }
}

@Composable
private fun ProviderItem(
    provider: ProviderSetting,
    modifier: Modifier = Modifier,
    dragHandle: @Composable () -> Unit,
    onClick: () -> Unit
) {
    // 不用 RiteCard：它左缘那道竖银线在一屏十几张并排的卡里，
    // 变成了一排竖线，像一列表单输入框。
    //
    // 这里改成「一行陈列」：上排一枚厂牌记号 + 名字 + 拖柄，
    // 下排一行小字注记（启用状态 / 模型数 / 优惠）。
    // 没有底板、没有边框、没有圆盘。
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(1.dp))
            .clickableNoRipple { onClick() }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 厂牌记号：厂商有自己的 svg 标识就贴自己的，
            // 没有就用一个字（不再垫一个深色圆盘——圆只留给唱片和头像）。
            ProviderMark(name = provider.name, enabled = provider.enabled)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = provider.name,
                    color = if (provider.enabled) Rite.Silver else Rite.SilverDim.copy(alpha = 0.62f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // 启用状态只用一枚小点表示，不写字块
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier
                            .size(4.dp)
                            .background(
                                if (provider.enabled) Rite.SilverBlue.copy(alpha = 0.85f)
                                else Rite.SilverDim.copy(alpha = 0.28f)
                            )
                    )
                    Text(
                        text = stringResource(
                            if (provider.enabled) R.string.setting_provider_page_enabled
                            else R.string.setting_provider_page_disabled
                        ),
                        color = Rite.SilverDim.copy(alpha = 0.48f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "·",
                        color = Rite.SilverDim.copy(alpha = 0.24f),
                        fontSize = 9.5.sp,
                    )
                    Text(
                        text = stringResource(
                            R.string.setting_provider_page_model_count,
                            provider.models.size
                        ),
                        color = Rite.SilverDim.copy(alpha = 0.48f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                    )
                    if (provider.name == "AiHubMix") {
                        Text(
                            text = "· 10% 优惠",
                            color = Rite.SilverBlue.copy(alpha = 0.62f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }
            }
            dragHandle()
        }
    }
}

/**
 * 厂牌记号。
 *
 * 有厂商自己的 svg 标识就贴标识；没有就把名字的第一个字做成一枚银字，
 * 用衬线体、不垫底色。整页一眼扫过去是一列字，不是一列圆盘。
 */
@Composable
private fun ProviderMark(name: String, enabled: Boolean) {
    val path = remember(name) { computeAIIconByName(name) }
    if (path != null) {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data("file:///android_asset/icons/$path")
                    .css("""svg { fill: ${Rite.Silver.toCssHex()}; }""")
                    .build(),
                contentDescription = name,
                modifier = Modifier.size(26.dp),
            )
            // 标识本身不垫底板：厂商名一行浮在纸上就够了
        }
    } else {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.take(1).uppercase(),
                color = if (enabled) Rite.Silver.copy(alpha = 0.82f) else Rite.SilverDim.copy(alpha = 0.34f),
                fontFamily = FontFamily.Serif,
                fontSize = 20.sp,
                letterSpacing = 0.sp,
            )
        }
    }
}
