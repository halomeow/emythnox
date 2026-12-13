/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.setting

import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.Delete01
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import dev.emyth.app.data.db.entity.ManagedFileEntity
import dev.emyth.app.R
import dev.emyth.app.data.files.FileFolders
import dev.emyth.app.data.files.FilesManager
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.context.LocalToaster
import dev.emyth.app.ui.theme.CustomColors
import org.koin.compose.koinInject
import java.io.File
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

private val SlabShape = RoundedCornerShape(2.dp)

/**
 * 我的文件：App 内部收下的上传件（不是 rikanox 那些实物）。
 *
 * 和玩具箱里的「我的文件」是一对：那边看 /storage/emulated/0/rikanox 的实物，
 * 这边看 App 自己收进 filesDir/upload 的那批。两处同一套银线账册样式。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingFilesPage(
    filesManager: FilesManager = koinInject(),
) {
    val gridState = rememberLazyStaggeredGridState()
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val folders = remember { listOf(FileFolders.UPLOAD) }

    val deletedToast = stringResource(R.string.setting_files_page_deleted_toast)
    val deleteFailedToast = stringResource(R.string.setting_files_page_delete_failed_toast)

    var selectedFolder by remember { mutableStateOf(FileFolders.UPLOAD) }
    var pendingDelete by remember { mutableStateOf<ManagedFileEntity?>(null) }
    val files by filesManager.observe(selectedFolder).collectAsState(initial = emptyList())

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Rite.Float,
            shape = SlabShape,
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = stringResource(R.string.setting_files_page_delete_file_title),
                )
            },
            text = {
                Column {
                    Text(
                        text = target.displayName,
                        color = Rite.Silver.copy(alpha = 0.9f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "这一份会连磁盘上的原件一起消失。",
                        color = Rite.SilverDim.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val ok = filesManager.delete(target.id, deleteFromDisk = true)
                            toaster.show(if (ok) deletedToast else deleteFailedToast)
                            pendingDelete = null
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.setting_files_page_delete_action),
                        color = Rite.Error,
                        fontFamily = FontFamily.Serif,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(
                        text = stringResource(R.string.setting_files_page_cancel_action),
                        color = Rite.SilverDim,
                        fontFamily = FontFamily.Serif,
                    )
                }
            },
        )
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
                        text = stringResource(R.string.setting_files_page_title),
            )
        },
                navigationIcon = { BackButton() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            FilesHeader(
                count = files.size,
                folders = folders,
                selectedFolder = selectedFolder,
                onFolderSelected = { selectedFolder = it },
            )

            if (files.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                            text = stringResource(R.string.setting_files_page_no_files),
                            color = Rite.SilverDim.copy(alpha = 0.42f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.5.sp,
                            letterSpacing = 2.sp,
                        )
                    }
                }
            } else {
                LazyVerticalStaggeredGrid(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalItemSpacing = 10.dp,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    state = gridState,
                    columns = StaggeredGridCells.Fixed(2),
                ) {
                    items(files, key = { it.id }) { file ->
                        FileTile(
                            file = file,
                            fileOnDisk = filesManager.getFile(file),
                            onDelete = { pendingDelete = file },
                        )
                    }
                }
            }
        }
    }
}

/** 头：一线垂银 + 件数 + 银线目录条 */
@Composable
private fun FilesHeader(
    count: Int,
    folders: List<String>,
    selectedFolder: String,
    onFolderSelected: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.42f))
                    )
                )
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "共 $count 份",
                color = Rite.SilverDim.copy(alpha = 0.58f),
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        folders.forEach { folder ->
                val selected = selectedFolder == folder
                Box(
                    modifier = Modifier
                        .clip(SlabShape)
                        .background(
                            if (selected) Rite.SilverBlueDeep.copy(alpha = 0.55f)
                            else Color.Transparent
                        )
                        .border(
                            0.8.dp,
                            Rite.SilverLine.copy(alpha = if (selected) 0.50f else 0.16f),
                            SlabShape,
                        )
                        .clickable { onFolderSelected(folder) }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = folderDisplayName(folder),
                        color = if (selected) Rite.Silver else Rite.SilverDim.copy(alpha = 0.66f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
            )
        }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Rite.SilverLine.copy(alpha = 0.40f),
                            Rite.SilverLine.copy(alpha = 0.07f),
                        )
                    )
                )
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun folderDisplayName(folder: String): String = when (folder) {
    FileFolders.UPLOAD -> stringResource(R.string.setting_files_page_folder_upload)
    else -> folder
}

/** 一格文件：图或图标 + 名字 + 类型大小；右上角一枚极淡的删除钤 */
@Composable
private fun FileTile(
    file: ManagedFileEntity,
    fileOnDisk: File,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.72f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.12f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
                if (file.mimeType.startsWith("image/")) {
                    AsyncImage(
                        model = fileOnDisk,
                        contentDescription = file.displayName,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f),
                    contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f),
                    contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = HugeIcons.Image02,
                            contentDescription = null,
                        tint = Rite.SilverDim.copy(alpha = 0.45f),
                        modifier = Modifier.size(24.dp),
                        )
                    }
                }

            // 右上角删除：一枚小方钤，不做圆形 IconButton
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(SlabShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.18f))
                    .clickable(onClick = onDelete)
                    .padding(5.dp),
                ) {
                    Icon(
                    imageVector = HugeIcons.Delete01,
                    contentDescription = stringResource(R.string.setting_files_page_delete_content_description),
                    tint = Rite.SilverDim.copy(alpha = 0.85f),
                    modifier = Modifier.size(12.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Text(
                    text = file.displayName,
                color = Rite.Silver.copy(alpha = 0.92f),
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                letterSpacing = 0.4.sp,
                    maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatBytes(file.sizeBytes),
                    color = Rite.SilverDim.copy(alpha = 0.42f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(0.8.dp)
                        .height(8.dp)
                        .background(Rite.SilverLine.copy(alpha = 0.18f))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = file.mimeType.substringAfter('/').uppercase(),
                    color = Rite.SilverDim.copy(alpha = 0.30f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 8.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "${bytes}B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1fKB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.1fMB", mb)
    val gb = mb / 1024.0
    return String.format("%.1fGB", gb)
}
