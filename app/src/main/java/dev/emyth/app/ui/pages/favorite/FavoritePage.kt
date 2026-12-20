/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.favorite

import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Delete01
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import dev.emyth.app.R
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.utils.navigateToChatPage
import dev.emyth.app.utils.plus
import dev.emyth.app.utils.toLocalDateTime
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.components.rite.BeadRule
import dev.emyth.app.ui.components.rite.BreathingOrnament
import dev.emyth.app.ui.components.rite.Colophon
import dev.emyth.app.ui.components.rite.RiteHeader
import dev.emyth.app.ui.components.rite.RiteFrameBox
import dev.emyth.app.ui.components.rite.RiteInkSeal
import dev.emyth.app.ui.theme.themeFrame
import dev.emyth.app.ui.components.rite.clickableNoRipple
import dev.emyth.app.ui.theme.Rite

/**
 * 珍藏 —— 一间标本抽屉柜。
 *
 * 每条收藏是一枚被火漆封住的标签：正文写在羊皮小条上，日期压成底部蚀刻小字。
 * 条目不等高、两列错落，像柜里大小不一的格子。右上一枚火漆，点开才拆封全文。
 * 左滑拉出一道暗红封条，线上挂着封印，松手即焚。
 */
private val SealShape = RoundedCornerShape(1.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritePage(vm: FavoriteVM = koinViewModel()) {
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val favorites = vm.nodeFavorites.collectAsStateWithLifecycle().value
    val favoriteRemovedText = stringResource(R.string.favorite_page_removed)
    val undoText = stringResource(R.string.history_page_undo)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { BackButton() },
                title = {
                    Text(
                        color = Rite.SilverDim,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 4.sp,
                        fontSize = 13.sp,
                        text = stringResource(R.string.favorite_page_title),
            )
        },
                colors = CustomColors.topBarColors,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
            CabinetBackdrop()

            if (favorites.isEmpty()) {
                EmptyCabinet()
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 30.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalItemSpacing = 11.dp,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                        Column {
                            RiteHeader(
                                title = "珍　藏",
                                latin = "THE RELIQUARY",
                                titleSize = 19,
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.rite_frame_oval_wide),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(30.dp).alpha(0.22f),
                                )
                                Spacer(Modifier.width(8.dp))
                Text(
                                    text = "共 ${favorites.size} 件 · 均已归档",
                                    color = Rite.SilverDim.copy(alpha = 0.6f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.6.sp,
                                )
                                Spacer(Modifier.weight(1f))
                                Image(
                                    painter = painterResource(R.drawable.rite_wreath),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(26.dp).alpha(0.16f),
                )
            }
                        }
        }

            items(favorites, key = { it.id }) { item ->
                        SwipeableSeal(
                    item = item,
                    onClick = { navigateToChatPage(navController, item.conversationId, nodeId = item.nodeId) },
                    onDelete = {
                        scope.launch {
                            val entity = vm.getEntityByRefKey(item.refKey) ?: return@launch
                            vm.removeFavorite(item.refKey)
                            val result = snackbarHostState.showSnackbar(
                                message = favoriteRemovedText,
                                actionLabel = undoText,
                                withDismissAction = true,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                vm.restoreFavorite(entity)
                            }
                        }
                    },
                            modifier = Modifier.fillMaxWidth().animateItem(),
                )
                    }

                    item(span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                        Colophon("CABINET OF SMALL ETERNITIES")
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------------ */

/** 柜底：一整面暗墙 + 一处顶部光，两侧垂角 */
@Composable
private fun CabinetBackdrop() {
    Box(Modifier.fillMaxSize()) {

        Image(
            painter = painterResource(R.drawable.rite_texture_dark),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.05f),
        )
        val t = rememberInfiniteTransition(label = "reliquary")
        val breath by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breath",
        )
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                val c = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.05f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Rite.SilverBlueDeep.copy(alpha = 0.34f + breath * 0.10f), Color.Transparent),
                        center = c,
                        radius = size.height * 0.46f,
                    ),
                    radius = size.height * 0.46f,
                    center = c,
                )
            }
            // 左下角垂着的蝴蝶结，右上角探出一条枝叶
            Image(
                painter = painterResource(R.drawable.rite_bow_small),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(52.dp)
                    .offset(x = (-10).dp, y = maxHeight * 0.30f)
                    .alpha(0.13f)
                    .graphicsLayer { rotationZ = -12f },
            )
            Image(
                painter = painterResource(R.drawable.rite_leaf_branch),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(78.dp)
                    .offset(x = maxWidth * 0.62f, y = maxHeight * 0.05f)
                    .alpha(0.07f)
                    .graphicsLayer { rotationZ = 26f },
            )
            Image(
                painter = painterResource(R.drawable.rite_frame_case),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(96.dp)
                    .offset(x = maxWidth * 0.80f, y = maxHeight * 0.42f)
                    .alpha(0.05f),
            )
        }
    }
}

@Composable
private fun EmptyCabinet() {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 空态：一枚落在纸上的花束（主题包可换）+ 底下极慢呼吸的相框
        RiteInkSeal(
            drawable = themeFrame("emptySeal", R.drawable.rite_bouquet),
            size = 92.dp,
        )
        Spacer(Modifier.height(12.dp))
        BreathingOrnament(R.drawable.rite_frame_baroque_silver, 84.dp, base = 0.10f, swing = 0.07f)
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.favorite_page_no_favorites),
            color = Rite.SilverDim.copy(alpha = 0.6f),
            fontFamily = FontFamily.Serif,
            fontSize = 12.5.sp,
            letterSpacing = 1.6.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = "nothing sealed yet",
            color = Rite.SilverDim.copy(alpha = 0.28f),
            fontFamily = FontFamily.Serif,
            fontSize = 8.5.sp,
            letterSpacing = 2.6.sp,
        )
    }
}

/* ------------------------------------------------------------------------ */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableSeal(
    item: NodeFavoriteListItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState(initialValue = SwipeToDismissBoxValue.Settled)
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) onDelete()
    }

    val swipeAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) 0f else 1f,
        label = "seal-swipe",
    )
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(SealShape)
                    .background(Rite.ErrorWash.copy(alpha = 0.9f * swipeAlpha))
                    ,
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(
                    Modifier.padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "焚",
                        color = Rite.Error.copy(alpha = 0.85f * swipeAlpha),
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        letterSpacing = 2.sp,
                )
                    Spacer(Modifier.width(7.dp))
                    Image(
                        painter = painterResource(R.drawable.rite_ring_pearl),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(15.dp).alpha(0.6f * swipeAlpha),
                    )
                }
            }
        },
        enableDismissFromStartToEnd = false,
        modifier = modifier,
    ) {
        // 相框盒：收藏卡外面套一个空心珍珠框。
        // 框本身是空心的（中间透明），正好把卡片装进去；
        // 厚度靠同一张框原样复制几份、每份右下挪一点做出来——
        // 只位移不改色，所以素材还是那张素材。
        RiteFrameBox(
            frame = themeFrame("favoriteFrame", R.drawable.rite_frame_pearlsq),
            thickness = 2,
            thicknessStep = 1.dp,
            sheen = true,
            contentPadding = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            SealCard(item = item, onClick = onClick)
        }
    }
}

/**
 * 一枚封缄的标签。
 * 纸面 + 左缘装订线 + 右上一道半解开的火漆（点开拆封）。
 */
@Composable
private fun SealCard(item: NodeFavoriteListItem, onClick: () -> Unit) {
    var unsealed by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(SealShape)
    ) {
        // 石板底：不透明的冷银灰，底层壁纸的暖色透不上来
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(Rite.Panel, Rite.Slate)))
        )
        // 左缘装订线
        Box(
            Modifier
                .width(1.dp)
                .fillMaxHeight()
                .padding(vertical = 7.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.42f), Color.Transparent)
                    )
                )
                .align(Alignment.CenterStart)
        )

        Column(
            Modifier
                .clickableNoRipple { if (!unsealed) unsealed = true; onClick() }
                .padding(start = 13.dp, end = 12.dp, top = 13.dp, bottom = 11.dp)
        ) {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.conversationTitle.ifBlank { stringResource(R.string.favorite_page_untitled_conversation) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        letterSpacing = 0.7.sp,
                    )
                    Text(
                        text = item.preview,
                        maxLines = if (unsealed) 40 else 4,
                        overflow = TextOverflow.Ellipsis,
                        color = Rite.SilverDim.copy(alpha = 0.72f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(9.dp)
                        .height(0.8.dp)
                        .background(Rite.SilverLine.copy(alpha = 0.26f))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = Instant.ofEpochMilli(item.createdAt).toLocalDateTime(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Rite.SilverDim.copy(alpha = 0.32f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.8.sp,
        )
    }
}

        // 该条目的封蜡：未拆是实心，拆开即碎
        Image(
            painter = painterResource(R.drawable.rite_ring_pearl),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp)
                .size(13.dp)
                .alpha(if (unsealed) 0.28f else 0.55f),
                )
            }
        }
