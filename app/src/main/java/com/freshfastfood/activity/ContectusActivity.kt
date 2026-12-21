package com.freshfastfood.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.freshfastfood.ui.components.ChasquiHtmlInfoScreen
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

class ContectusActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()
        val html = SessionManager(this).getStringData(SessionManager.contactUs)
        setContent {
            ChasquiTheme {
                ChasquiHtmlInfoScreen(
                    title = "Contáctanos",
                    rawHtml = html,
                    emptyFallback = "Canales de contacto no disponibles.",
                    onBack = { finish() }
                )
            }
        }
    }
}
