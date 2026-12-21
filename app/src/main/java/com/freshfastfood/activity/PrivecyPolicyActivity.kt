package com.freshfastfood.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.freshfastfood.ui.components.ChasquiHtmlInfoScreen
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

class PrivecyPolicyActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()
        val html = SessionManager(this).getStringData(SessionManager.privacy)
        setContent {
            ChasquiTheme {
                ChasquiHtmlInfoScreen(
                    title = "Política de privacidad",
                    rawHtml = html,
                    emptyFallback = "Política de privacidad no disponible.",
                    onBack = { finish() }
                )
            }
        }
    }
}
