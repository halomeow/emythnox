/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.nav

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.emyth.app.R
import dev.emyth.app.ui.context.LocalNavController

/**
 * 返回：不是箭头按钮，是一枚系在页角的蝴蝶结。
 *
 * 全站右上角/左上角退回上一页都用这一枚，点它像把书页翻回去。
 * 不画底盘、不给描边，只让丝带在纸上。
 */
@Composable
fun BackButton(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val navController = LocalNavController.current
    val desc = stringResource(R.string.back)
    Box(
        modifier = modifier
            .size(40.dp)
            .clickable { onClick?.invoke() ?: navController.popBackStack() }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.home_bow),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(19.dp),
        )
    }
}
