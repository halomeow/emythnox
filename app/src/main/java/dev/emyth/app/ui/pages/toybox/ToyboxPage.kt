/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.toybox

import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.emyth.app.Screen
import dev.emyth.app.utils.plus
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.theme.CustomColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AppStore
import me.rerere.hugeicons.stroke.Brain01
import me.rerere.hugeicons.stroke.Folder01
import me.rerere.hugeicons.stroke.Puzzle
import me.rerere.hugeicons.stroke.Tools
import java.io.File
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.ui.components.rite.Colophon
import dev.emyth.app.ui.components.rite.RiteHeader
import dev.emyth.app.ui.theme.Rite
import me.rerere.hugeicons.stroke.File02

private val TOY_FILE_EXTENSIONS = setOf(
    "apk", "zip", "json", "txt", "md",
    "png", "jpg", "jpeg", "webp", "gif",
    "mp3", "mp4", "html"
)

/** 玩具箱根目录：往这里丢东西，页面自己会看见 */
private const val TOYBOX_ROOT = "/storage/emulated/0/rikanox"

private val SlabShape = RoundedCornerShape(1.dp)

private fun scanToyFiles(): List<File> {
    val root = File(TOYBOX_ROOT)
    if (!root.exists()) return emptyList()
    val collected = mutableListOf<File>()
    root.listFiles()?.forEach { entry ->
        if (entry.isFile) {
            collected += entry
        } else {
            entry.listFiles()?.filter { it.isFile }?.let { collected += it }
        }
    }
    return collected
        .filter { it.extension.lowercase() in TOY_FILE_EXTENSIONS }
        .sortedBy { it.name.lowercase() }
}

private fun installApk(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun openFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase())
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

/** 一件玩具：名字、英文小字、图标、去哪 */
private data class Toy(
    val title: String,
    val subtitle: String,
    val caption: String,
    val icon: ImageVector,
    val screen: Screen,
)

private val toys = listOf(
    Toy("工作间", "一张施工单一个对话，成品直接落进玩具箱", "STUDIO", HugeIcons.Tools, Screen.Workshop),
    Toy("网页小应用", "自己往里添的小筑书架", "MINI APPS", HugeIcons.AppStore, Screen.MiniAppManager),
    Toy("插件中心", "家里装了什么插件，能玩的直接开", "PLUGINS", HugeIcons.Puzzle, Screen.SettingPlugins),
    Toy("记忆库", "助手记住的东西，能翻能改能删", "MEMORY", HugeIcons.Brain01, Screen.MemoryBank),
)

/**
 * 玩具箱：上面是四件开着就能玩的玩具，下面是 rikanox 目录里的实物。
 * 全部直角银线石板，一格一行，像账册里的一页清单。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToyboxPage() {
    val context = LocalContext.current
    val navController = LocalNavController.current
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var scanned by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        files = withContext(Dispatchers.IO) { scanToyFiles() }
        scanned = true
    }

    Scaffold(
        containerColor = Rite.Void,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 3.sp,
                        fontSize = 18.sp,
                        text = "玩具箱",
            )
        },
                navigationIcon = { BackButton() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ToyBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
                item("header") {
                Column {
                    RiteHeader(title = "玩　具　箱", latin = "THE CURIOSITIES", titleSize = 19)
                    ToyHeader()
                }
            }

                item("play-title") { SectionRule("玩　具", "TOYS") }

                items(toys, key = { it.caption }) { toy ->
                    ToySlab(toy = toy, onClick = { navController.navigate(toy.screen) })
                }

                item("files-title") {
                    Box(modifier = Modifier.padding(top = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                ) {
                            SectionRule("我　的　文　件", "RIKANOX", modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                    Text(
                                text = "${files.size}",
                                color = Rite.SilverDim.copy(alpha = 0.5f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp,
                    )
                }
            }
                }

            if (scanned && files.isEmpty()) {
                    item("empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Rite.SilverLine.copy(alpha = 0.32f),
                                            )
                                        )
                                    )
                            )
                            Spacer(Modifier.height(10.dp))
                    Text(
                                text = "这里是空的",
                                color = Rite.SilverDim.copy(alpha = 0.7f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 12.5.sp,
                                letterSpacing = 2.sp,
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "往 $TOYBOX_ROOT 里丢 apk、zip、图片，\n这里就会自己长出来。",
                                color = Rite.SilverDim.copy(alpha = 0.34f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 10.sp,
                                letterSpacing = 0.5.sp,
                    )
                }
            }
                }

            items(files, key = { it.absolutePath }) { file ->
                    FileSlab(
                        file = file,
                        onOpen = {
                            if (file.extension.lowercase() == "apk") {
                                installApk(context, file)
                            } else {
                                openFile(context, file)
                            }
                        },
                            )
                        }

                item("tail") {
                    Colophon("CURIOSITIES · KEPT IN THE DARK")
                }
            }
        }
    }
}

/* --------------------------------------------------------------------------- */

/** 底：极暗渐变 + 左下角一团冷光 + 缓慢浮沉的一串珠子 */
@Composable
private fun ToyBackdrop() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A0B0F),
                            Rite.Ink,
                            Color(0xFF07080A),
                        )
                    )
                )
        )

        val transition = rememberInfiniteTransition(label = "toybox")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(7800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "toybox-breath",
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Rite.SilverBlueDeep.copy(alpha = 0.38f + breath * 0.10f),
                        Color.Transparent,
                    ),
                    center = androidx.compose.ui.geometry.Offset(
                        size.width * 0.16f,
                        size.height * 0.82f,
                    ),
                    radius = size.height * 0.40f,
                ),
                radius = size.height * 0.40f,
                center = androidx.compose.ui.geometry.Offset(
                    size.width * 0.16f,
                    size.height * 0.82f,
                ),
            )
        }

        Image(
            painter = painterResource(R.drawable.home_bow),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 14.dp, top = 44.dp)
                .width(56.dp)
                .alpha(0.13f)
                .graphicsLayer {
                    rotationZ = 8f - breath * 6f
                    translationY = breath * 5f
                },
        )
    }
}

/** 标题：一线垂银 + 玩具箱 + 小字 */
@Composable
private fun ToyHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.44f))
                    )
                )
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = "玩　具　箱",
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 17.sp,
            letterSpacing = 5.sp,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "TOY BOX",
            color = Rite.SilverDim.copy(alpha = 0.32f),
            fontFamily = FontFamily.Serif,
            fontSize = 8.sp,
            letterSpacing = 3.4.sp,
        )
        Spacer(Modifier.height(12.dp))
    }
}

/** 分区标：左端一小段银线 + 中文 + 英文小字 */
@Composable
private fun SectionRule(title: String, caption: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(0.9.dp)
                .background(Rite.SilverLine.copy(alpha = 0.45f))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = Rite.SilverDim.copy(alpha = 0.85f),
            fontFamily = FontFamily.Serif,
            fontSize = 10.5.sp,
            letterSpacing = 2.4.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = caption,
            color = Rite.SilverDim.copy(alpha = 0.28f),
            fontFamily = FontFamily.Serif,
            fontSize = 7.5.sp,
            letterSpacing = 2.sp,
        )
    }
}

/** 一件玩具：一行，左竖银线 + 图标 + 名字说明 + 右端英文 */
@Composable
private fun ToySlab(
    toy: Toy,
    onClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 14.dp, bottom = 14.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        // 左缘：一道竖银线，线头挂一枚菱形铆钉——陈列柜里的格位记号
        Column(
            modifier = Modifier.width(13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Rite.SilverLine.copy(alpha = 0.52f),
                                Color.Transparent,
                            )
                        )
                    )
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.rite_frame_gem_oval),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.matchParentSize().alpha(0.12f),
            )
            Icon(
                imageVector = toy.icon,
                contentDescription = toy.title,
                tint = Rite.Silver.copy(alpha = 0.74f),
                modifier = Modifier.size(15.dp),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 11.dp),
        ) {
                Text(
                text = toy.title,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 13.5.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = toy.subtitle,
                color = Rite.SilverDim.copy(alpha = 0.42f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = toy.caption,
            color = Rite.SilverDim.copy(alpha = 0.24f),
            fontFamily = FontFamily.Serif,
            fontSize = 7.5.sp,
            letterSpacing = 2.sp,
        )
    }
}

/** 一个实物文件：名字 + 类型大小；apk 可直接装，其余直接开 */
@Composable
private fun FileSlab(
    file: File,
    onOpen: () -> Unit,
) {
    val isApk = file.extension.lowercase() == "apk"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 2.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 行首一小段横线，像账册的分项符
        Box(
            Modifier
                .width(if (isApk) 14.dp else 7.dp)
                .height(0.8.dp)
                .background(Rite.SilverLine.copy(alpha = if (isApk) 0.40f else 0.16f))
        )
        Spacer(Modifier.width(11.dp))
        Icon(
            imageVector = if (isApk) HugeIcons.AppStore else HugeIcons.File02,
            contentDescription = null,
            tint = if (isApk) Rite.Silver.copy(alpha = 0.8f) else Rite.SilverDim.copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 11.dp),
        ) {
            Text(
                text = file.name,
                color = Rite.Silver.copy(alpha = 0.92f),
                fontFamily = FontFamily.Serif,
                fontSize = 12.5.sp,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${file.extension.uppercase()} · ${file.length() / 1024} KB",
                color = Rite.SilverDim.copy(alpha = 0.38f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
            )
        }
        if (isApk) {
            Text(
                text = "安装",
                color = Rite.SilverBlue.copy(alpha = 0.7f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 1.6.sp,
                )
            }
        }
    }
