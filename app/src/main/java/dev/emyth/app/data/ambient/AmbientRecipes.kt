/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ambient

import dev.emyth.app.R
import kotlinx.serialization.Serializable

/**
 * 一张氛围唱片。
 *
 * 声音是真实现场录音（放进 `assets/ambient/`），不再用噪声现场合成——
 * 合成出来的雨"太假"，耳朵一下就能听出来。这里只留六段 CC0 录音，
 * 每段已经做过无缝循环（首尾交叉淡入淡出）和统一电平。
 */
@Serializable
data class AmbientRecipe(
    val id: String,
    val name: String,
    val latin: String,
    val hint: String,
    /** assets/ambient 下的文件名，例如 "rain.m4a" */
    val asset: String,
    /** 录音作者，页脚会写出来 */
    val author: String,
    /** 原始录音页面，方便追溯 */
    val from: String,
    val coverRes: Int,
)

/**
 * 六张唱片，全部来自 Freesound 的 CC0（公有领域）录音，可免费使用、无需授权。
 * 每一条都在本地重做过：取中段、1 秒交叉淡化做成可循环、电平统一到 -24 dB。
 */
object AmbientRecipes {

    val RAIN = AmbientRecipe(
        id = "rain",
        name = "檐口",
        latin = "RAIN, INDOORS",
        hint = "雨在外面，屋里是干的",
        asset = "rain.m4a",
        author = "samesamesame",
        from = "https://freesound.org/people/samesamesame/sounds/242889/",
        coverRes = R.drawable.rite_lace_torn,
    )

    val SEA = AmbientRecipe(
        id = "sea",
        name = "退潮",
        latin = "THE TIDE GOES OUT",
        hint = "浪一层一层退下去，石子在响",
        asset = "sea.m4a",
        author = "TRP",
        from = "https://freesound.org/people/TRP/sounds/577326/",
        coverRes = R.drawable.rite_disc_moon,
    )

    val FOREST = AmbientRecipe(
        id = "forest",
        name = "林间",
        latin = "IN THE TREES",
        hint = "风穿过树，鸟在很远的地方",
        asset = "forest.m4a",
        author = "upkey",
        from = "https://freesound.org/people/upkey/sounds/826326/",
        coverRes = R.drawable.rite_branch_roses,
    )

    val THUNDER = AmbientRecipe(
        id = "thunder",
        name = "远雷",
        latin = "THUNDER, FAR AWAY",
        hint = "雷在很远的地方滚，雨一直没停",
        asset = "thunder.m4a",
        author = "papedo",
        from = "https://freesound.org/people/papedo/sounds/478073/",
        coverRes = R.drawable.rite_chandelier,
    )

    val TRAIN = AmbientRecipe(
        id = "train",
        name = "夜车",
        latin = "THE NIGHT TRAIN",
        hint = "站台上没什么人，车还没来",
        asset = "train.m4a",
        author = "LamaMakesMusic",
        from = "https://freesound.org/people/LamaMakesMusic/sounds/420659/",
        coverRes = R.drawable.rite_lace_vert,
    )

    val CAFE = AmbientRecipe(
        id = "cafe",
        name = "后院",
        latin = "THE BACK ROOM",
        hint = "有人低声说话，杯子偶尔磕一下",
        asset = "cafe.m4a",
        author = "priesjensen",
        from = "https://freesound.org/people/priesjensen/sounds/482990/",
        coverRes = R.drawable.rite_doily_small,
    )

    val ALL = listOf(RAIN, SEA, FOREST, THUNDER, TRAIN, CAFE)

    fun byId(id: String?): AmbientRecipe = ALL.firstOrNull { it.id == id } ?: RAIN
}
