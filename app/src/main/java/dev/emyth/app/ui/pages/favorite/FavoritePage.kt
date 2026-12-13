/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.favorite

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.R
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.utils.navigateToChatPage
import dev.emyth.app.utils.toLocalDateTime
import java.time.Instant
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Delete01
import org.koin.androidx.compose.koinViewModel

/**
 * 珍藏：从对话里掐下来的句子，一条一张纸。
 * 直角石板 + 左缘竖银线 + 右滑撕掉。
 */
private val SlabShape = RoundedCornerShape(2.dp)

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
        containerColor = Rite.Void,
        topBar = {
            TopAppBar(
                navigationIcon = { BackButton() },
                title = {
                    Text(
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 3.sp,
                        fontSize = 18.sp,
                        text = stringResource(R.string.favorite_page_title),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            FavoriteBackdrop()

            if (favorites.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 34.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.35f))
                                )
                            )
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.favorite_page_no_favorites),
                        color = Rite.SilverDim.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.5.sp,
                        letterSpacing = 1.6.sp,
                    )
                }
                return@Box
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item("head") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp),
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
                            text = "${favorites.size} 页珍藏",
                            color = Rite.SilverDim.copy(alpha = 0.7f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.8.sp,
                        )
                    }
                }
                items(favorites, key = { it.id }) { item ->
                    SwipeableFavoriteSlab(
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteBackdrop() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B0C10), Rite.Void, Color(0xFF07080A))
                    )
                )
        )
        val transition = rememberInfiniteTransition(label = "favorite")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(7000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "favorite-breath",
        )
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Rite.SilverBlueDeep.copy(alpha = 0.30f + breath * 0.10f),
                            Color.Transparent,
                        ),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.04f),
                        radius = size.height * 0.45f,
                    ),
                    radius = size.height * 0.45f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.04f),
                )
            }
            Image(
                painter = painterResource(R.drawable.home_deco_precious),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(64.dp)
                    .offset(x = w * 0.74f, y = h * 0.06f + (breath * 6).dp)
                    .alpha(0.11f)
                    .graphicsLayer { rotationZ = 5f - breath * 6f },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableFavoriteSlab(
    item: NodeFavoriteListItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        initialValue = SwipeToDismissBoxValue.Settled,
    )

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.EndToStart -> {
                onDelete()
            }

            else -> {}
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            // 撕页底：暗红一线，不是实心红块
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(SlabShape)
                    .background(Rite.Error.copy(alpha = 0.14f))
                    .border(0.8.dp, Rite.Error.copy(alpha = 0.35f), SlabShape)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = HugeIcons.Delete01,
                    contentDescription = stringResource(R.string.assistant_page_remove),
                    tint = Rite.Error.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp),
                )
            }
        },
        enableDismissFromStartToEnd = false,
        modifier = modifier,
    ) {
        FavoriteSlab(
            item = item,
            onClick = onClick,
        )
    }
}

@Composable
private fun FavoriteSlab(
    item: NodeFavoriteListItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.72f))
            .border(0.8.dp, Rite.SilverLine.copy(alpha = 0.13f), SlabShape)
            .clickable(onClick = onClick)
            .padding(start = 0.dp, end = 15.dp, top = 12.dp, bottom = 12.dp),
    ) {
        // 左缘竖银线：一页的装订边
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(52.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.45f), Color.Transparent)
                    )
                )
        )
        Spacer(Modifier.width(13.dp))
        SelectionContainer(modifier = Modifier.weight(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = item.conversationTitle.ifBlank { stringResource(R.string.favorite_page_untitled_conversation) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.5.sp,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = item.preview,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    color = Rite.SilverDim.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    lineHeight = 18.sp,
                )
                val dateText = Instant.ofEpochMilli(item.createdAt).toLocalDateTime()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(0.8.dp)
                            .background(Rite.SilverLine.copy(alpha = 0.28f))
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = dateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Rite.SilverDim.copy(alpha = 0.35f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }
    }
}