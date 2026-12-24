/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.ambient

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.R
import dev.emyth.app.data.ambient.AmbientPlayer
import dev.emyth.app.data.ambient.AmbientRecipe
import dev.emyth.app.data.ambient.AmbientRecipes
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.data.music.MusicPlayer
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalSettings
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.components.rite.Colophon
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.components.rite.SolidKey
import dev.emyth.app.ui.components.rite.clickableNoRipple
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Pause
import me.rerere.hugeicons.stroke.Play
import org.koin.compose.koinInject

/**
 * 雾室：氛围声。
 *
 * 一句话的定调：这里不是"另一个音乐页"，是给现有的歌加一层空气。
 * 每张唱片是一组噪声层的叠法（雨幕/雨点/屋檐这样的三层），
 * 每层的权重都能单独推；全部归零就是什么都没有——所以"可以加，也可以不加"。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientPage() {
    val ambient: AmbientPlayer = koinInject()
    val music: MusicPlayer = koinInject()
    val store: SettingsStore = koinInject()
    val settings = LocalSettings.current
    val scope = rememberCoroutineScope()

    val state by ambient.state.collectAsStateWithLifecycle()
    val musicState by music.state.collectAsStateWithLifecycle()
    val recipe = AmbientRecipes.byId(state.recipeId)
    val duckWithMusic = settings.ambientSetting.duckWithMusic

    // 进来先按上次的样子摆好，但默认不出声
    LaunchedEffect(Unit) {
        val saved = settings.ambientSetting
        ambient.restore(saved.recipeId, saved.gains, saved.master)
        if (saved.autoStart) ambient.start()
    }

    // 放歌的时候氛围让一点，音乐一停就回来
    LaunchedEffect(musicState.isPlaying, duckWithMusic) {
        ambient.setDuck(if (duckWithMusic && musicState.isPlaying) 0.4f else 1f)
    }

    // 改了就记下来（换唱片、推权重、拧总音量都算）
    LaunchedEffect(state.recipeId, state.gains, state.master) {
        // 推滑杆时会连续变，稍等一下再落盘，别把 DataStore 写爆
        kotlinx.coroutines.delay(180)
        store.update { current ->
            current.copy(
                ambientSetting = current.ambientSetting.copy(
                    recipeId = state.recipeId,
                    gains = state.gains,
                    master = state.master,
                )
            )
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
                        text = "雾室",
                    )
                },
                navigationIcon = { BowBack() },
                actions = {
                    IconButton(
                        shape = RoundedCornerShape(1.dp),
                        onClick = { ambient.toggle() },
                    ) {
                        RiteGlyph(
                            imageVector = if (state.playing) HugeIcons.Pause else HugeIcons.Play,
                            contentDescription = if (state.playing) "停下" else "开始",
                            tint = Rite.Silver.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                colors = CustomColors.topBarColors,
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            FogBackdrop()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                FogDisc(
                    recipe = recipe,
                    playing = state.playing,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = recipe.name,
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    letterSpacing = 4.sp,
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = recipe.latin,
                    color = Rite.SilverDim.copy(alpha = 0.55f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 8.5.sp,
                    letterSpacing = 3.sp,
                )
                Spacer(modifier = Modifier.height(9.dp))
                Text(
                    text = recipe.hint,
                    color = Rite.SilverDim.copy(alpha = 0.72f),
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 40.dp),
                )

                Spacer(modifier = Modifier.height(22.dp))
                Hairline()
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "唱 片 架",
                    color = Rite.SilverDim.copy(alpha = 0.5f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    letterSpacing = 2.5.sp,
                    modifier = Modifier.align(Alignment.Start).padding(start = 26.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))

                RecipeRack(
                    current = state.recipeId,
                    onSelect = { ambient.selectRecipe(it) },
                )

                Spacer(modifier = Modifier.height(20.dp))
                Hairline()
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "层",
                            color = Rite.SilverDim.copy(alpha = 0.5f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            letterSpacing = 2.5.sp,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "合起来就是这张唱片",
                            color = Rite.SilverDim.copy(alpha = 0.34f),
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    recipe.layers.forEach { layer ->
                        val weight = state.gains[layer.id] ?: layer.gain
                        LayerRow(
                            label = layer.label,
                            weight = weight,
                            onWeight = { ambient.setLayerGain(layer.id, it) },
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LayerRow(
                        label = "总音量",
                        weight = state.master,
                        onWeight = { ambient.setMaster(it) },
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SolidKey(
                            text = if (state.playing) "停 下" else "开 始",
                            onClick = { ambient.toggle() },
                            modifier = Modifier.weight(1f),
                        )
                        GhostKey(
                            text = "归 零",
                            onClick = {
                                recipe.layers.forEach { ambient.setLayerGain(it.id, 0f) }
                                if (state.playing) ambient.stop()
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "放歌时自动让一点",
                                color = Rite.Silver.copy(alpha = 0.82f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.2.sp,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (musicState.isPlaying) "现在私语唱片在放，雾室压到四成" else "私语唱片在放的时候，雾室压到四成",
                                color = Rite.SilverDim.copy(alpha = 0.5f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp,
                            )
                        }
                        Switch(
                            checked = duckWithMusic,
                            onCheckedChange = { on ->
                                scope.launch {
                                    store.update { current ->
                                        current.copy(
                                            ambientSetting = current.ambientSetting.copy(
                                                duckWithMusic = on
                                            )
                                        )
                                    }
                                }
                            },
                            colors = RiteCtl.switch(),
                        )
                    }
                }

                Colophon(latin = "THE FOG ROOM \u00B7 N\u00BA 07")
            }
        }
    }
}

/* --------------------------------------------------------------------------- */

/** 返回：蝴蝶结，跟私语唱片同一枚 */
@Composable
private fun BowBack(modifier: Modifier = Modifier) {
    val nav = LocalNavController.current
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(1.dp))
            .clickableNoRipple { nav.popBackStack() },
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

/** 正在听的那一张：一枚转着的唱片，盖着这张唱片的封套图 */
@Composable
private fun FogDisc(recipe: AmbientRecipe, playing: Boolean) {
    val transition = rememberInfiniteTransition(label = "fog-disc")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing)
        ),
        label = "fog-disc-spin",
    )

    Box(
        modifier = Modifier.size(206.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.rite_disc_moon_silver),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(rotationZ = if (playing) spin else 0f)
                .alpha(0.42f),
        )
        Box(
            modifier = Modifier.size(150.dp).clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(recipe.coverRes),
                contentDescription = recipe.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.62f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0x00FFFFFF),
                                Color(0x6608080A),
                                Color(0xE6060607),
                            ),
                            center = Offset.Unspecified,
                        )
                    )
            )
            Text(
                text = "N\u00BA${AmbientRecipes.ALL.indexOf(recipe) + 1}",
                color = Rite.SilverLine.copy(alpha = 0.42f),
                fontFamily = FontFamily.Serif,
                fontSize = 8.sp,
                letterSpacing = 2.sp,
            )
        }
    }
}

/** 唱片架：六张，横着排开，选中的只是提亮，不做选中框 */
@Composable
private fun RecipeRack(current: String, onSelect: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(AmbientRecipes.ALL, key = { it.id }) { item ->
            val selected = item.id == current
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(70.dp)
                    .clickableNoRipple { onSelect(item.id) },
            ) {
                Image(
                    painter = painterResource(item.coverRes),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .alpha(if (selected) 0.92f else 0.40f),
                )
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = item.name,
                    color = if (selected) Rite.Silver else Rite.SilverDim.copy(alpha = 0.48f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 一行权重：名字在左，滑杆在中，百分比在最右 */
@Composable
private fun LayerRow(label: String, weight: Float, onWeight: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Rite.Silver.copy(alpha = 0.86f),
            fontFamily = FontFamily.Serif,
            fontSize = 11.5.sp,
            letterSpacing = 1.4.sp,
            modifier = Modifier.width(58.dp),
        )
        Slider(
            value = weight.coerceIn(0f, 1f),
            onValueChange = onWeight,
            colors = RiteCtl.slider(),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${(weight * 100).toInt()}",
            color = Rite.SilverDim.copy(alpha = 0.6f),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(26.dp),
        )
    }
}

/** 银线：两端渐隐，一页只用它切段 */
@Composable
private fun Hairline() {
    Spacer(
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.16f),
                        Color.Transparent,
                    )
                )
            )
    )
}

/** 底色：比音乐页再暗一档，雾是雾，唱片要跳出来 */
@Composable
private fun FogBackdrop() {
    val wallpaper = LocalSettings.current.getCurrentAssistant().background
    Box(modifier = Modifier.fillMaxSize().background(Rite.Void)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF07080B), Color(0xFF101218), Color(0xFF060607))
                    )
                )
        )
        if (!wallpaper.isNullOrBlank()) {
            coil3.compose.AsyncImage(
                model = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.38f),
            )
        }
        Image(
            painter = painterResource(R.drawable.rite_stars),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.10f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xB3060607),
                            Color(0x1A060607),
                            Color(0x99060607),
                        )
                    )
                )
        )
    }
}
