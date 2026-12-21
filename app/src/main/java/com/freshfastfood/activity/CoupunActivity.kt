package com.freshfastfood.activity

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.feature.checkout.CouponViewModel
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

/**
 * CHASQUI Clientes Coupons screen migrated to Kotlin + Compose + MVVM (Bloque 10).
 * Validates coupon eligibility with backend (api/check_coupon.php) before persisting discount.
 */
class CoupunActivity : LocaleAwareActivity() {

    private val viewModel: CouponViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val sessionManager = SessionManager(this)
        val amount = intent.getIntExtra("amount", 0)
        val uid = sessionManager.uidForApi().orEmpty()

        viewModel.loadCoupons()

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.appliedCoupon) {
                    val (value, id, msg) = state.appliedCoupon ?: return@LaunchedEffect
                    sessionManager.setIntData(SessionManager.COUPON, value)
                    sessionManager.setIntData(SessionManager.COUPONID, id)
                    Toast.makeText(this@CoupunActivity, msg, Toast.LENGTH_LONG).show()
                    finish()
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.title_apply_coupons),
                            onNavigateBack = { finish() },
                            containerColor = ChasquiColors.BrandPrimary,
                            contentColor = Color.White
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ChasquiColors.Background)
                            .padding(innerPadding)
                            .navigationBarsPadding()
                    ) {
                        if (state.isLoading && state.coupons.isEmpty()) {
                            CircularProgressIndicator(
                                color = ChasquiColors.BrandAction,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else if (state.coupons.isEmpty()) {
                            Text(
                                text = "No hay cupones disponibles en este momento.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ChasquiColors.TextSecondary,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!state.bannerError.isNullOrBlank()) {
                                    item { ChasquiErrorBanner(message = state.bannerError!!) }
                                }
                                items(state.coupons) { coupon ->
                                    ChasquiCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = coupon.couponTitle?.takeIf { it.isNotBlank() } ?: coupon.couponCode.orEmpty(),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = ChasquiColors.BrandPrimary
                                                )
                                                Text(
                                                    text = "Mín: $${coupon.minAmt}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ChasquiColors.TextSecondary
                                                )
                                            }
                                            if (!coupon.cDesc.isNullOrBlank()) {
                                                Text(
                                                    text = coupon.cDesc,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = ChasquiColors.TextSecondary
                                                )
                                            }
                                            ChasquiPrimaryButton(
                                                text = "Aplicar cupón",
                                                loadingText = "Validando…",
                                                onClick = {
                                                    viewModel.applyCoupon(
                                                        uid = uid,
                                                        coupon = coupon,
                                                        orderAmount = amount,
                                                        notAppliedError = getString(R.string.coupon_not_applied)
                                                    )
                                                },
                                                loading = state.isLoading
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
