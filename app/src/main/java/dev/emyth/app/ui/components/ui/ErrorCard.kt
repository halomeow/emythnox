/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import dev.emyth.app.ui.components.rite.riteEdgeLine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Copy01
import me.rerere.hugeicons.stroke.Delete01
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.service.ChatError
import dev.emyth.app.service.ChatErrorSolution
import dev.emyth.app.ui.context.LocalNavController
import kotlin.uuid.Uuid
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

private val SlabShape = RoundedCornerShape(2.dp)

/**
 * 出错提示：一枚暗红底、银字的直角纸条。
 *
 * 出错是少数该用红的场合，但红只留在描边和左缘一线，主体仍是银字石板。
 */
@Composable
fun ErrorCardsDisplay(
    errors: List<ChatError>,
    onDismissError: (Uuid) -> Unit,
    onClearAllErrors: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = errors.isNotEmpty(),
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End,
        ) {
            if (errors.size > 1) {
                    Row(
                    modifier = Modifier
                        .clip(SlabShape)
                        .riteEdgeLine(Rite.Error.copy(alpha = 0.4f))
                        .background(Rite.Error.copy(alpha = 0.10f))
                        .clickable(onClick = onClearAllErrors)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = HugeIcons.Delete01,
                            contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = Rite.Error.copy(alpha = 0.9f),
                        )
                        Text(
                            text = stringResource(R.string.chat_page_clear_all_errors),
                        color = Rite.Error.copy(alpha = 0.9f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.2.sp,
                        )
                    }
                }

            errors.forEach { error ->
                ErrorCard(
                    error = error,
                    onDismiss = { onDismissError(error.id) },
                )
            }
        }
    }
}

@Composable
fun ErrorCard(
    error: ChatError,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    val checkTitleModelSettings = stringResource(R.string.chat_page_check_title_model_settings)
    val linkColor = Rite.SilverBlue

    // 5 秒后自动消失
    LaunchedEffect(error.id) {
        delay(5000)
        onDismiss()
    }

        Row(
        modifier = modifier
                .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Float)
            .riteEdgeLine(Rite.Error.copy(alpha = 0.42f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        // 左缘一线暗红
        Box(
            modifier = Modifier
                .size(width = 1.dp, height = 44.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.Error.copy(alpha = 0.85f),
                            Color.Transparent,
                        )
                    )
                )
        )
            Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (error.title != null) {
                    Text(
                        text = error.title,
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = error.error.message ?: "Unknown error",
                color = Rite.SilverDim.copy(alpha = 0.72f),
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                lineHeight = 16.sp,
                    overflow = TextOverflow.Ellipsis,
                )
                if (error.solution == ChatErrorSolution.CheckTitleModelSettings) {
                    Text(
                        text = buildAnnotatedString {
                            withLink(
                                LinkAnnotation.Clickable(
                                    tag = "check_title_model_settings",
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            color = linkColor,
                                            textDecoration = TextDecoration.Underline,
                                        )
                                    ),
                                    linkInteractionListener = {
                                        navController.navigate(Screen.SettingModels)
                                    },
                                )
                            ) {
                                append(checkTitleModelSettings)
                            }
                        },
                    color = Rite.SilverDim,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clickable {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(
                                clipData = ClipData.newPlainText(
                                    "Error",
                                    error.error.message ?: "Unknown error"
                                )
                            )
                        )
                    }
                },
            contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = HugeIcons.Copy01,
                    contentDescription = "Copy error message",
                tint = Rite.SilverDim.copy(alpha = 0.6f),
                modifier = Modifier.size(13.dp),
                )
            }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = HugeIcons.Cancel01,
                    contentDescription = stringResource(R.string.chat_page_dismiss_error),
                tint = Rite.SilverDim.copy(alpha = 0.6f),
                modifier = Modifier.size(13.dp),
                )
            }
        }
    }
