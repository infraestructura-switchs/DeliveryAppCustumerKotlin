package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.model.User
import com.freshfastfood.ui.components.ChasquiAppBadge
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector
)

/**
 * CHASQUI Clientes onboarding (Compose HorizontalPager, Bloque 3 visual polish).
 * Preserves exact 3 original onboarding steps and guest entry behavior without adding new features.
 */
class InfoActivity : LocaleAwareActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = SessionManager(this)

        fun completeOnboarding() {
            sessionManager.setBooleanData(SessionManager.isopen, true)
            val guest = User().apply {
                id = "0"
                name = "Invitado"
                email = ""
                mobile = ""
            }
            sessionManager.setUserDetails("", guest)
            startActivity(Intent(this@InfoActivity, HomeActivity::class.java))
            finish()
        }

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.Background, darkIcons = true)
                val pages = listOf(
                    OnboardingSlide(
                        R.string.chasqui_onb_1_title,
                        R.string.chasqui_onb_1_desc,
                        Icons.Filled.ShoppingCart
                    ),
                    OnboardingSlide(
                        R.string.chasqui_onb_2_title,
                        R.string.chasqui_onb_2_desc,
                        Icons.Filled.CheckCircle
                    ),
                    OnboardingSlide(
                        R.string.chasqui_onb_3_title,
                        R.string.chasqui_onb_3_desc,
                        Icons.Filled.LocationOn
                    )
                )
                val pagerState = rememberPagerState(pageCount = { pages.size })
                val scope = rememberCoroutineScope()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ChasquiColors.Background)
                        .systemBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_client))
                        if (pagerState.currentPage < pages.lastIndex) {
                            TextButton(onClick = { completeOnboarding() }) {
                                Text(
                                    text = stringResource(id = R.string.action_skip),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChasquiColors.BrandAction
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Image(
                        painter = painterResource(id = R.drawable.chasqui_logo_official),
                        contentDescription = stringResource(id = R.string.chasqui_badge_client),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(204.dp)
                            .height(68.dp)
                    )

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { page ->
                        val slide = pages[page]
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ChasquiColors.BrandSoft,
                                shadowElevation = 1.dp,
                                modifier = Modifier.size(88.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = slide.icon,
                                        contentDescription = null,
                                        tint = ChasquiColors.BrandAction,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(22.dp))
                            ChasquiCard {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(id = slide.titleRes),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stringResource(id = slide.descRes),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = ChasquiColors.TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(pages.size) { index ->
                            val selected = index == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 24.dp else 8.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) ChasquiColors.BrandAction else ChasquiColors.Border
                                    )
                            )
                        }
                    }

                    ChasquiPrimaryButton(
                        text = stringResource(
                            id = if (pagerState.currentPage == pages.lastIndex) {
                                R.string.action_finish
                            } else {
                                R.string.action_next
                            }
                        ),
                        onClick = {
                            if (pagerState.currentPage < pages.lastIndex) {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            } else {
                                completeOnboarding()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
