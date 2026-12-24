/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokar.sonner.ToastType
import dev.emyth.app.ui.components.rite.riteEdgeLine
import dev.emyth.app.ui.components.rite.RiteGlyph
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Download01
import dev.emyth.app.BuildConfig
import dev.emyth.app.R
import dev.emyth.app.ui.components.richtext.MarkdownBlock
import dev.emyth.app.ui.context.LocalToaster
import dev.emyth.app.ui.hooks.useThrottle
import dev.emyth.app.ui.pages.chat.ChatVM
import dev.emyth.app.utils.UpdateDownload
import dev.emyth.app.utils.Version
import dev.emyth.app.utils.onError
import dev.emyth.app.utils.onSuccess
import dev.emyth.app.utils.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteScrim

private val SlabShape = RoundedCornerShape(1.dp)

/**
 * 新版本提示：一枚银线纸条。
 * 有新版时左缘一线银蓝缓慢呼吸，点开是一页更新账。
 */
@OptIn(ExperimentalTime::class, ExperimentalMaterial3Api::class)
@Composable
fun UpdateCard(vm: ChatVM) {
    val state by vm.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toaster = LocalToaster.current

    state.onError {
        NoticeSlab(accent = Rite.Error) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = stringResource(R.string.update_card_check_failed),
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = it.message ?: stringResource(R.string.update_card_unknown_error),
                    color = Rite.SilverDim.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }

    state.onSuccess { info ->
        var showDetail by remember { mutableStateOf(false) }
        var dismissed by remember { mutableStateOf(false) }
        // versionName 带 "Emyth 1.1.5" 这种前缀，直接喂 semver 会解析失败，
        // 取最后一个空格之后的部分（上游 a73332b 同款修复）。
        val current = remember { Version(BuildConfig.VERSION_NAME.substringAfterLast(' ')) }
        val latest = remember(info) { Version(info.version) }
        if (latest > current && !dismissed) {
            NoticeSlab(
                accent = Rite.SilverBlue,
                onClick = { showDetail = true },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.update_card_new_version_found, info.version),
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.2.sp,
                        )
                        MarkdownBlock(
                            content = info.changelog,
                            style = androidx.compose.ui.text.TextStyle(
                                color = Rite.SilverDim.copy(alpha = 0.62f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 10.sp,
                                lineHeight = 16.sp,
                            ),
                            modifier = Modifier.heightIn(max = 140.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { dismissed = true },
                        contentAlignment = Alignment.Center,
                    ) {
                            RiteGlyph(
                                imageVector = HugeIcons.Cancel01,
                                contentDescription = stringResource(R.string.update_card_close),
                            tint = Rite.SilverDim.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp),
                            )
                        }
                }
            }
        }
        if (showDetail) {
            val downloadHandler = useThrottle<UpdateDownload>(500) { item ->
                vm.updateChecker.downloadUpdate(context, item)
                showDetail = false
                toaster.show(context.getString(R.string.update_card_downloading), type = ToastType.Info)
            }
            ModalBottomSheet(
                onDismissRequest = { showDetail = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Rite.Float,
                contentColor = Rite.Silver,
                shape = SlabShape,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(1.dp)
                                .background(Rite.SilverLine.copy(alpha = 0.45f))
                        )
                    }
                },
                scrimColor = RiteScrim,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 34.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Rite.SilverLine.copy(alpha = 0.5f))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                    Text(
                        text = info.version,
                                color = Rite.Silver,
                                fontFamily = FontFamily.Serif,
                                fontSize = 18.sp,
                                letterSpacing = 2.sp,
                    )
                            Spacer(Modifier.height(3.dp))
                    Text(
                        text = Instant.parse(info.publishedAt).toJavaInstant().toLocalDateTime(),
                                color = Rite.SilverDim.copy(alpha = 0.45f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp,
                    )
                        }
                    }

                    MarkdownBlock(
                        content = info.changelog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .verticalScroll(rememberScrollState()),
                        style = androidx.compose.ui.text.TextStyle(
                            color = Rite.SilverDim,
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.5.sp,
                            lineHeight = 19.sp,
                    )
                    )

                    info.downloads.fastForEach { downloadItem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SlabShape)
                                .background(Rite.Slate.copy(alpha = 0.7f))
                                .clickable { downloadHandler(downloadItem) }
                                .padding(start = 0.dp, end = 13.dp, top = 11.dp, bottom = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Rite.SilverLine.copy(alpha = 0.45f),
                                                Color.Transparent,
                                            )
                                        )
                                    )
                            )
                            Spacer(Modifier.width(12.dp))
                            RiteGlyph(
                                imageVector = HugeIcons.Download01,
                                contentDescription = null,
                                tint = Rite.SilverBlue.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = downloadItem.name,
                                    color = Rite.Silver,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.6.sp,
                                    )
                                Spacer(Modifier.height(2.dp))
                                    Text(
                                    text = downloadItem.size,
                                    color = Rite.SilverDim.copy(alpha = 0.42f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 1.sp,
                                    )
                                }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }

/** 纸条：左缘一线呼吸的色带 + 银线框 */
@Composable
private fun NoticeSlab(
    accent: Color,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "updateCard")
    val breath by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "updateCardBreath",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Float.copy(alpha = 0.92f))
            .riteEdgeLine(accent.copy(alpha = 0.32f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(56.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            accent.copy(alpha = 0.25f + breath * 0.65f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        ) {
            content()
    }
}
}