package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.ui.components.ChasquiAppBadge
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles
import kotlinx.coroutines.delay

/**
 * CHASQUI Clientes launcher/splash migrated to Compose M3.
 * Avoids sluggish double-splash and provides a real Retry flow when connectivity is unavailable.
 */
class FirstActivity : LocaleAwareActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = SessionManager(this)

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.Background, darkIcons = true)
                var offlineError by remember { mutableStateOf(false) }
                var retryTrigger by remember { mutableIntStateOf(0) }

                LaunchedEffect(retryTrigger) {
                    offlineError = false
                    delay(450L)
                    if (Utiles.internetChack()) {
                        val next = if (sessionManager.getBooleanData(SessionManager.login) ||
                            sessionManager.getBooleanData(SessionManager.isopen)
                        ) {
                            Intent(this@FirstActivity, HomeActivity::class.java)
                        } else {
                            Intent(this@FirstActivity, InfoActivity::class.java)
                        }
                        startActivity(next)
                        finish()
                    } else {
                        offlineError = true
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ChasquiColors.Background)
                        .systemBarsPadding()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.chasqui_logo_official),
                        contentDescription = stringResource(id = R.string.chasqui_badge_client),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(204.dp)
                            .height(70.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_client))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.chasqui_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.BrandPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    if (!offlineError) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = ChasquiColors.BrandAction
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(id = R.string.chasqui_checking_connection),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        ChasquiCard {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ChasquiErrorBanner(
                                    message = stringResource(id = R.string.chasqui_connectivity_title)
                                )
                                Text(
                                    text = stringResource(id = R.string.chasqui_connectivity_message),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                ChasquiPrimaryButton(
                                    text = stringResource(id = R.string.chasqui_retry),
                                    onClick = { retryTrigger++ }
                                )
                                ChasquiSecondaryButton(
                                    text = stringResource(id = R.string.action_exit),
                                    onClick = { finish() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
