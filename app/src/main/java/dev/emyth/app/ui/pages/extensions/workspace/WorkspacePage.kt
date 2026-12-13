/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.extensions.workspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Folder01
import me.rerere.hugeicons.stroke.MoreVertical
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.db.entity.WorkspaceEntity
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.ui.RikkaConfirmDialog
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalToaster
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.utils.plus
import me.rerere.workspace.WorkspaceShellStatus
import org.koin.androidx.compose.koinViewModel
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.LanguageCircle
import me.rerere.hugeicons.stroke.Puzzle
import me.rerere.hugeicons.stroke.Rocket01
import me.rerere.hugeicons.stroke.Tools
import me.rerere.hugeicons.stroke.Zap

/**
 * 工坊：匠作 + 工房。
 *
 * 上面一格一格是单件的匠作（译台、绘影、脉息、小筑、工房、匠匣），
 * 下面一列是要长期留着的工房（workspace：独立文件区 + 独立 shell）。
 * 全部直角银线石板，不出现任何 Material 大圆角与实心主色按钮。
 */
private val SlabShape = RoundedCornerShape(1.dp)

/** 一件匠作：名字、英文小字、图标、去哪 */
private data class Atelier(
    val label: String,
    val caption: String,
    val icon: ImageVector,
    val screen: Screen,
)

private val ateliers = listOf(
    Atelier("译台", "TRANSLATE", HugeIcons.LanguageCircle, Screen.Translator),
    Atelier("绘影", "IMAGE", HugeIcons.Image02, Screen.ImageGen),
    Atelier("脉息", "HEALTH", HugeIcons.Zap, Screen.Health),
    Atelier("小筑", "MINI APPS", HugeIcons.Rocket01, Screen.MiniAppManager),
    Atelier("工作间", "STUDIO", HugeIcons.Tools, Screen.Workshop),
    Atelier("匠匣", "PLUGINS", HugeIcons.Puzzle, Screen.SettingPlugins),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspacePage() {
    val navController = LocalNavController.current
    val vm = koinViewModel<WorkspaceVM>()
    val workspaces by vm.workspaces.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<WorkspaceEntity?>(null) }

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
                        text = "工坊",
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
            AtelierBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
                item("header") { AtelierHeader() }

                item("craft-title") { SectionRule("匠　作", "CRAFT") }

                ateliers.chunked(3).forEach { row ->
                    item("craft-${row.first().caption}") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { atelier ->
                                AtelierSlab(
                                    atelier = atelier,
                                    modifier = Modifier.weight(1f),
                                    onClick = { navController.navigate(atelier.screen) },
                                )
                            }
                            repeat(3 - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                item("room-title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionRule("工　房", "CHAMBERS", modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(SlabShape)
                                .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.30f))
                                .clickable { showAddDialog = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                                    imageVector = HugeIcons.Add01,
                            contentDescription = null,
                                    tint = Rite.SilverDim.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp),
                        )
                                Spacer(Modifier.width(5.dp))
                        Text(
                                    text = "新建",
                                    color = Rite.SilverDim.copy(alpha = 0.85f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 10.sp,
                                    letterSpacing = 2.sp,
                        )
                    }
                }
            }
                }

                if (workspaces.isEmpty()) {
                    item("empty") { EmptyChamber() }
                }

            items(workspaces, key = { it.id }) { workspace ->
                    WorkspaceSlab(
                    workspace = workspace,
                    onClick = { navController.navigate(Screen.WorkspaceDetail(workspace.id)) },
                    onDelete = { deleteTarget = workspace },
                )
                }

                item("tail") { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddWorkspaceDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name ->
                vm.createWorkspace(name) { result ->
                    showAddDialog = false
                    result.onFailure {
                        toaster.show(it.message ?: "工房没有立起来")
                    }
                }
            },
        )
    }

    RikkaConfirmDialog(
        show = deleteTarget != null,
        title = "抹去这间工房",
        confirmText = "抹去",
        dismissText = "留着",
        onConfirm = {
            deleteTarget?.let { vm.deleteWorkspace(it.id) }
            deleteTarget = null
        },
        onDismiss = { deleteTarget = null },
    ) {
        Text(
            text = "「${deleteTarget?.name ?: ""}」里的所有东西会一起消失。",
            color = Rite.SilverDim,
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
        )
    }
}

/* --------------------------------------------------------------------------- */

/** 底：极暗竖向渐变 + 三条垂落的银线 + 右上角一只缓慢浮沉的蛾 */
@Composable
private fun AtelierBackdrop() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0C0D11),
                            Rite.Void,
                            Color(0xFF07080A),
                        )
                    )
                )
        )

        val transition = rememberInfiniteTransition(label = "atelier")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(7200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "atelier-breath",
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight

            Canvas(modifier = Modifier.fillMaxSize()) {
                // 顶部一团极淡的银蓝，像屋顶漏下来的一点光
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Rite.SilverBlueDeep.copy(alpha = 0.42f + breath * 0.12f),
                            Color.Transparent,
                        ),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.06f),
                        radius = size.height * 0.55f,
                    ),
                    radius = size.height * 0.55f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.06f),
                )

                // 三条垂落的银线：越往下越淡，中段最亮
                val xs = listOf(0.12f, 0.5f, 0.88f)
                xs.forEachIndexed { index, fx ->
                    val x = size.width * fx
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Rite.SilverLine.copy(alpha = 0.12f + breath * 0.04f),
                                Color.Transparent,
                            )
                        ),
                        start = androidx.compose.ui.geometry.Offset(x, 0f),
                        end = androidx.compose.ui.geometry.Offset(x, size.height * 0.72f),
                        strokeWidth = if (index == 1) 1.1f else 0.7f,
                    )
                }
            }

            Image(
                painter = painterResource(R.drawable.home_moth),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(64.dp)
                    .offset(x = w * 0.70f, y = h * 0.055f + (breath * 8).dp)
                    .alpha(0.14f)
                    .graphicsLayer {
                        rotationZ = -12f + breath * 9f
                    },
            )
        }
    }
}

/** 顶部：一线垂银 + 工坊二字 */
@Composable
private fun AtelierHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(38.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.5f))
                    )
                )
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "工　坊",
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 22.sp,
            letterSpacing = 8.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "匠作与工房 · ATELIER",
            color = Rite.SilverDim.copy(alpha = 0.55f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.5.sp,
            letterSpacing = 3.sp,
        )
        Spacer(Modifier.height(12.dp))
    }
}

/** 一首一尾都是银线的分区标：左字右英 */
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
            fontSize = 11.sp,
            letterSpacing = 3.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = caption,
            color = Rite.SilverDim.copy(alpha = 0.32f),
            fontFamily = FontFamily.Serif,
            fontSize = 8.sp,
            letterSpacing = 2.sp,
        )
    }
}

/** 一件匠作：直角石板 + 0.8dp 银线 + 图标 */
@Composable
private fun AtelierSlab(
    atelier: Atelier,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(SlabShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Rite.Panel.copy(alpha = 0.90f),
                        Rite.Slate.copy(alpha = 0.94f),
                    )
                )
            )
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.18f))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = atelier.icon,
                contentDescription = atelier.label,
                tint = Rite.SilverBlue.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.height(9.dp))
            Text(
                text = atelier.label,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                letterSpacing = 1.6.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = atelier.caption,
                color = Rite.SilverDim.copy(alpha = 0.36f),
                fontFamily = FontFamily.Serif,
                fontSize = 7.5.sp,
                letterSpacing = 1.8.sp,
            )
        }
        // 左上角一小段银线，像账册的眉
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 8.dp)
                .width(10.dp)
                .height(0.8.dp)
                .background(Rite.SilverLine.copy(alpha = 0.22f))
        )
    }
}

/** 一间工房：一列，左侧竖银线，右端一个省略号菜单 */
@Composable
private fun WorkspaceSlab(
    workspace: WorkspaceEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val status = runCatching { WorkspaceShellStatus.valueOf(workspace.shellStatus) }
        .getOrDefault(WorkspaceShellStatus.DISABLED)

        Row(
            modifier = Modifier
                .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.72f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.13f))
            .clickable(onClick = onClick)
            .padding(start = 0.dp, top = 12.dp, bottom = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        // 左缘竖银线：账册的行标
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.SilverLine.copy(alpha = 0.5f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = HugeIcons.Folder01,
                contentDescription = null,
            tint = Rite.SilverDim.copy(alpha = 0.75f),
            modifier = Modifier.size(15.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                .padding(start = 10.dp),
            ) {
                Text(
                    text = workspace.name,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 13.5.sp,
                letterSpacing = 0.8.sp,
                )
            Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(workspaceStatusLabel(status)),
                color = Rite.SilverDim.copy(alpha = 0.45f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 1.2.sp,
                )
            }
            Box {
                IconButton(shape = RoundedCornerShape(1.dp), onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = HugeIcons.MoreVertical,
                        contentDescription = null,
                    tint = Rite.SilverDim.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                containerColor = Rite.Float,
                ) {
                    DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(R.string.delete),
                            color = Rite.Error,
                            fontFamily = FontFamily.Serif,
                        )
                    },
                        leadingIcon = {
                            Icon(
                                imageVector = HugeIcons.Delete01,
                                contentDescription = null,
                            tint = Rite.Error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }

/** 空工房：一段银线 + 两行灰字 */
@Composable
private fun EmptyChamber() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(30.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.35f))
                    )
                )
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "还没有工房",
            color = Rite.SilverDim.copy(alpha = 0.8f),
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "工房是助手的一间独立屋子：自己的文件区，自己的 shell。",
            color = Rite.SilverDim.copy(alpha = 0.38f),
            fontFamily = FontFamily.Serif,
            fontSize = 10.5.sp,
            letterSpacing = 0.6.sp,
        )
    }
}

/** 新建工房：只有一个下划线银条的输入框，不加任何外框 */
@Composable
private fun AddWorkspaceDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Rite.Float,
        shape = SlabShape,
        title = {
            Text(
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                letterSpacing = 3.sp,
                fontSize = 18.sp,
                text = "立一间工房",
            )
        },
        text = {
            Column {
                Text(
                    text = "给它起个名字，往后一切都在里面。",
                    color = Rite.SilverDim,
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(14.dp))
                Column {
                    BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp,
                        ),
                        cursorBrush = SolidColor(Rite.SilverBlue),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box {
                                if (name.isEmpty()) {
                                    Text(
                                        text = "工房名",
                                        color = Rite.SilverDim.copy(alpha = 0.40f),
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 14.sp,
                                        letterSpacing = 1.sp,
            )
                                }
                                inner()
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Rite.SilverLine.copy(alpha = 0.45f),
                                        Rite.SilverLine.copy(alpha = 0.08f),
                                    )
                                )
                            )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                shape = RoundedCornerShape(1.dp),
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
            ) {
                Text(
                    text = "立起来",
                    color = if (name.isNotBlank()) Rite.Silver else Rite.SilverDim.copy(alpha = 0.35f),
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.5.sp,
                )
            }
        },
        dismissButton = {
            TextButton(shape = RoundedCornerShape(1.dp), onClick = onDismiss) {
                Text("算了", color = Rite.SilverDim, fontFamily = FontFamily.Serif)
            }
        },
    )
}

internal fun workspaceStatusLabel(status: WorkspaceShellStatus): Int = when (status) {
    WorkspaceShellStatus.DISABLED -> R.string.workspace_status_disabled
    WorkspaceShellStatus.INSTALLING -> R.string.workspace_status_installing
    WorkspaceShellStatus.READY -> R.string.workspace_status_ready
    WorkspaceShellStatus.BROKEN -> R.string.workspace_status_broken
}
