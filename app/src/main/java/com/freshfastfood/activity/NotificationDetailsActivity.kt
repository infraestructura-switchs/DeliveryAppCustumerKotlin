package com.freshfastfood.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.notifications.RemoteCustomerNotificationsRepository
import com.freshfastfood.model.Noti
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

class NotificationDetailsActivity : LocaleAwareActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        @Suppress("DEPRECATION")
        val noti: Noti? = intent.getParcelableExtra("myclass")
        if (noti == null) {
            finish()
            return
        }
        val uid = sessionManager.uidForApi() ?: ""
        val repo = RemoteCustomerNotificationsRepository()

        setContent {
            ChasquiTheme {
                LaunchedEffect(noti.id) {
                    if (!noti.id.isNullOrBlank()) {
                        val res = repo.markAsRead(uid, noti.id)
                        if (res is AppResult.Success) {
                            HomeActivity.notificationCount(res.data)
                        }
                    }
                }
                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        TopAppBar(
                            title = { Text(stringResource(id = R.string.title_notification_details), color = Color.White) },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ChasquiColors.BrandPrimary,
                                titleContentColor = Color.White
                            )
                        )
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = noti.title.orEmpty(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ChasquiColors.TextPrimary
                                )
                                if (!noti.date.isNullOrBlank()) {
                                    Text(
                                        text = noti.date.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChasquiColors.BrandPrimary
                                    )
                                }
                                Text(
                                    text = noti.msg.orEmpty(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ChasquiColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
