package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.fragment.app.Fragment
import com.freshfastfood.R
import com.freshfastfood.database.DatabaseHelper
import com.freshfastfood.feature.home.CustomerHomeScreen
import com.freshfastfood.feature.home.CustomerHomeViewModel
import com.freshfastfood.fragment.AddressFragment
import com.freshfastfood.fragment.CardFragment
import com.freshfastfood.fragment.CategoryFragment
import com.freshfastfood.fragment.HomeFragment
import com.freshfastfood.fragment.ItemListFragment
import com.freshfastfood.fragment.MyOrderFragment
import com.freshfastfood.fragment.OrderSumrryFragment
import com.freshfastfood.fragment.PopularFragment
import com.freshfastfood.fragment.SubCategoryFragment
import com.freshfastfood.model.User
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.CustPrograssbar
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles
import java.io.Serializable

/**
 * CHASQUI Clientes HomeActivity migrated to Kotlin + Jetpack Compose + Material 3 + MVVM,
 * preserving full compatibility facade for existing legacy fragments and DatabaseHelper.
 */
class HomeActivity : LocaleAwareActivity() {

    private val viewModel: CustomerHomeViewModel by viewModels()
    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private var user: User? = null
    private lateinit var bridgeSearchEditText: EditText
    private val fragmentContainerId: Int = View.generateViewId()

    companion object {
        const val EXTRA_OPEN = "open"
        const val OPEN_ADDRESS = "address"

        @JvmField
        var txt_countcard: TextView? = null

        @JvmField
        var homeActivity: HomeActivity? = null

        @JvmField
        var txtNoti: TextView? = null

        @JvmField
        var custPrograssbar: CustPrograssbar? = null

        @JvmStatic
        fun getInstance(): HomeActivity? = homeActivity

        @JvmStatic
        fun notificationCount(count: Int) {
            homeActivity?.viewModel?.updateNotificationCount(count)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        homeActivity = this
        custPrograssbar = CustPrograssbar()
        databaseHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)
        user = sessionManager.getUserDetails("")

        // Bridge TextViews so legacy DatabaseHelper / fragments stay synced with Compose badges
        bridgeSearchEditText = EditText(this)
        txtNoti = TextView(this)
        txt_countcard = TextView(this).apply {
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    val count = s?.toString()?.trim()?.toIntOrNull() ?: 0
                    viewModel.updateCartCount(count)
                }
            })
        }

        syncHeaderAndCart()
        loadHomeData()
        openFromIntent(intent)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackNavigation()
            }
        })

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                var showLogoutConfirmDialog by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(false)
                }

                if (showLogoutConfirmDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showLogoutConfirmDialog = false },
                        title = { androidx.compose.material3.Text("Cerrar sesión") },
                        text = {
                            androidx.compose.material3.Text(
                                "¿Deseas cerrar tu sesión? Se vaciará el carrito local actual."
                            )
                        },
                        confirmButton = {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    showLogoutConfirmDialog = false
                                    val token = sessionManager.getStringData(SessionManager.KEY_TOKEN)
                                    val usesNest = com.freshfastfood.core.network.ApiEnvironment.usesNestJs()
                                    if (usesNest && !token.isNullOrBlank()) {
                                        Thread {
                                            com.freshfastfood.core.network.AuthSessionCoordinator.executeLogout(
                                                usesNestJs = true,
                                                hasToken = true,
                                                remoteLogoutCall = {
                                                    val resp = com.freshfastfood.core.network.NestJsClientMobileService
                                                        .create(com.freshfastfood.retrofit.APIClient.baseUrl) { token }
                                                        .logout()
                                                        .execute()
                                                    resp.isSuccessful
                                                },
                                                clearLocalSession = { }
                                            )
                                        }.start()
                                    }
                                    com.freshfastfood.core.network.CheckoutIdempotencyStore.clear()
                                    sessionManager.logoutUser()
                                    databaseHelper.deleteCard()
                                    com.freshfastfood.core.network.AuthSessionCoordinator.resetOnNewSession()
                                    startActivity(
                                        Intent(this@HomeActivity, LoginActivity::class.java)
                                            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    )
                                    finish()
                                }
                            ) {
                                androidx.compose.material3.Text("Sí, cerrar sesión", color = com.freshfastfood.ui.theme.ChasquiColors.Danger)
                            }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showLogoutConfirmDialog = false }) {
                                androidx.compose.material3.Text("Cancelar")
                            }
                        }
                    )
                }

                androidx.compose.runtime.LaunchedEffect(state.sessionExpired) {
                    if (!state.sessionExpired) return@LaunchedEffect
                    sessionManager.logoutUser()
                    android.widget.Toast.makeText(
                        this@HomeActivity,
                        "Tu sesión expiró o fue revocada. Inicia sesión nuevamente.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    startActivity(
                        Intent(this@HomeActivity, LoginActivity::class.java)
                            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    finish()
                }

                CustomerHomeScreen(
                    state = state,
                    fragmentContainerId = fragmentContainerId,
                    onSearchQueryChange = { q ->
                        viewModel.onSearchQueryChange(q)
                        if (q.trim().isEmpty() && state.isShowingSubFragment) {
                            returnToHomeRoot()
                        }
                    },
                    onSearchSubmit = {
                        val query = viewModel.uiState.value.searchQuery.trim()
                        if (query.isNotEmpty()) {
                            val args = Bundle().apply {
                                putInt("id", 0)
                                putString("search", query)
                            }
                            val fragment = ItemListFragment().apply { arguments = args }
                            callFragment(fragment)
                        }
                    },
                    onRefreshHome = { loadHomeData() },
                    onOpenHomeRoot = { returnToHomeRoot() },
                    onOpenCart = {
                        viewModel.setTitle(getString(R.string.nav_mycart))
                        viewModel.setIconsVisibility(showNoti = false, showCart = true)
                        callFragment(CardFragment())
                    },
                    onOpenNotifications = {
                        startActivity(Intent(this@HomeActivity, NotificationActivity::class.java))
                    },
                    onOpenProfile = {
                        if (sessionManager.isClientLoggedIn()) {
                            startActivity(Intent(this@HomeActivity, ProfileActivity::class.java))
                        } else {
                            startActivity(Intent(this@HomeActivity, LoginActivity::class.java))
                        }
                    },
                    onOpenMyOrders = {
                        if (sessionManager.getBooleanData(SessionManager.login)) {
                            serchviewHide()
                            callFragment(MyOrderFragment())
                        } else {
                            startActivity(Intent(this@HomeActivity, LoginActivity::class.java))
                        }
                    },
                    onOpenAddresses = {
                        if (sessionManager.getBooleanData(SessionManager.login)) {
                            serchviewHide()
                            Utiles.isSelect = false
                            callFragment(AddressFragment())
                        } else {
                            startActivity(Intent(this@HomeActivity, LoginActivity::class.java))
                        }
                    },
                    onOpenFeedback = {
                        if (sessionManager.getBooleanData(SessionManager.login)) {
                            startActivity(Intent(this@HomeActivity, FeedBackActivity::class.java))
                        } else {
                            startActivity(Intent(this@HomeActivity, LoginActivity::class.java))
                        }
                    },
                    onOpenContact = {
                        startActivity(Intent(this@HomeActivity, ContectusActivity::class.java))
                    },
                    onShareApp = { shareApp() },
                    onOpenAbout = {
                        startActivity(Intent(this@HomeActivity, AboutsActivity::class.java))
                    },
                    onOpenPrivacy = {
                        startActivity(Intent(this@HomeActivity, PrivecyPolicyActivity::class.java))
                    },
                    onOpenTerms = {
                        startActivity(Intent(this@HomeActivity, TramsAndConditionActivity::class.java))
                    },
                    onLogoutOrLogin = {
                        if (sessionManager.getBooleanData(SessionManager.login)) {
                            showLogoutConfirmDialog = true
                        } else {
                            startActivity(
                                Intent(this@HomeActivity, LoginActivity::class.java)
                                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            )
                            finish()
                        }
                    },
                    onViewAllCategories = {
                        val fragment = CategoryFragment().apply {
                            arguments = Bundle().apply {
                                putSerializable("arraylist", ArrayList(state.categories) as Serializable)
                            }
                        }
                        callFragment(fragment)
                    },
                    onCategoryClick = { cat ->
                        showMenu()
                        val catId = cat.id?.toIntOrNull() ?: 0
                        val fragment = SubCategoryFragment().apply {
                            arguments = Bundle().apply {
                                putInt("id", catId)
                                putString("titel", cat.catname.orEmpty())
                            }
                        }
                        callFragment(fragment)
                    },
                    onViewAllPopular = {
                        callFragment(PopularFragment())
                    },
                    onProductClick = { product ->
                        startActivity(
                            Intent(this@HomeActivity, ItemDetailsActivity::class.java)
                                .putExtra("MyClass", product)
                                .putParcelableArrayListExtra("MyList", product.price ?: ArrayList())
                        )
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        homeActivity = this
        syncHeaderAndCart()
        if (SessionManager.iscart) {
            SessionManager.iscart = false
            callFragment(CardFragment())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openFromIntent(intent)
    }

    private fun syncHeaderAndCart() {
        user = sessionManager.getUserDetails("")
        val u = user
        val name = u?.name.orEmpty().ifBlank { "Invitado" }
        viewModel.syncUserHeader(
            name = name,
            email = u?.email.orEmpty(),
            mobile = u?.mobile.orEmpty(),
            isLoggedIn = sessionManager.getBooleanData(SessionManager.login),
            currency = sessionManager.getStringData(SessionManager.currncy).orEmpty().ifBlank { "$" },
            greetingTitle = getString(R.string.hello_user, name)
        )
        runCatching {
            val cursor = databaseHelper.allData
            val count = cursor?.count ?: 0
            cursor?.close()
            viewModel.updateCartCount(count)
        }
    }

    private fun loadHomeData() {
        val uid = SessionManager.uidForApi(user) ?: "00"
        viewModel.loadHome(uid) { home ->
            val data = home.resultHome ?: return@loadHome
            val main = data.mainData
            if (main != null && main.maintaince == 1) {
                databaseHelper.deleteCard()
                return@loadHome
            }
            val currencySymbol = main?.currency?.takeIf { it.isNotBlank() } ?: home.currency ?: "$"
            sessionManager.setStringData(SessionManager.currncy, currencySymbol)
            if (main != null) {
                sessionManager.setStringData(SessionManager.privacy, main.privacyPolicy ?: "")
                sessionManager.setStringData(SessionManager.aboutUs, main.aboutUs ?: "")
                sessionManager.setStringData(SessionManager.contactUs, main.contactUs ?: "")
                sessionManager.setStringData(SessionManager.tremcodition, main.terms ?: "")
                sessionManager.setIntData(SessionManager.oMin, main.getoMin())
                sessionManager.setStringData(SessionManager.razKey, main.razKey ?: "")
                sessionManager.setStringData(SessionManager.tax, main.tax ?: "0")
            }
            Utiles.productItems = data.productItems ?: ArrayList()
        }
    }

    private fun openFromIntent(intent: Intent?) {
        if (intent == null || OPEN_ADDRESS != intent.getStringExtra(EXTRA_OPEN)) return
        intent.removeExtra(EXTRA_OPEN)
        if (!sessionManager.getBooleanData(SessionManager.login)) {
            startActivity(Intent(this, LoginActivity::class.java))
            return
        }
        serchviewHide()
        Utiles.isSelect = false
        callFragment(AddressFragment())
    }

    private fun returnToHomeRoot() {
        while (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStackImmediate()
        }
        viewModel.setShowingSubFragment(false)
        viewModel.setSearchVisible(true)
        viewModel.setIconsVisibility(showNoti = true, showCart = true)
        viewModel.onSearchQueryChange("")
        titleChange()
    }

    private fun handleBackNavigation() {
        if (!viewModel.uiState.value.isShowingSubFragment) {
            finish()
            return
        }
        val current = supportFragmentManager.findFragmentById(fragmentContainerId)
        if (current is OrderSumrryFragment && OrderSumrryFragment.isorder) {
            OrderSumrryFragment.isorder = false
            returnToHomeRoot()
            return
        }
        if (current is MyOrderFragment) {
            returnToHomeRoot()
            return
        }
        if (supportFragmentManager.backStackEntryCount > 1) {
            supportFragmentManager.popBackStack()
        } else {
            returnToHomeRoot()
        }
    }

    // --- Compatibility facade for legacy Fragments ---

    fun callFragment(fragmentClass: Fragment?) {
        if (fragmentClass == null) return
        if (fragmentClass is HomeFragment) {
            returnToHomeRoot()
            return
        }
        viewModel.setShowingSubFragment(true)
        supportFragmentManager.beginTransaction()
            .replace(fragmentContainerId, fragmentClass)
            .addToBackStack("adds")
            .commitAllowingStateLoss()
    }

    fun showMenu() {
        viewModel.setIconsVisibility(showNoti = false, showCart = true)
    }

    fun setdata() {
        viewModel.setIconsVisibility(showNoti = true, showCart = true)
    }

    fun setFrameMargin(@Suppress("UNUSED_PARAMETER") top: Int) {
        // Handled natively by Compose Scaffold innerPadding
    }

    fun setTxtWallet(wallet: String?) {
        viewModel.setWallet(wallet ?: "0")
    }

    fun passThisEditText(): EditText = bridgeSearchEditText

    fun hideActionbar() {
        viewModel.setActionBarVisible(false)
        viewModel.setSearchVisible(false)
    }

    fun serchviewHide() {
        viewModel.setSearchVisible(false)
    }

    fun serchviewShow() {
        viewModel.setSearchVisible(true)
    }

    fun titleChange(s: String?) {
        viewModel.setTitle(s.orEmpty())
    }

    fun titleChange() {
        val name = user?.name.orEmpty().ifBlank { "Invitado" }
        viewModel.setTitle(getString(R.string.hello_user, name))
    }

    private fun shareApp() {
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                val msg = "\n${getString(R.string.share_message)}\n\nhttps://play.google.com/store/apps/details?id=${applicationContext.packageName}\n\n"
                putExtra(Intent.EXTRA_TEXT, msg)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_chooser)))
        }
    }
}
