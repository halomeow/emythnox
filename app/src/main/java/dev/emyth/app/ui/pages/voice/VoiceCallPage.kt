/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.voice

import dev.emyth.app.ui.components.rite.RiteGlyph
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Mic01
import me.rerere.hugeicons.stroke.MicOff01
import me.rerere.hugeicons.stroke.ArrowUp01
import dev.emyth.app.RouteActivity
import dev.emyth.app.service.VoiceCallService
import dev.emyth.app.ui.components.ui.permission.PermissionRecordAudio
import dev.emyth.app.ui.components.ui.permission.rememberPermissionState
import coil3.compose.AsyncImage
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import dev.emyth.app.data.model.Avatar
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.ui.theme.LocalThemeTokens
import dev.emyth.app.ui.components.decoration.DecorationBow
import dev.emyth.app.ui.components.decoration.DecorationScallop
import dev.emyth.app.ui.components.decoration.rememberActiveDecoration
import org.koin.java.KoinJavaComponent.getKoin
import dev.emyth.app.ui.components.ui.toComposeColor
import kotlin.uuid.Uuid
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import dev.emyth.app.R
import me.rerere.hugeicons.stroke.VolumeHigh
import me.rerere.hugeicons.stroke.VolumeOff
import me.rerere.hugeicons.stroke.Favourite
import me.rerere.hugeicons.stroke.Download01
import dev.emyth.app.data.datastore.VoiceFavoriteItem
import dev.emyth.app.utils.VoiceExport
import android.widget.Toast
import kotlinx.coroutines.launch

private const val TAG = "VoiceCallPage"

// 通灵仪式的冷色板：和首页、聊天页同一套银
// 中性灰：三通道等值，避免整页发蓝发紫
private val RiteBase = Color(0xFF0B0B0C)
private val RiteDeep = Color(0xFF151517)
private val Silver = Color(0xFFECECEE)
private val SilverDim = Color(0xFF9C9CA1)
private val SilverLine = Color(0xFFCFCFD4)

// 状态主色：全部收进银 / 银蓝，状态只靠明度与呼吸节奏区分，不靠色相
private val ColorIdle = Color(0xFF828286)
private val ColorListening = Color(0xFFA0A0A6)
private val ColorProcessing = Color(0xFFB6B6BC)
private val ColorSpeaking = Color(0xFFECECEE)

/**
 * 状态 -> 主色
 */
@Composable
private fun statusAccentColor(status: VoiceCallStatus): Color {
    val tokens = LocalThemeTokens.current
    fun Long?.orFallback(fallback: Color): Color = this?.let { Color(it) } ?: fallback
    return when (status) {
        VoiceCallStatus.Idle -> tokens.voiceIdle.orFallback(ColorIdle)
        VoiceCallStatus.Listening -> tokens.voiceListening.orFallback(ColorListening)
        VoiceCallStatus.Processing -> tokens.voiceProcessing.orFallback(ColorProcessing)
        VoiceCallStatus.Speaking -> tokens.voiceSpeaking.orFallback(ColorSpeaking)
        VoiceCallStatus.Error -> tokens.voiceError.orFallback(Color(0xFFB4595F))
    }
}

/**
 * 语音通话页面（通灵仪式）
 *
 * - 冷色银底 + 随状态变色的极淡光晕
 * - 正中头像叠在金属相框与光环素材上，下方 Serif 大字距名字 + Connecting...
 * - 头像背后三道银白同心圆由内向外扩散、透明度 0.5 → 0
 * - 底部三个素材圆盘按钮：免提 / 静音 / 挂断
 * - 文本输入与字幕沿用聊天页的竖线衬线风格
 * - 返回键 = 切后台继续通话（不挂断）
 * - 业务逻辑全部跑在 VoiceCallService 里，页面只负责 bind + 显示 uiState
 */
@Composable
fun VoiceCallPage(
    conversationId: Uuid,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val isInPip by RouteActivity.isInPip
    val settingsStore = remember { getKoin().get<SettingsStore>() }
    val callSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val assistant = callSettings.getCurrentAssistant()
    val assistantAvatar = assistant.avatar
    val assistantName = assistant.name
    var textInput by remember { mutableStateOf("") }
    var boundService by remember { mutableStateOf<VoiceCallService?>(null) }

    // 录音权限
    val asrPermission = rememberPermissionState(PermissionRecordAudio)

    val connection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                boundService = (binder as? VoiceCallService.LocalBinder)?.getService()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                boundService = null
            }
        }
    }

    // bind/unbind Service. 关键: onDispose 只解绑, 绝不调用 endCall/stopService
    DisposableEffect(conversationId) {
        if (VoiceCallService.activeConversationId.value != conversationId.toString()) {
            if (asrPermission.allRequiredPermissionsGranted) {
                VoiceCallService.start(context, conversationId.toString())
            }
        }
        val intent = Intent(context, VoiceCallService::class.java)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)

        onDispose {
            try {
                context.unbindService(connection)
            } catch (e: Exception) {
                Log.e(TAG, "unbindService 失败", e)
            }
        }
    }

    // 权限授予后启动 Service (如果还没启动)
    LaunchedEffect(asrPermission.allRequiredPermissionsGranted) {
        if (asrPermission.allRequiredPermissionsGranted &&
            VoiceCallService.activeConversationId.value == null
        ) {
            VoiceCallService.start(context, conversationId.toString())
        }
    }

    // 进入页面时, 如果还没权限, 请求权限
    LaunchedEffect(Unit) {
        if (!asrPermission.allRequiredPermissionsGranted) {
            asrPermission.requestPermissions()
        }
    }

    val uiState by (boundService?.uiState
        ?: MutableStateFlow(VoiceCallUiState()).asStateFlow())
        .collectAsStateWithLifecycle(initialValue = VoiceCallUiState())

    // 通话结束（含 AI 主动挂断）自动退出页面
    var hasCallStarted by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.status) {
        if (uiState.status != VoiceCallStatus.Idle) {
            hasCallStarted = true
        } else if (hasCallStarted) {
            onBack()
        }
    }

    // 返回键 = 切后台继续通话, 不挂断
    BackHandler {
        onBack()
    }

    val accentColor by animateColorAsState(
        targetValue = statusAccentColor(uiState.status),
        animationSpec = tween(durationMillis = 800),
        label = "accentColor"
    )

    val voiceBg = callSettings.voiceCallSetting
    val decoration = rememberActiveDecoration()
    val bgBase = voiceBg.backgroundColor?.toComposeColor() ?: RiteBase
    // 背景图：开了"按助手区分"且这个助手有图就用它，否则用全局图
    val effectiveBgImage = remember(voiceBg, assistant.id) {
        if (voiceBg.useAssistantBackground) {
            voiceBg.assistantBackgrounds[assistant.id.toString()].orEmpty().ifBlank { voiceBg.backgroundImage }
        } else {
            voiceBg.backgroundImage
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBase)
            .drawBehind {
                // 冷色渐变底：上深下更深，右侧一点银蓝
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(bgBase, RiteDeep, Color(0xFF08080A))
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF2A2A2E).copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.18f),
                        radius = size.maxDimension * 0.7f
                    )
                )
                // 状态色极淡地透出来，不抢银
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            accentColor.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height * 0.4f),
                        radius = size.maxDimension * 0.72f
                    )
                )
            }
    ) {
        if (effectiveBgImage.isNotBlank()) {
            AsyncImage(
                model = effectiveBgImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().alpha(0.55f),
                contentScale = ContentScale.Crop
            )
            // 压一层黑，保证银字可读
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
        }

        if (!isInPip && decoration != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DecorationScallop()
                DecorationBow(modifier = Modifier.padding(top = 10.dp))
            }
        }

        if (isInPip) {
            PipCallContent(
                accentColor = accentColor,
                avatar = assistantAvatar,
                name = assistantName,
                onHangUp = {
                    VoiceCallService.stop(context)
                    onBack()
                }
            )
        } else {
            FullCallContent(
                uiState = uiState,
                accentColor = accentColor,
                avatar = assistantAvatar,
                name = assistantName,
                subtitleColor = voiceBg.subtitleColor?.toComposeColor() ?: Silver,
                textInput = textInput,
                onTextInputChange = { textInput = it },
                onSendText = {
                    val msg = textInput
                    if (msg.isNotBlank()) {
                        boundService?.sendTextMessage(msg)
                        textInput = ""
                    }
                },
                canControl = boundService != null,
                onToggleSpeak = { boundService?.toggleSpeaker() },
                onToggleMute = { boundService?.toggleMute() },
                onFavoriteVoice = {
                    val url = uiState.lastVoiceUrl
                    if (url.isNotBlank()) {
                        scope.launch {
                            runCatching {
                                val store = getKoin().get<SettingsStore>()
                                store.update { setting ->
                                    val list = setting.voiceFavoriteSetting.favorites
                                    if (list.any { it.audioUrl == url }) setting
                                    else setting.copy(
                                        voiceFavoriteSetting = setting.voiceFavoriteSetting.copy(
                                            favorites = list + VoiceFavoriteItem(
                                                text = uiState.lastVoiceText,
                                                timestamp = System.currentTimeMillis(),
                                                audioUrl = url,
                                            )
                                        )
                                    )
                                }
                                Toast.makeText(context, "已收藏到语音", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "收藏失败: $it", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, "本轮还没有可收藏的语音", Toast.LENGTH_SHORT).show()
                    }
                },
                onDownloadVoice = {
                    val url = uiState.lastVoiceUrl
                    if (url.isNotBlank()) {
                        scope.launch {
                            runCatching {
                                val file = VoiceExport.exportVoice(
                                    context = context,
                                    url = url,
                                    baseName = "voice_${System.currentTimeMillis()}",
                                )
                                Toast.makeText(context, "已下载: ${file.name}", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "下载失败: $it", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, "本轮还没有可下载的语音", Toast.LENGTH_SHORT).show()
                    }
                },
                onHangUp = {
                    VoiceCallService.stop(context)
                    onBack()
                }
            )
        }
    }
}

/**
 * 画中画：只留涟漪、头像轮廓和挂断
 */
@Composable
private fun PipCallContent(
    accentColor: Color,
    avatar: Avatar,
    name: String,
    onHangUp: () -> Unit,
) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
        Box(contentAlignment = Alignment.Center) {
            AbyssRipple(accentColor, Modifier.size(160.dp))
            AssistantPortrait(avatar = avatar, name = name, accentColor = accentColor, size = 76.dp)
        }
        Spacer(modifier = Modifier.size(14.dp))
        RiteDisc(
            size = 46.dp,
            accentColor = SilverLine,
            enabled = true,
            onClick = onHangUp,
                ) {
                        RiteGlyph(
                            imageVector = HugeIcons.Cancel01,
                            contentDescription = "挂断",
                tint = Silver,
                modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

/**
 * 全屏通话
 */
@Composable
private fun FullCallContent(
    uiState: VoiceCallUiState,
    accentColor: Color,
    avatar: Avatar,
    name: String,
    subtitleColor: Color,
    textInput: String,
    onTextInputChange: (String) -> Unit,
    onSendText: () -> Unit,
    canControl: Boolean,
    onToggleSpeak: () -> Unit,
    onToggleMute: () -> Unit,
    onFavoriteVoice: () -> Unit,
    onDownloadVoice: () -> Unit,
    onHangUp: () -> Unit,
) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
        // 顶部：一条细银线垂下来 + 小字状态
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(top = 34.dp)
                    .width(1.dp)
                    .height(40.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, SilverLine.copy(alpha = 0.5f))
                        )
                    )
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = statusWord(uiState.status),
                color = SilverDim,
                fontSize = 9.sp,
                fontFamily = FontFamily.Serif,
                letterSpacing = 4.sp,
            )
        }

        // 中部：光环 + 相框 + 头像 + 名字 / Connecting...
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
            ) {
            Box(
                modifier = Modifier.size(272.dp),
                contentAlignment = Alignment.Center,
            ) {
                AbyssRipple(accentColor, Modifier.size(272.dp))
                // 背景光环素材，极慢自转，压得很低
                Image(
                    painter = painterResource(R.drawable.voice_halo),
                            contentDescription = null,
                    modifier = Modifier
                        .size(238.dp)
                        .alpha(0.16f)
                        .slowSpin(),
                    contentScale = ContentScale.Fit,
                        )
                AssistantPortrait(
                    avatar = avatar,
                    name = name,
                    accentColor = accentColor,
                    size = 148.dp,
                            )
                        }

            Spacer(modifier = Modifier.height(20.dp))
            if (uiState.status == VoiceCallStatus.Speaking) {
                Text(
                    text = name.ifBlank { "AI" }.uppercase(),
                    color = Silver,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 7.sp,
                )
            } else {
                Text(
                    text = "Connecting...",
                    color = SilverDim,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 5.sp,
                    )
                }
            }

        // 字幕区：沿用聊天页的竖线衬线
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp),
            ) {
                if (uiState.assistantText.isNotBlank()) {
                RiteCaption(
                        text = uiState.assistantText,
                        accentColor = accentColor,
                    label = name.ifBlank { "AI" },
                    subtitleColor = subtitleColor,
                    )
                }
                if (uiState.userTranscript.isNotBlank()) {
                RiteCaption(
                        text = uiState.userTranscript,
                    accentColor = SilverLine,
                        label = "我",
                    subtitleColor = subtitleColor.copy(alpha = 0.72f),
                )
            }
            uiState.errorMessage?.let { error ->
                Text(
                    text = error,
                    color = Color(0xFFB4595F).copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

        // 输入行
        RiteInputRow(
            value = textInput,
            onValueChange = onTextInputChange,
            onSend = onSendText,
        )

        // 三个素材圆盘：免提 / 静音 / 挂断
        Row(
            horizontalArrangement = Arrangement.spacedBy(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 18.dp, bottom = 56.dp)
        ) {
            RiteDisc(
                size = 62.dp,
                accentColor = if (uiState.isSpeakerOn) Silver else SilverDim,
                enabled = canControl,
                onClick = onToggleSpeak,
            ) {
                RiteGlyph(
                    imageVector = if (uiState.isSpeakerOn) HugeIcons.VolumeHigh else HugeIcons.VolumeOff,
                    contentDescription = "免提",
                    tint = if (uiState.isSpeakerOn) Silver else SilverDim,
                    modifier = Modifier.size(20.dp)
                )
            }
            RiteDisc(
                size = 62.dp,
                accentColor = if (uiState.isMuted) Silver else SilverDim,
                enabled = canControl,
                onClick = onToggleMute,
            ) {
                    RiteGlyph(
                    imageVector = if (uiState.isMuted) HugeIcons.MicOff01 else HugeIcons.Mic01,
                    contentDescription = "静音",
                    tint = if (uiState.isMuted) Silver else SilverDim,
                    modifier = Modifier.size(20.dp)
                    )
                }
            // 挂断不再是红色实心：跟另两个盘一样是银线圆盘，只是外圈更亮一档
            // 挂断不再是红色实心：跟另两个盘一样是银线圆盘，只是外圈更亮一档
            RiteDisc(
                size = 62.dp,
                accentColor = Silver,
                enabled = true,
                onClick = onHangUp,
            ) {
                RiteGlyph(
                    imageVector = HugeIcons.Cancel01,
                    contentDescription = "挂断",
                    tint = Silver,
                    modifier = Modifier.size(20.dp)
                )
        }
        // 收藏 / 下载本轮语音
        if (uiState.lastVoiceUrl.isNotBlank()) {
            Spacer(modifier = Modifier.size(18.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RiteGlyph(
                    imageVector = HugeIcons.Favourite,
                    contentDescription = "收藏语音",
                    tint = SilverDim,
                    modifier = Modifier.size(18.dp).clickable(onClick = onFavoriteVoice),
                )
                Spacer(modifier = Modifier.size(10.dp))
                RiteGlyph(
                    imageVector = HugeIcons.Download01,
                    contentDescription = "下载语音",
                    tint = SilverDim,
                    modifier = Modifier.size(18.dp).clickable(onClick = onDownloadVoice),
                )
            }
        }
        }
    }
}

/**
 * 头像：叠在相框正中，圆形裁切 + 内圈银边
 */
@Composable
private fun AssistantPortrait(
    avatar: Avatar,
    name: String,
    accentColor: Color,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .drawBehind {
                drawCircle(
                    color = SilverLine.copy(alpha = 0.35f),
                    radius = this.size.minDimension / 2f - 1.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.14f)),
                        center = Offset(this.size.width / 2f, this.size.height * 0.32f),
                        radius = this.size.minDimension * 0.62f,
                    ),
                    radius = this.size.minDimension / 2f
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        when (avatar) {
            is Avatar.Image -> AsyncImage(
                model = avatar.url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            is Avatar.Emoji -> Text(avatar.content, fontSize = 54.sp)

            is Avatar.Dummy -> Text(
                text = name.firstOrNull()?.toString()?.uppercase() ?: "A",
                color = Silver,
                fontSize = 46.sp,
                fontFamily = FontFamily.Serif,
            )
        }
    }
}

/**
 * 深渊波纹：三道同心圆由内向外扩散，透明度 0.5 → 0
 */
@Composable
private fun AbyssRipple(accentColor: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "abyss")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "abyss-progress"
    )
    Canvas(modifier = modifier) {
        val maxRadius = size.minDimension / 2f
        val stroke = 1.dp.toPx()
        repeat(3) { index ->
            val frac = (progress + index / 3f) % 1f
            val radius = maxRadius * (0.42f + 0.58f * frac)
            val a = 0.5f * (1f - frac)
            if (a > 0.01f) {
                drawCircle(
                    color = SilverLine.copy(alpha = a * 0.65f),
                    radius = radius,
                    style = Stroke(width = stroke)
                )
                drawCircle(
                    color = accentColor.copy(alpha = a * 0.32f),
                    radius = radius,
                    style = Stroke(width = stroke * 2.2f)
                )
            }
        }
    }
}

/**
 * 素材圆盘按钮：底下垫一层金属素材，上面压图标，外圈一道银线
 */
@Composable
private fun RiteDisc(
    size: Dp,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .drawBehind {
                drawCircle(
                    color = accentColor.copy(alpha = if (enabled) 0.45f else 0.15f),
                    radius = this.size.minDimension / 2f - 1.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.voice_plate),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (enabled) 0.5f else 0.22f),
            contentScale = ContentScale.Crop,
        )
        // 内层一道更细的银环，盘面因此不像一块纯黑
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = SilverLine.copy(alpha = if (enabled) 0.16f else 0.08f),
                radius = this.size.minDimension / 2f - 6.dp.toPx(),
                style = Stroke(width = 0.6.dp.toPx()),
            )
        }
        content()
    }
}

/**
 * 字幕块：1dp 竖向银渐变前缀线 + 衬线体，和聊天页 FlowText 一致
 */
@Composable
private fun RiteCaption(
    text: String,
    accentColor: Color,
    label: String,
    subtitleColor: Color,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(text) {
        if (text.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .heightIn(max = 132.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .heightIn(min = 34.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.55f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Spacer(modifier = Modifier.width(10.dp))
    Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
    ) {
            Text(
                text = label,
                color = accentColor.copy(alpha = 0.75f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Serif,
                letterSpacing = 3.sp,
            )
            Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = text.ifBlank { " " },
            color = subtitleColor,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontFamily = FontFamily.Serif,
            )
        }
    }
}

/**
 * 输入行：竖线 + 无框衬线输入 + 底部细银线 + 上箭头发送
 */
@Composable
private fun RiteInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(30.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, SilverLine.copy(alpha = 0.5f))
                    )
                )
        )
        Spacer(modifier = Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                color = Silver,
                fontSize = 14.sp,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.4.sp,
            ),
            cursorBrush = SolidColor(SilverLine),
            maxLines = 3,
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(modifier = Modifier.padding(bottom = 6.dp)) {
                    if (value.isBlank()) {
                        Text(
                            text = "小声说给他…",
                            color = SilverDim.copy(alpha = 0.65f),
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 0.4.sp,
                        )
}
                    inner()
                }
            },
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onSend),
            contentAlignment = Alignment.Center,
        ) {
            RiteGlyph(
                imageVector = HugeIcons.ArrowUp01,
                contentDescription = "发送",
                tint = Silver,
                modifier = Modifier.size(18.dp)
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp)
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        SilverLine.copy(alpha = 0.04f),
                        SilverLine.copy(alpha = 0.22f),
                        SilverLine.copy(alpha = 0.04f),
                    )
                )
            )
    )
}

/**
 * 光环素材极慢自转
 */
@Composable
private fun Modifier.slowSpin(): Modifier {
    val transition = rememberInfiniteTransition(label = "halo")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(52000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo-angle"
    )
    return this.then(Modifier.graphicsLayer { rotationZ = angle })
}

private fun statusWord(status: VoiceCallStatus): String = when (status) {
    VoiceCallStatus.Idle -> "RITE READY"
    VoiceCallStatus.Listening -> "LISTENING"
    VoiceCallStatus.Processing -> "THINKING"
    VoiceCallStatus.Speaking -> "SPEAKING"
    VoiceCallStatus.Error -> "DISCONNECTED"
}