/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.music

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.R
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.data.music.MusicLibrary
import dev.emyth.app.data.music.MusicPlayer
import dev.emyth.app.data.music.MusicRepository
import dev.emyth.app.data.music.PlayMode
import dev.emyth.app.data.music.Playlist
import dev.emyth.app.data.music.Song
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalSettings
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.themeArt
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.theme.RitePanelShape
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AlarmClock
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.MusicNote01
import me.rerere.hugeicons.stroke.Next
import me.rerere.hugeicons.stroke.Pause
import me.rerere.hugeicons.stroke.Play
import me.rerere.hugeicons.stroke.Previous
import me.rerere.hugeicons.stroke.Repeat
import me.rerere.hugeicons.stroke.RepeatOne01
import me.rerere.hugeicons.stroke.Shuffle
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import dev.emyth.app.ui.components.rite.clickableNoRipple
import dev.emyth.app.ui.components.rite.riteEdgeLine
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.rite.GhostKeyContent

private val Silver = Color(0xFFEDE7F0)
private val SilverDim = Color(0xFFA69EAC)
private val SilverLine = Color(0xFFD8D0DE)
private val Ink = Color(0xFF100E11)
private val InkSoft = Color(0xFF1B1719)

/**
 * 「私语唱片」——本地音乐播放器。
 *
 * 版式沿用首页：底色压在哥特底图那一层，中间是旋转的唱片封面，
 * 底部一条极细银线当进度条，滑块是一颗白珍珠。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPage() {
    val context = LocalContext.current
    val settings = LocalSettings.current
    val player: MusicPlayer = koinInject()
    val repo: MusicRepository = koinInject()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val state by player.state.collectAsStateWithLifecycle()
    var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var permissionGranted by remember { mutableStateOf(repo.hasAudioPermission(context)) }
    var renaming by remember { mutableStateOf<Song?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Song?>(null) }
    // 长按菜单：先选歌/歌单，再选动作
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var menuPlaylist by remember { mutableStateOf<Playlist?>(null) }
    // 歌单的重命名 / 删除
    var renamingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var renamePlaylistText by remember { mutableStateOf("") }
    var pendingDeletePlaylist by remember { mutableStateOf<Playlist?>(null) }
    // 定时停播：null 表示没开；开到点直接 pause
    var sleepEndsAt by remember { mutableStateOf<Long?>(null) }
    var sleepLeftSec by remember { mutableStateOf(0) }
    // 下次点开定时键会切到哪一档（15 -> 30 -> 60 -> 关）
    var sleepStep by remember { mutableStateOf(0) }

    // 进页面把库读出来
    suspend fun reload() {
        withContext(Dispatchers.IO) {
            playlists = repo.playlists()
            songs = repo.songs(state.playlistId)
        }
    }

    LaunchedEffect(Unit) { reload() }

    // 定时停播倒计时：到点就暂停，并把状态清回关闭
    LaunchedEffect(sleepEndsAt) {
        val end = sleepEndsAt
        if (end == null) {
            sleepLeftSec = 0
            return@LaunchedEffect
        }
        while (true) {
            val left = ((end - System.currentTimeMillis()) / 1000L).toInt()
            if (left <= 0) {
                player.pause()
                sleepEndsAt = null
                sleepStep = 0
                sleepLeftSec = 0
                break
            }
            sleepLeftSec = left
            delay(1000)
        }
    }
    LaunchedEffect(state.playlistId) { reload() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissionGranted = granted }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val name = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) c.getString(idx) else null
                            } else null
                        }
                    }.getOrNull() ?: uri.lastPathSegment
                }
                val target = state.playlistId
                val song = withContext(Dispatchers.IO) { repo.importSong(uri.toString(), name, target) }
                if (song != null) reload()
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 3.sp,
                        fontSize = 18.sp,
                        text = "私语唱片",
                    )
                },
                navigationIcon = { BowBack() },
                actions = {
                    IconButton(shape = RoundedCornerShape(1.dp), onClick = {
                        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                            Manifest.permission.READ_MEDIA_AUDIO
                        else Manifest.permission.READ_EXTERNAL_STORAGE
                        if (!repo.hasAudioPermission(context)) permissionLauncher.launch(perm)
                        audioPicker.launch(arrayOf("audio/*"))
                    }) {
                        RiteGlyph(
                            imageVector = HugeIcons.MusicNote01,
                            contentDescription = "导入音乐",
                            tint = Silver.copy(alpha = 0.9f),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                },
                colors = CustomColors.topBarColors,
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            MusicBackdrop(settings)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                SpinningDisc(
                    isPlaying = state.isPlaying,
                    modifier = Modifier.size(196.dp),
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = state.currentSong?.title ?: "还没有选歌",
                    color = Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    letterSpacing = 1.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (songs.isEmpty()) "从右上角导入第一首歌" else {
                        val idx = songs.indexOfFirst { it.id == state.currentSong?.id }
                        if (idx >= 0) "第 ${idx + 1} 首 / 共 ${songs.size} 首" else "共 ${songs.size} 首"
                    },
                    color = SilverDim.copy(alpha = 0.75f),
                    fontSize = 9.sp,
                    letterSpacing = 1.6.sp,
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 银线进度条 + 珍珠滑块
                PearlSeekBar(
                    progress = state.progress,
                    onSeek = { player.seekTo((it * state.durationMs).toInt()) },
                    modifier = Modifier.padding(horizontal = 34.dp),
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 34.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatTime(state.positionMs), color = SilverDim, fontSize = 9.sp)
                    Text(formatTime(state.durationMs), color = SilverDim, fontSize = 9.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                TransportRow(
                    isPlaying = state.isPlaying,
                    mode = state.mode,
                    onPrev = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        player.previous()
                    },
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (state.currentSong != null) player.toggle()
                    },
                    onNext = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        player.next()
                    },
                    onMode = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        player.cycleMode()
                    },
                    sleepLeftSec = sleepLeftSec,
                    sleepActive = sleepEndsAt != null,
                    onSleep = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        // 15 / 30 / 60 / 关 依次轮转
                        when (sleepStep) {
                            0 -> {
                                sleepEndsAt = System.currentTimeMillis() + 15 * 60_000L
                                sleepStep = 1
                            }
                            1 -> {
                                sleepEndsAt = System.currentTimeMillis() + 30 * 60_000L
                                sleepStep = 2
                            }
                            2 -> {
                                sleepEndsAt = System.currentTimeMillis() + 60 * 60_000L
                                sleepStep = 3
                            }
                            else -> {
                                sleepEndsAt = null
                                sleepStep = 0
                            }
                        }
                    },
                )

                Spacer(modifier = Modifier.height(14.dp))

                FogRoomDoor()

                Spacer(modifier = Modifier.height(14.dp))

                PlaylistStrip(
                    playlists = playlists,
                    currentId = state.playlistId,
                    onSelect = {
                        player.setPlaylist(it)
                        scope.launch { reload() }
                    },
                    onCreate = {
                        val p = repo.createPlaylist("新歌单 ${playlists.size + 1}")
                        playlists = repo.playlists()
                        player.setPlaylist(p.id)
                    },
                    onLongPress = { playlist ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuPlaylist = playlist
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 歌曲列表：长按/拖动排序，点一下即播
                if (songs.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (!permissionGranted) "需要音频读取权限才能导入" else "这个歌单还是空的",
                                color = SilverDim.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                letterSpacing = 1.5.sp,
                            )
                        }
                    }
                } else {
                    SongList(
                        songs = songs,
                        currentId = state.currentSong?.id,
                        isPlaying = state.isPlaying,
                        onPlay = { player.playSong(it) },
                        onLongPress = { song ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuSong = song
                        },
                        onMove = { from, to ->
                            repo.moveSong(state.playlistId, from, to)
                            scope.launch { reload() }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    renaming?.let { song ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = {
                Text(
                    text = "重命名",
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                GhostKey(text = "确定", onClick = {
                    if (renameText.isNotBlank()) {
                        repo.renameSong(song.id, renameText.trim())
                        scope.launch { reload() }
                    }
                    renaming = null
                })
            },
            dismissButton = {
                GhostKey(text = "取消", onClick = { renaming = null })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    // 歌的长按菜单
    menuSong?.let { song ->
        ItemMenu(
            title = song.title,
            subtitle = "歌曲",
            actions = listOf(
                "重命名" to {
                    renaming = song
                    renameText = song.title
                },
                "删除" to { pendingDelete = song },
            ),
            onDismiss = { menuSong = null },
        )
    }

    // 歌单的长按菜单
    menuPlaylist?.let { playlist ->
        ItemMenu(
            title = playlist.name,
            subtitle = "歌单 · ${repo.songs(playlist.id).size} 首",
            actions = listOf(
                "重命名" to {
                    renamingPlaylist = playlist
                    renamePlaylistText = playlist.name
                },
                "删除" to { pendingDeletePlaylist = playlist },
            ),
            onDismiss = { menuPlaylist = null },
        )
    }

    renamingPlaylist?.let { playlist ->
        AlertDialog(
            onDismissRequest = { renamingPlaylist = null },
            title = {
                Text(
                    text = "重命名歌单",
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = {
                OutlinedTextField(
                    value = renamePlaylistText,
                    onValueChange = { renamePlaylistText = it },
                    singleLine = true,
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                GhostKey(text = "确定", onClick = {
                    if (renamePlaylistText.isNotBlank()) {
                        repo.renamePlaylist(playlist.id, renamePlaylistText.trim())
                        playlists = repo.playlists()
                    }
                    renamingPlaylist = null
                })
            },
            dismissButton = {
                GhostKey(text = "取消", onClick = { renamingPlaylist = null })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    pendingDeletePlaylist?.let { playlist ->
        AlertDialog(
            onDismissRequest = { pendingDeletePlaylist = null },
            title = {
                Text(
                    text = "删除歌单",
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = { Text("「${playlist.name}」和里面的歌曲文件会一起删掉。") },
            confirmButton = {
                GhostKeyContent(onClick = {
                    val playing = state.currentSong?.playlistId == playlist.id
                    if (playing) player.pause()
                    val ok = repo.deletePlaylist(playlist.id)
                    playlists = repo.playlists()
                    if (ok) {
                        val next = player.state.value.playlistId
                        val fallback = playlists.firstOrNull()?.id ?: MusicLibrary.DEFAULT_ID
                        player.setPlaylist(if (playlists.any { it.id == next }) next else fallback)
                        scope.launch { reload() }
                    }
                    pendingDeletePlaylist = null
                }) {
                    Text("删除", color = Color(0xFFB86A6A))
                }
            },
            dismissButton = {
                GhostKey(text = "取消", onClick = { pendingDeletePlaylist = null })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    pendingDelete?.let { song ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    text = "删除歌曲",
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = { Text("「${song.title}」会从歌单和磁盘上一起删掉。") },
            confirmButton = {
                GhostKeyContent(onClick = {
                    if (state.currentSong?.id == song.id) player.pause()
                    repo.deleteSong(song.id)
                    scope.launch { reload() }
                    pendingDelete = null
                }) {
                    Text("删除", color = Color(0xFFB86A6A))
                }
            },
            dismissButton = {
                GhostKey(text = "取消", onClick = { pendingDelete = null })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }
}

/* --------------------------------------------------------------------------- */

/** 底色：沿用首页的哥特底图，透明度再压一档，让唱片跳出来 */
@Composable
private fun MusicBackdrop(settings: dev.emyth.app.data.datastore.Settings) {
    val wallpaper = settings.getCurrentAssistant().background
    Box(modifier = Modifier.fillMaxSize().background(Ink)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B0C10), Color(0xFF12141A), Color(0xFF08080A))
                    )
                )
        )
        if (!wallpaper.isNullOrBlank()) {
            coil3.compose.AsyncImage(
                model = wallpaper,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.45f),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.home_bg_stone),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.10f),
            )
            Image(
                painter = painterResource(R.drawable.home_bg_damask),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.13f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.72f),
                        0.45f to Color.Black.copy(alpha = 0.30f),
                        1f to Color.Black.copy(alpha = 0.86f),
                    )
                )
        )
    }
}

/**
 * 唱片封面：播放时匀速转，暂停时停住但不归零。
 *
 * 用无限动画 + graphicsLayer 的绝对角度推进，暂停时保持当前角度不动，
 * 这样再按播放不会突然跳回 0 度。
 */
@Composable
private fun SpinningDisc(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "disc")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "disc-angle",
    )

    // 冻结角度：暂停时把最后一次的角度存下来
    var frozen by remember { mutableStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) frozen = angle
    }
    val rotation = if (isPlaying) angle else frozen

    // 盘缘素材：主题包可换（themeArt 是 @Composable，必须在 Canvas 外面取）
    val edgeArt = themeArt("discEdge", 0)

    // 盘外那圈银雾：唱针落下去时整张唱片是「在唱」的，不是一块静态圆片
    val halo = rememberInfiniteTransition(label = "disc-halo")
    val haloBreath by halo.animateFloat(
        initialValue = 0.0f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo-breath",
    )

    Box(
        modifier = modifier
            .drawBehind {
                // 银雾：极淡的一圈光晕，随呼吸明灭
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Silver.copy(alpha = 0.055f + haloBreath * 0.035f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.62f,
                    center = center,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(RoundedCornerShape(percent = 50))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF232024), Color(0xFF0B0A0C))
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
        // 黑胶纹路 + 盘缘刻度
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = center
            val max = size.minDimension / 2f
            var r = max * 0.38f
            while (r < max) {
                drawCircle(
                    color = Silver.copy(alpha = 0.045f),
                    radius = r,
                    center = c,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.7.dp.toPx())
                )
                r += max * 0.045f
            }
            // 盘缘一圈银环（主题包换成花边 / 珠点时，那张图叠在上面）
            drawCircle(
                color = SilverLine.copy(alpha = 0.16f),
                radius = max * 0.955f,
                center = c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
        }
        // 盘缘素材：主题包可换（花边 / 珠点 / 一圈刻度）
        if (edgeArt != 0) {
            Image(
                painter = painterResource(edgeArt),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxSize().alpha(0.22f),
            )
        }
        // 唱片中央的封面素材
        Image(
            painter = painterResource(R.drawable.home_disc_cover),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier.fillMaxSize(0.72f).alpha(0.92f),
        )
        // 中心轴孔
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(Ink),
        )
        }
    }
}

/**
 * 银线进度条：轨道是一条 1dp 的银线，滑块换成素材里那颗银宝石。
 *
 * 滑块用 Image 而不是 Canvas 里的圆，是为了让它跟吊牌、挂坠那批素材是同一套质感；
 * 位置靠 BoxWithConstraints 的宽度算，跟 Canvas 画的线共用一个 shown 值，不会错位。
 */
@Composable
private fun PearlSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableStateOf(0f) }
    val shown = if (dragging) dragProgress else progress

    val knobSize = if (dragging) 16.dp else 13.dp
    val scale by animateFloatAsState(
        targetValue = if (dragging) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pearl-scale",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                widthPx = size.width.toFloat().coerceAtLeast(1f)
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragProgress = (offset.x / widthPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek(dragProgress)
                    },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    dragProgress = (change.position.x / widthPx).coerceIn(0f, 1f)
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { },
    ) {
        val trackWidth = maxWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val y = size.height / 2f
            val x = size.width * shown
            // 未播放：一条 1dp 的银线
            drawLine(
                color = SilverLine.copy(alpha = 0.20f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // 已播放：同一根线，左侧渐亮
            if (x > 0f) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(SilverLine.copy(alpha = 0.40f), Silver.copy(alpha = 0.92f)),
                        startX = 0f,
                        endX = size.width.coerceAtLeast(1f),
                    ),
                    start = Offset(0f, y),
                    end = Offset(x, y),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // 滑块：银宝石素材，压在连线正中
        Image(
            painter = painterResource(R.drawable.home_pearl),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(knobSize)
                .align(Alignment.CenterStart)
                .offset(x = (trackWidth - knobSize) * shown)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .alpha(if (dragging) 1f else 0.88f),
        )
    }
}

/**
 * 走带控制。
 *
 * 三个次要键统一压成同一规格：同一尺寸的点击区、同一个图标大小、同一种银灰。
 * 之前大小不一是因为直接放了 IconButton 默认的 24dp 图标 + 一个 Unicode 字符，
 * 字符的视觉重量跟矢量图标差一档。现在模式键也换成图标，全部走 20dp。
 */
@Composable
private fun TransportRow(
    isPlaying: Boolean,
    mode: PlayMode,
    onPrev: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onMode: () -> Unit,
    sleepLeftSec: Int,
    sleepActive: Boolean,
    onSleep: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "play-press",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SideKey(onClick = onMode) {
            RiteGlyph(
                imageVector = when (mode) {
                    PlayMode.Sequence -> HugeIcons.Repeat
                    PlayMode.Single -> HugeIcons.RepeatOne01
                    PlayMode.Shuffle -> HugeIcons.Shuffle
                },
                contentDescription = when (mode) {
                    PlayMode.Sequence -> "列表循环"
                    PlayMode.Single -> "单曲循环"
                    PlayMode.Shuffle -> "随机播放"
                },
                tint = if (mode == PlayMode.Sequence) SilverDim.copy(alpha = 0.55f) else Silver.copy(alpha = 0.82f),
                modifier = Modifier.size(18.dp),
            )
        }
        SideKey(onClick = onPrev) {
            RiteGlyph(
                imageVector = HugeIcons.Previous,
                contentDescription = "上一首",
                tint = SilverDim.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp),
            )
        }
        // 主按钮：只有一只蝶，没有底盘也没有圆框，按下缩放
        Box(
            modifier = Modifier
                .size(58.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clickable(interactionSource = interaction, indication = null, onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            PlayButterfly(isPlaying = isPlaying)
        }
        SideKey(onClick = onNext) {
            RiteGlyph(
                imageVector = HugeIcons.Next,
                contentDescription = "下一首",
                tint = SilverDim.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp),
            )
        }
        // 定时停播：点一下在 15 / 30 / 60 / 关 之间轮转，开着时键下方挂剩余时间
        SideKey(onClick = onSleep) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RiteGlyph(
                    imageVector = HugeIcons.AlarmClock,
                    contentDescription = if (sleepActive) "定时停播（剩余 $sleepLeftSec 秒）" else "定时停播",
                    tint = if (sleepActive) Silver.copy(alpha = 0.92f) else SilverDim.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp),
                )
                if (sleepActive) {
                    Text(
                        text = if (sleepLeftSec >= 60) "${(sleepLeftSec + 59) / 60}′" else "${sleepLeftSec}″",
                        color = Silver.copy(alpha = 0.8f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 7.sp,
                        letterSpacing = 0.4.sp,
                    )
                }
            }
        }
    }
}

/**
 * 中央的播放/暂停键：一只蝶。
 *
 * 播放时是展翅的白蛾（[R.drawable.music_spread]），暂停时收成合翅的白蝶
 * （[R.drawable.music_fold]）。两张图之间用 alpha 做交叠，播放时蝶身还会
 * 轻轻地一收一放，停住之后完全静止，不给页面添乱。
 */
@Composable
private fun PlayButterfly(isPlaying: Boolean) {
    val mix by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "play-butterfly-mix",
    )
    val transition = rememberInfiniteTransition(label = "play-butterfly")
    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "play-butterfly-breathe",
    )
    val flutter = if (isPlaying) breathe else 1f

    // 蝴蝶本身有一圈留白，46dp 的框在待机时显得过大，压到 40dp 并与两侧键对齐
    Box(
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 收翅：暂停态
        Image(
            painter = painterResource(R.drawable.music_fold),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 1f - mix
                    scaleX = 1f - 0.12f * mix
                    rotationZ = 8f * mix
                },
        )
        // 展翅：播放态
        Image(
            painter = painterResource(R.drawable.music_spread),
            contentDescription = if (isPlaying) "暂停" else "播放",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = mix
                    scaleX = mix * flutter
                    scaleY = flutter
                    rotationZ = -6f * (1f - mix)
                },
        )
    }
}

/** 走带两侧的次要键：固定的 44dp 点击区，图标尺寸由调用方给 */
@Composable
private fun SideKey(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(1.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * 歌单横条。
 *
 * 长按一个歌单弹菜单（重命名 / 删除），短按切过去。
 * 「＋」造出来的歌单直接在后面追加，并立刻切过去，省一步点击。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistStrip(
    playlists: List<Playlist>,
    currentId: String,
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
    onLongPress: (Playlist) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp),
        ) {
            itemsIndexed(playlists) { _, playlist ->
                val selected = playlist.id == currentId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (selected) Silver.copy(alpha = 0.12f) else Color.Transparent)
                        .combinedClickable(
                            onClick = { onSelect(playlist.id) },
                            onLongClick = { onLongPress(playlist) },
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = playlist.name,
                        color = if (selected) Silver else SilverDim.copy(alpha = 0.7f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = "＋",
            color = SilverDim,
            fontSize = 15.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(1.dp))
                .clickable { onCreate() }
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/**
 * 歌曲列表。
 *
 * 排序用长按后上下拖：不引入第三方库，靠 lazy 列表内的逐项拖拽位移判断，
 * 松手时把 from/to 交给仓库重排 order。
 * 重命名和删除都收进长按菜单，行尾不再挂按钮，列表干净一档。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongList(
    songs: List<Song>,
    currentId: String?,
    isPlaying: Boolean,
    onPlay: (Song) -> Unit,
    onLongPress: (Song) -> Unit,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var draggingIndex by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableStateOf(0f) }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp
        ),
    ) {
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            val active = song.id == currentId
            val dragging = index == draggingIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .graphicsLayer {
                        translationY = if (dragging) dragOffset else 0f
                        alpha = if (dragging) 0.85f else 1f
                    }
                .combinedClickable(
                    onClick = { onPlay(song) },
                    onLongClick = { onLongPress(song) },
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 拖动手柄：只有最左这一小片能拖，其余区域留给上下滑列表
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(songs.size, index) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    draggingIndex = index
                                    dragOffset = 0f
                                },
                                onDragEnd = {
                                    val rowH = 48.dp.toPx()
                                    val shift = (dragOffset / rowH).toInt()
                                    val target = (index + shift).coerceIn(0, songs.size - 1)
                                    if (target != index) onMove(index, target)
                                    draggingIndex = -1
                                    dragOffset = 0f
                                },
                                onDragCancel = {
                                    draggingIndex = -1
                                    dragOffset = 0f
                                },
                            ) { _, delta ->
                                dragOffset += delta
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (dragging) {
                        // 正在拖：一道竖直银线，告诉手指抓住的是这一行
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(Silver.copy(alpha = 0.7f)),
                        )
                    } else if (active) {
                        // 正在播的一首：一颗亮珍珠
                        Box(
                            modifier = Modifier
                                .size(if (isPlaying) 5.dp else 4.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Silver.copy(alpha = if (isPlaying) 0.95f else 0.55f)),
                        )
                    } else {
                        // 其余行给两点极淡的抓位，够看出这里能拖，又不抢眼
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            repeat(2) {
                                Box(
                                    modifier = Modifier
                                        .size(2.dp)
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(SilverDim.copy(alpha = 0.35f)),
                                )
                            }
                        }
                    }
                }
                Text(
                    text = song.title,
                    color = if (active) Silver else SilverDim.copy(alpha = 0.86f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.5.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                // 行尾留一小片空白，让手指点在行尾时仍然能拖动整列
                Box(modifier = Modifier.width(8.dp))
            }
            // 分隔：一条极淡的银线
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, SilverLine.copy(alpha = 0.13f), Color.Transparent)
                        )
                    )
            )
        }
    }
}

/**
 * 长按菜单：一块压暗的黑底、一道银边，两行字。
 *
 * 自己搭而不是用 DropdownMenu，是因为窗口级菜单一定带 Material 的圆角和米白底，
 * 跟这页的黑银调对不上；Dialog 里套一个 Box 能完全控制。
 */
@Composable
private fun ItemMenu(
    title: String,
    subtitle: String,
    actions: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    val dark = actions.firstOrNull { it.first == "删除" } != null
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(1.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF15181F).copy(alpha = 0.98f), Color(0xFF08090C))
                    )
                )
                .riteEdgeLine(SilverLine.copy(alpha = 0.42f))
                .padding(vertical = 16.dp, horizontal = 18.dp),
        ) {
            Column {
                Text(
                    text = title,
                    color = Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = SilverDim.copy(alpha = 0.55f),
                    fontSize = 9.sp,
                    letterSpacing = 1.8.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))
                actions.forEach { (label, run) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(1.dp))
                            .clickable {
                                onDismiss()
                                run()
                            }
                            .padding(vertical = 11.dp, horizontal = 4.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (dark && label == "删除") Color(0xFFC98A8A) else Silver.copy(alpha = 0.88f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                            letterSpacing = 2.sp,
                        )
                    }
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, SilverLine.copy(alpha = 0.14f), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * 雾室的门：一行银线小条，通向氛围声。
 *
 * 放在播放控下面而不是顶栏——它是"给正在放的这张唱片加一层空气"，
 * 属于这一页的延伸，不是另一个独立入口。
 */
@Composable
private fun FogRoomDoor(modifier: Modifier = Modifier) {
    val nav = LocalNavController.current
    val ambient: dev.emyth.app.data.ambient.AmbientPlayer = koinInject()
    val ambientState by ambient.state.collectAsStateWithLifecycle()
    val recipe = dev.emyth.app.data.ambient.AmbientRecipes.byId(ambientState.recipeId)

    Row(
        modifier = modifier
            .fillMaxWidth(0.88f)
            .clip(RoundedCornerShape(1.dp))
            .clickableNoRipple { nav.navigate(dev.emyth.app.Screen.Ambient) }
            .padding(vertical = 9.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.rite_stars),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(18.dp).alpha(0.5f),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "雾 室",
                color = Rite.Silver.copy(alpha = 0.86f),
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                letterSpacing = 2.4.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (ambientState.playing) "正响着《${recipe.name}》，可以叠在这首歌上" else "给歌加一层空气：雨、海、林、远雷、夜车、后院",
                color = Rite.SilverDim.copy(alpha = 0.5f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RiteGlyph(
            imageVector = HugeIcons.ArrowRight01,
            contentDescription = "进雾室",
            tint = Rite.SilverDim.copy(alpha = 0.5f),
            modifier = Modifier.size(15.dp),
        )
    }
}

/**
 * 返回键：素材库里的那只蝴蝶结。
 *
 * 不再用 FilledTonalIconButton——那个白色圆底是 Material 的默认观感，
 * 跟这页的黑银一点也不搭。这里只保留一个 40dp 的点击区，图形全交给素材。
 */
@Composable
private fun BowBack(modifier: Modifier = Modifier) {
    val nav = LocalNavController.current
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(1.dp))
            .clickable { nav.popBackStack() },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.home_bow_back),
            contentDescription = "返回",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(22.dp).alpha(0.85f),
        )
    }
}

private fun formatTime(ms: Int): String {
    if (ms <= 0) return "0:00"
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}