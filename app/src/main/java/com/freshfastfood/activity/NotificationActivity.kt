package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.feature.notifications.CustomerNotificationsViewModel
import com.freshfastfood.feature.notifications.NotificationsUiState
import com.freshfastfood.model.Noti
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

class NotificationActivity : LocaleAwareActivity() {

    private val viewModel: CustomerNotificationsViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        sessionManager = SessionManager(this)
        val uid = sessionManager.uidForApi() ?: ""
        viewModel.load(uid)

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                NotificationListScreen(
                    state = state,
                    onBack = { finish() },
                    onRefresh = { viewModel.load(uid) },
                    onOpenDetail = { noti ->
                        viewModel.markLocalRead(noti.id)
                        startActivity(
                            Intent(this, NotificationDetailsActivity::class.java)
                                .putExtra("myclass", noti)
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationListScreen(
    state: NotificationsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: (Noti) -> Unit
) {
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.title_notification), color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar", tint = Color.White)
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
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChasquiErrorBanner(message = state.errorMessage)
                    ChasquiSecondaryButton(
                        text = stringResource(id = R.string.chasqui_retry),
                        onClick = onRefresh
                    )
                }
            }

            if (state.isLoading && state.items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ChasquiColors.BrandAction)
                }
                return@Scaffold
            }

            if (state.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ChasquiCard {
                        Text(
                            text = "No tienes notificaciones disponibles.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ChasquiColors.TextSecondary
                        )
                    }
                }
                return@Scaffold
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.items, key = { it.id ?: it.hashCode().toString() }) { noti ->
                    val unread = noti.getiSread() == 0
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (unread) ChasquiColors.BrandSoft else ChasquiColors.Surface,
                        border = BorderStroke(1.dp, if (unread) ChasquiColors.BrandPrimary.copy(alpha = 0.35f) else ChasquiColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(noti) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ChasquiColors.BrandPrimary.copy(alpha = 0.12f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Notifications,
                                        contentDescription = null,
                                        tint = ChasquiColors.BrandPrimary
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = noti.title.orEmpty().ifBlank { "Notificación" },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = ChasquiColors.TextPrimary
                                )
                                if (!noti.msg.isNullOrBlank()) {
                                    Text(
                                        text = noti.msg.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChasquiColors.TextSecondary,
                                        maxLines = 2
                                    )
                                }
                                if (!noti.date.isNullOrBlank()) {
                                    Text(
                                        text = noti.date.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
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
}
