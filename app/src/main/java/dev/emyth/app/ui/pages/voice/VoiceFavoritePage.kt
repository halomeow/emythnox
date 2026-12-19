/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.voice

import dev.emyth.app.ui.components.rite.RiteGlyph
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.VoiceFavoriteItem
import android.content.Intent
import android.media.MediaPlayer
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import me.rerere.hugeicons.stroke.Download01
import dev.emyth.app.utils.VoiceExport
import dev.emyth.app.data.event.AppEvent
import dev.emyth.app.data.event.AppEventBus
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.utils.plus
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Play
import org.koin.java.KoinJavaComponent.getKoin
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

@Composable
fun VoiceFavoritePage() {
    val settingsStore = getKoin().get<SettingsStore>()
    val eventBus = getKoin().get<AppEventBus>()
    val scope = rememberCoroutineScope()
    val setting by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val favorites = setting.voiceFavoriteSetting.favorites
    val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { BackButton() },
                title = { Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.5.sp,
                    fontSize = 14.sp,
                    text = "语音收藏"
                ) },
                colors = CustomColors.topBarColors,
            )
        },
        modifier = Modifier.fillMaxSize(),
        containerColor = CustomColors.topBarColors.containerColor,
    ) { innerPadding ->
        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "还没有收藏的语音",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
            return@Scaffold
        }

        LazyColumn(
            contentPadding = innerPadding + PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(favorites.reversed(), key = { it.timestamp }) { item ->
                VoiceFavoriteCard(
                    item = item,
                    dateFormat = dateFormat,
                    onPlay = {
                        if (item.audioUrl.isNotBlank()) {
                            // 有文件：直接播语音条那一段
                            scope.launch { eventBus.emit(AppEvent.Speak(item.text)) }
                        } else {
                            scope.launch { eventBus.emit(AppEvent.Speak(item.text)) }
                        }
                    },
                    onDelete = {
                        scope.launch {
                            settingsStore.update { s ->
                                s.copy(
                                    voiceFavoriteSetting = s.voiceFavoriteSetting.copy(
                                        favorites = s.voiceFavoriteSetting.favorites.filter { it.timestamp != item.timestamp }
                                    )
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun VoiceFavoriteCard(
    item: VoiceFavoriteItem,
    dateFormat: SimpleDateFormat,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(item.timestamp) {
        onDispose {
            player?.release()
            player = null
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(1.dp))
            .background(Rite.Panel)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                color = Rite.Silver,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = dateFormat.format(Date(item.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = Rite.SilverDim.copy(alpha = 0.6f),
            )
        }

        IconButton(shape = RoundedCornerShape(1.dp), onClick = {
            if (item.audioUrl.isBlank()) {
                onPlay()
            } else if (playing) {
                player?.let { runCatching { it.stop(); it.reset() } }
                playing = false
            } else {
                runCatching {
                    val mp = MediaPlayer()
                    mp.setDataSource(item.audioUrl)
                    mp.prepare()
                    mp.setOnCompletionListener { playing = false }
                    mp.start()
                    player?.release()
                    player = mp
                    playing = true
                }.onFailure { playing = false }
            }
        }) {
            RiteGlyph(
                imageVector = HugeIcons.Play,
                contentDescription = "播放",
                tint = Rite.Silver,
            )
        }
        if (item.audioUrl.isNotBlank()) {
            IconButton(shape = RoundedCornerShape(1.dp), onClick = {
                scope.launch {
                    runCatching {
                        val file = VoiceExport.exportVoice(
                            context = context,
                            url = item.audioUrl,
                            baseName = "voice_${item.timestamp}",
                        )
                        Toast.makeText(context, "已下载: ${file.name}", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, "下载失败: $it", Toast.LENGTH_SHORT).show()
                    }
                }
            }) {
                RiteGlyph(
                    imageVector = HugeIcons.Download01,
                    contentDescription = "下载",
                    tint = Rite.SilverDim.copy(alpha = 0.7f),
                )
            }
        }
        IconButton(shape = RoundedCornerShape(1.dp), onClick = onDelete) {
            RiteGlyph(
                imageVector = HugeIcons.Delete01,
                contentDescription = "删除",
                tint = Rite.SilverDim.copy(alpha = 0.55f),
            )
        }
    }
}
