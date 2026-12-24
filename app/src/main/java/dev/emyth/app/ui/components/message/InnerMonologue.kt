/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE
 */

package dev.emyth.app.ui.components.message

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.components.rite.RiteSeal
import dev.emyth.app.ui.theme.Rite
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowUp01
import me.rerere.hugeicons.stroke.Brain01

/**
 * 内心独白。
 *
 * 收起来只是一枚银件（跟在回答末尾），点开是它当时的状态：
 * 情绪坐标、几股驱力、梦的余韵。再点一下收回银件。
 *
 * 只读快照，不回写心潮——这里改任何东西都不会影响它的状态。
 * 数据来自消息 metadata 的 `xinchao`（见 XinchaoNow.toSnapshotJson），
 * 所以历史消息翻回去看，当时那一刻也还在。
 */
@Composable
fun InnerMonologue(
    snapshot: JsonObject,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(snapshot) { mutableStateOf(false) }

    val valence = snapshot["valence"]?.jsonPrimitive?.doubleOrNull ?: 0.0
    val arousal = snapshot["arousal"]?.jsonPrimitive?.doubleOrNull ?: 0.0
    val residue = snapshot["residue"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val drives = snapshot["drives"] as? JsonArray ?: JsonArray(emptyList())

    // 一整块都是零、也没有驱力和余韵：说明当时心潮其实没给数据，宁可不画
    if (drives.isEmpty() && residue.isBlank() && valence == 0.0 && arousal == 0.0) return

    val moodWord = when {
        valence >= 0.6 -> "愉"
        valence >= 0.2 -> "平"
        valence > -0.2 -> "淡"
        valence > -0.6 -> "低"
        else -> "沉"
    }
    val arousalWord = when {
        arousal >= 0.6 -> "起"
        arousal >= 0.3 -> "平"
        else -> "静"
    }

    Column(modifier = modifier.padding(top = 2.dp)) {
        if (!expanded) {
            // 收起：一枚小银件，不占一行的高度，也不带底盘
            RiteSeal(
                imageVector = HugeIcons.Brain01,
                onClick = { expanded = true },
                size = 13.dp,
                tint = Rite.SilverDim.copy(alpha = 0.55f),
            )
            return@Column
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RiteGlyph(
                    imageVector = HugeIcons.Brain01,
                    contentDescription = "内心独白",
                    size = 13.dp,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "内心",
                    color = Rite.SilverDim.copy(alpha = 0.82f),
                    fontSize = 9.sp,
                    letterSpacing = 3.sp,
                    fontFamily = FontFamily.Serif,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "$moodWord$arousalWord  ${"%.2f".format(valence)} / ${"%.2f".format(arousal)}",
                    color = Rite.Silver.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    fontFamily = FontFamily.Serif,
                )
                Spacer(Modifier.weight(1f))
                RiteSeal(
                    imageVector = HugeIcons.ArrowUp01,
                    onClick = { expanded = false },
                    size = 11.dp,
                    tint = Rite.SilverDim.copy(alpha = 0.55f),
                )
            }

            if (drives.isNotEmpty()) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = drives.joinToString(" · ") { el ->
                        val obj = el as? JsonObject
                        val name = obj?.get("name")?.jsonPrimitive?.contentOrNull
                            ?.takeIf { it.isNotBlank() }
                            ?: obj?.get("key")?.jsonPrimitive?.contentOrNull.orEmpty()
                        val level = obj?.get("level")?.jsonPrimitive?.contentOrNull.orEmpty()
                        if (level.isBlank()) name else "$name $level"
                    },
                    color = Rite.SilverDim.copy(alpha = 0.80f),
                    fontSize = 11.sp,
                    lineHeight = 18.sp,
                    fontFamily = FontFamily.Serif,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (residue.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "梦 · $residue",
                    color = Rite.SilverBlue.copy(alpha = 0.72f),
                    fontSize = 10.5.sp,
                    lineHeight = 18.sp,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 取消息里那一段心潮快照：没有就是没接过心潮，不画图标。 */
fun List<me.rerere.ai.ui.UIMessagePart>.xinchaoSnapshot(): JsonObject? =
    firstNotNullOfOrNull { part ->
        part.metadata?.get("xinchao") as? JsonObject
    }
