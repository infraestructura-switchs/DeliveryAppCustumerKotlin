package com.freshfastfood.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.freshfastfood.ui.components.ChasquiHtmlInfoScreen
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

class TramsAndConditionActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()
        val html = SessionManager(this).getStringData(SessionManager.tremcodition)
        setContent {
            ChasquiTheme {
                ChasquiHtmlInfoScreen(
                    title = "Términos y condiciones",
                    rawHtml = html,
                    emptyFallback = "Términos y condiciones no disponibles.",
                    onBack = { finish() }
                )
            }
        }
    }
}
