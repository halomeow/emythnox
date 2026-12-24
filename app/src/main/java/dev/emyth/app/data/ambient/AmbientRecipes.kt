/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ambient

import dev.emyth.app.R
import kotlinx.serialization.Serializable

/** 噪声底色 */
enum class NoiseKind { WHITE, PINK, BROWN }

/** 这一层被哪只滤波器收窄 */
enum class BandKind { LOWPASS, HIGHPASS, BANDPASS }

/**
 * 一层声景的配方。
 *
 * 没有采样文件，声音全部由噪声 + 滤波 + 慢速振幅调制合成，
 * 所以这些参数就是"曲谱"：改一个频率，听感就换一个房间。
 */
@Serializable
data class LayerSpec(
    val id: String,
    val label: String,
    val noise: NoiseKind,
    val band: BandKind,
    /** 滤波中心 / 截止频率 */
    val freqHz: Float,
    /** 带宽（bandpass 用，越低越窄） */
    val q: Float = 0.707f,
    /** 这一层的默认权重，0..1 */
    val gain: Float,
    /** 慢速呼吸：频率与深度（涌浪、风、呼吸感） */
    val lfoHz: Float = 0f,
    val lfoDepth: Float = 0f,
    /** 稀疏击打：每秒几次、每次多大、多快衰减（雨点、铁轨、杯碟） */
    val pulseHz: Float = 0f,
    val pulseGain: Float = 0f,
    val pulseDecayMs: Float = 80f,
)

/** 一张氛围唱片：一组层的叠法 */
@Serializable
data class AmbientRecipe(
    val id: String,
    val name: String,
    val latin: String,
    val coverRes: Int,
    val hint: String,
    val layers: List<LayerSpec>,
) {
    val defaultGains: Map<String, Float> get() = layers.associate { it.id to it.gain }
}

/**
 * 六张唱片。
 *
 * 命名跟着 app 的调子走：不叫"雨声""海浪"，而是叫它这一晚的样子。
 */
object AmbientRecipes {

    val RAIN = AmbientRecipe(
        id = "rain",
        name = "檐口",
        latin = "RAIN ON THE EAVES",
        coverRes = R.drawable.rite_lace_torn,
        hint = "雨点敲在铁皮檐上，屋里是干的",
        layers = listOf(
            LayerSpec("bed", "雨幕", NoiseKind.BROWN, BandKind.LOWPASS, 900f, gain = 0.55f),
            LayerSpec(
                "drop", "雨点", NoiseKind.WHITE, BandKind.BANDPASS, 3200f, q = 0.6f,
                gain = 0.30f, pulseHz = 9f, pulseGain = 0.5f, pulseDecayMs = 45f,
            ),
            LayerSpec("roof", "屋檐", NoiseKind.WHITE, BandKind.LOWPASS, 220f, gain = 0.22f),
        ),
    )

    val SEA = AmbientRecipe(
        id = "sea",
        name = "退潮",
        latin = "THE TIDE GOES OUT",
        coverRes = R.drawable.rite_disc_moon,
        hint = "浪一层一层退下去，沙子在响",
        layers = listOf(
            LayerSpec(
                "swell", "涌浪", NoiseKind.BROWN, BandKind.LOWPASS, 420f, gain = 0.60f,
                lfoHz = 0.085f, lfoDepth = 0.55f,
            ),
            LayerSpec(
                "wash", "浪尾", NoiseKind.WHITE, BandKind.LOWPASS, 1400f, gain = 0.26f,
                lfoHz = 0.13f, lfoDepth = 0.42f,
            ),
            LayerSpec("sand", "沙", NoiseKind.PINK, BandKind.HIGHPASS, 5200f, gain = 0.10f),
        ),
    )

    val FOREST = AmbientRecipe(
        id = "forest",
        name = "林间",
        latin = "IN THE TREES",
        coverRes = R.drawable.rite_branch_roses,
        hint = "风穿过树，叶子自己翻面",
        layers = listOf(
            LayerSpec(
                "wind", "风", NoiseKind.PINK, BandKind.LOWPASS, 620f, gain = 0.52f,
                lfoHz = 0.05f, lfoDepth = 0.5f,
            ),
            LayerSpec("leaf", "叶", NoiseKind.WHITE, BandKind.BANDPASS, 5200f, q = 0.5f, gain = 0.18f),
            LayerSpec(
                "bird", "远鸟", NoiseKind.PINK, BandKind.BANDPASS, 2600f, q = 1.2f,
                gain = 0.16f, pulseHz = 0.9f, pulseGain = 0.55f, pulseDecayMs = 130f,
            ),
        ),
    )

    val THUNDER = AmbientRecipe(
        id = "thunder",
        name = "远雷",
        latin = "THUNDER, FAR AWAY",
        coverRes = R.drawable.rite_chandelier,
        hint = "雷在很远的地方滚，窗子在抖",
        layers = listOf(
            LayerSpec(
                "roll", "闷雷", NoiseKind.BROWN, BandKind.LOWPASS, 140f, gain = 0.55f,
                lfoHz = 0.03f, lfoDepth = 0.35f,
                pulseHz = 0.08f, pulseGain = 0.9f, pulseDecayMs = 900f,
            ),
            LayerSpec("hisss", "雨丝", NoiseKind.PINK, BandKind.BANDPASS, 2000f, q = 0.5f, gain = 0.24f),
            LayerSpec("glass", "窗抖", NoiseKind.WHITE, BandKind.HIGHPASS, 4000f, gain = 0.08f),
        ),
    )

    val TRAIN = AmbientRecipe(
        id = "train",
        name = "夜车",
        latin = "THE NIGHT TRAIN",
        coverRes = R.drawable.rite_lace_vert,
        hint = "车厢很稳，铁轨在下面数着拍子",
        layers = listOf(
            LayerSpec("car", "车厢", NoiseKind.BROWN, BandKind.LOWPASS, 320f, gain = 0.55f),
            LayerSpec(
                "rail", "铁轨", NoiseKind.WHITE, BandKind.BANDPASS, 1800f, q = 0.8f,
                gain = 0.22f, pulseHz = 1.6f, pulseGain = 0.6f, pulseDecayMs = 55f,
            ),
            LayerSpec("cut", "风切", NoiseKind.WHITE, BandKind.HIGHPASS, 4200f, gain = 0.12f),
        ),
    )

    val CAFE = AmbientRecipe(
        id = "cafe",
        name = "后院",
        latin = "THE BACK ROOM",
        coverRes = R.drawable.rite_doily_small,
        hint = "有人低声说话，杯子偶尔磕一下",
        layers = listOf(
            LayerSpec(
                "murmur", "人声", NoiseKind.PINK, BandKind.BANDPASS, 700f, q = 0.9f,
                gain = 0.40f, lfoHz = 0.19f, lfoDepth = 0.35f,
            ),
            LayerSpec(
                "cup", "杯碟", NoiseKind.WHITE, BandKind.BANDPASS, 4600f, q = 1.6f,
                gain = 0.20f, pulseHz = 0.7f, pulseGain = 0.8f, pulseDecayMs = 90f,
            ),
            LayerSpec("air", "空调", NoiseKind.BROWN, BandKind.LOWPASS, 260f, gain = 0.20f),
        ),
    )

    val ALL = listOf(RAIN, SEA, FOREST, THUNDER, TRAIN, CAFE)

    fun byId(id: String?): AmbientRecipe = ALL.firstOrNull { it.id == id } ?: RAIN
}
