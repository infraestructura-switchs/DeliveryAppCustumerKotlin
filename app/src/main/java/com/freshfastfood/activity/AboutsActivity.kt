package com.freshfastfood.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.freshfastfood.ui.components.ChasquiHtmlInfoScreen
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

class AboutsActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()
        val html = SessionManager(this).getStringData(SessionManager.aboutUs)
        setContent {
            ChasquiTheme {
                ChasquiHtmlInfoScreen(
                    title = "Acerca de CHASQUI",
                    rawHtml = html,
                    emptyFallback = "Información institucional no disponible.",
                    onBack = { finish() }
                )
            }
        }
    }
}
