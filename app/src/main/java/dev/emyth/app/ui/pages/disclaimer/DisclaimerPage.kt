/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.disclaimer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.background
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import dev.emyth.app.R
import dev.emyth.app.ui.theme.CustomColors
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.rite.SolidKey

private enum class LegalTab(
    val titleRes: Int,
    val contentRes: Int,
) {
    USER_AGREEMENT(
        titleRes = R.string.disclaimer_tab_user_agreement,
        contentRes = R.string.disclaimer_user_agreement_text
    ),
    PRIVACY_POLICY(
        titleRes = R.string.disclaimer_tab_privacy_policy,
        contentRes = R.string.disclaimer_privacy_policy_text
    ),
    DISCLAIMER(
        titleRes = R.string.disclaimer_tab_disclaimer,
        contentRes = R.string.disclaimer_disclaimer_text
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisclaimerPage(
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val pagerState = rememberPagerState(pageCount = { LegalTab.entries.size })
    val scope = rememberCoroutineScope()
    var accepted by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.disclaimer_page_title),
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 14.sp,
                        letterSpacing = 2.5.sp,
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = CustomColors.topBarColors,
            )
        },
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            // 这一页在 gate 里就被 return 了，站在全站衬纸之外，得自己铺同一张纸
            .paint(
                painter = painterResource(R.drawable.home_bg_stone),
                contentScale = ContentScale.Crop,
                alpha = 0.40f,
            )
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE6050506), Color(0xB3050506), Color(0xF0050506))
                )
            ),
        containerColor = Color.Transparent,
        bottomBar = {
            DisclaimerBottomBar(
                accepted = accepted,
                onAcceptedChange = { accepted = it },
                onAccept = onAccept,
                onDecline = onDecline,
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SecondaryScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                modifier = Modifier.fillMaxWidth(),
                containerColor = CustomColors.topBarColors.containerColor,
            ) {
                LegalTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        text = { Text(stringResource(tab.titleRes)) },
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
            ) { page ->
                LegalTextPage(contentRes = LegalTab.entries[page].contentRes)
            }
        }
    }
}

@Composable
private fun LegalTextPage(contentRes: Int) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(contentRes),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Serif,
                    lineHeight = 24.sp,
                ),
                color = Rite.Silver.copy(alpha = 0.86f),
                textAlign = TextAlign.Start,
            )
        }
    }
}

@Composable
private fun DisclaimerBottomBar(
    accepted: Boolean,
    onAcceptedChange: (Boolean) -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(thickness = 0.8.dp, color = Rite.SilverLine.copy(alpha = 0.16f))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Checkbox(
                checked = accepted,
                onCheckedChange = onAcceptedChange,
                colors = RiteCtl.checkbox(),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.disclaimer_accept_checkbox),
                style = MaterialTheme.typography.bodyMedium,
                color = Rite.SilverDim,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            GhostKey(text = stringResource(R.string.disclaimer_decline_button), onClick = onDecline, modifier = Modifier.weight(1f))
            SolidKey(text = stringResource(R.string.disclaimer_accept_button), onClick = onAccept, modifier = Modifier.weight(1f), enabled = accepted)
        }
    }
}
