package com.freshfastfood.feature.home

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentContainerView
import com.freshfastfood.R
import com.freshfastfood.model.CatItem
import com.freshfastfood.model.ProductItem
import com.freshfastfood.ui.components.ChasquiAppBadge
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.utils.DisplayText
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
    state: CustomerHomeUiState,
    fragmentContainerId: Int,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onRefreshHome: () -> Unit,
    onOpenHomeRoot: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenMyOrders: () -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenContact: () -> Unit,
    onShareApp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onLogoutOrLogin: () -> Unit,
    onViewAllCategories: () -> Unit,
    onCategoryClick: (CatItem) -> Unit,
    onViewAllPopular: () -> Unit,
    onProductClick: (ProductItem) -> Unit
) {
    ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    fun closeAndRun(action: () -> Unit) {
        scope.launch { drawerState.close() }
        action()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = state.showActionBar,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = ChasquiColors.Surface) {
                // CHASQUI Drawer Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(ChasquiColors.BrandPrimary, ChasquiColors.BrandAction)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = state.userName.firstOrNull()?.uppercase() ?: "C",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ChasquiColors.BrandPrimary
                                )
                            }
                        }
                        Text(
                            text = state.userName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        if (state.userEmail.isNotBlank()) {
                            Text(
                                text = state.userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        if (state.userMobile.isNotBlank()) {
                            Text(
                                text = state.userMobile,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        if (state.isLoggedIn) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "Saldo: ${formatCop(state.currencySymbol, state.walletRaw)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    item {
                        DrawerItem("Inicio", Icons.Filled.Home, !state.isShowingSubFragment) {
                            closeAndRun(onOpenHomeRoot)
                        }
                        DrawerItem("Mi perfil", Icons.Filled.Person, false) {
                            closeAndRun(onOpenProfile)
                        }
                        DrawerItem("Mis pedidos", Icons.Filled.List, false) {
                            closeAndRun(onOpenMyOrders)
                        }
                        DrawerItem("Mis direcciones", Icons.Filled.LocationOn, false) {
                            closeAndRun(onOpenAddresses)
                        }
                        DrawerItem("Notificaciones", Icons.Filled.Notifications, false) {
                            closeAndRun(onOpenNotifications)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ChasquiColors.Border)
                        DrawerItem("Comentarios", Icons.Filled.Star, false) {
                            closeAndRun(onOpenFeedback)
                        }
                        DrawerItem("Contáctanos", Icons.Filled.Email, false) {
                            closeAndRun(onOpenContact)
                        }
                        DrawerItem("Compartir app", Icons.Filled.Share, false) {
                            closeAndRun(onShareApp)
                        }
                        DrawerItem("Acerca de", Icons.Filled.Info, false) {
                            closeAndRun(onOpenAbout)
                        }
                        DrawerItem("Política de privacidad", Icons.Filled.Info, false) {
                            closeAndRun(onOpenPrivacy)
                        }
                        DrawerItem("Términos y condiciones", Icons.Filled.Info, false) {
                            closeAndRun(onOpenTerms)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ChasquiColors.Border)
                        DrawerItem(
                            label = if (state.isLoggedIn) stringResource(id = R.string.nav_logout) else stringResource(id = R.string.login),
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            selected = false
                        ) {
                            closeAndRun(onLogoutOrLogin)
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = ChasquiColors.Background,
            topBar = {
                if (state.showActionBar) {
                    Column(modifier = Modifier.background(ChasquiColors.BrandPrimary)) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = state.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = "Menú",
                                        tint = Color.White
                                    )
                                }
                            },
                            actions = {
                                if (state.showNotificationsIcon) {
                                    IconButton(onClick = onOpenNotifications) {
                                        BadgedBox(
                                            badge = {
                                                if (state.unreadNotifications > 0) {
                                                    Badge(containerColor = ChasquiColors.Warning) {
                                                        Text(state.unreadNotifications.toString(), color = Color.White)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Notifications,
                                                contentDescription = "Notificaciones",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                                if (state.showCartIcon) {
                                    IconButton(onClick = onOpenCart) {
                                        BadgedBox(
                                            badge = {
                                                if (state.cartCount > 0) {
                                                    Badge(containerColor = ChasquiColors.Success) {
                                                        Text(state.cartCount.toString(), color = Color.White)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ShoppingCart,
                                                contentDescription = "Carrito",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ChasquiColors.BrandPrimary,
                                titleContentColor = Color.White
                            )
                        )

                        if (state.showSearchBar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = {
                                        Text(
                                            text = "Buscar productos o aliados…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ChasquiColors.TextSecondary
                                        )
                                    },
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = ChasquiColors.BrandPrimary
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            focusManager.clearFocus()
                                            onSearchSubmit()
                                        }
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = ChasquiColors.BrandAction,
                                        unfocusedBorderColor = Color.Transparent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ChasquiColors.Background)
                    .padding(innerPadding)
            ) {
                // Legacy fragment container stays attached for seamless coexistence with sub-flows
                AndroidView(
                    factory = { ctx ->
                        FragmentContainerView(ctx).apply {
                            id = fragmentContainerId
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { container ->
                        container.visibility = if (state.isShowingSubFragment) View.VISIBLE else View.GONE
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (!state.isShowingSubFragment) {
                    CustomerHomeFeed(
                        state = state,
                        formatSectionTitle = { raw -> DisplayText.homeSection(context, raw) },
                        onRefresh = onRefreshHome,
                        onViewAllCategories = onViewAllCategories,
                        onCategoryClick = onCategoryClick,
                        onViewAllPopular = onViewAllPopular,
                        onProductClick = onProductClick
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.bodyLarge) },
        icon = { Icon(icon, contentDescription = null) },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = ChasquiColors.BrandSoft,
            selectedIconColor = ChasquiColors.BrandPrimary,
            selectedTextColor = ChasquiColors.BrandPrimary
        )
    )
}

@Composable
private fun CustomerHomeFeed(
    state: CustomerHomeUiState,
    formatSectionTitle: (String?) -> String,
    onRefresh: () -> Unit,
    onViewAllCategories: () -> Unit,
    onCategoryClick: (CatItem) -> Unit,
    onViewAllPopular: () -> Unit,
    onProductClick: (ProductItem) -> Unit
) {
    if (state.isMaintenanceMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ChasquiCard {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = null,
                        tint = ChasquiColors.BrandPrimary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Servicio en mantenimiento",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Estamos mejorando la plataforma. Intenta nuevamente en unos minutos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    if (state.isLoading && state.categories.isEmpty() && state.products.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ChasquiColors.BrandAction)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!state.errorMessage.isNullOrBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChasquiErrorBanner(message = state.errorMessage)
                    ChasquiSecondaryButton(
                        text = stringResource(id = R.string.chasqui_retry),
                        onClick = onRefresh
                    )
                }
            }
        }

        // Welcome brand pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_client))
                Text(
                    text = stringResource(id = R.string.chasqui_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    color = ChasquiColors.TextSecondary
                )
            }
        }

        // Categories section (3-column rows)
        if (state.categories.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Categorías",
                    actionLabel = "Ver todas",
                    onAction = onViewAllCategories
                )
            }
            val chunked = state.categories.chunked(3)
            items(chunked) { rowCats ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowCats.forEach { cat ->
                        CategoryCard(
                            category = cat,
                            onClick = { onCategoryClick(cat) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowCats.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Popular products section
        if (state.products.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Productos destacados",
                    actionLabel = "Ver todos",
                    onAction = onViewAllPopular
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.products) { product ->
                        ProductCard(
                            product = product,
                            currencySymbol = state.currencySymbol,
                            onClick = { onProductClick(product) }
                        )
                    }
                }
            }
        }

        // Dynamic sections (allies / featured catalogs)
        state.dynamicSections.forEach { section ->
            val itemsList = section.dynamicItems.orEmpty()
            if (itemsList.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = formatSectionTitle(section.title),
                        actionLabel = null,
                        onAction = null
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(itemsList) { product ->
                            ProductCard(
                                product = product,
                                currencySymbol = state.currencySymbol,
                                onClick = { onProductClick(product) }
                            )
                        }
                    }
                }
            }
        }

        if (!state.isLoading && state.errorMessage == null && state.categories.isEmpty() && state.products.isEmpty()) {
            item {
                ChasquiCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "No hay categorías ni productos disponibles en este momento.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ChasquiColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        ChasquiSecondaryButton(
                            text = stringResource(id = R.string.chasqui_retry),
                            onClick = onRefresh
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = ChasquiColors.TextPrimary
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ChasquiColors.BrandAction
                )
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: CatItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = category.catname.orEmpty().ifBlank { "Categoría" }
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ChasquiColors.Surface,
        border = BorderStroke(1.dp, ChasquiColors.Border),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Clean monogram badge when image is unavailable — avoids noisy placeholders
            Surface(
                shape = CircleShape,
                color = ChasquiColors.BrandSoft,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = name.firstOrNull()?.uppercase() ?: "C",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary
                    )
                }
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ChasquiColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: ProductItem,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val firstPrice = product.price?.firstOrNull()
    val priceFormatted = formatCop(currencySymbol, firstPrice?.productPrice)
    val unitLabel = firstPrice?.productType.orEmpty()

    Surface(
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ChasquiColors.Surface,
        border = BorderStroke(1.dp, ChasquiColors.Border),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (product.getmDiscount() > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ChasquiColors.Success
                    ) {
                        Text(
                            text = "-${product.getmDiscount()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(18.dp))
                }
                if (!product.sellerName.isNullOrBlank()) {
                    Text(
                        text = product.sellerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChasquiColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = product.productName.orEmpty(),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = ChasquiColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (unitLabel.isNotBlank()) {
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ChasquiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = priceFormatted,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ChasquiColors.BrandPrimary
            )
        }
    }
}

private fun formatCop(currencySymbol: String, raw: String?): String {
    val clean = raw?.trim().orEmpty()
    val number = clean.replace(",", "").toDoubleOrNull()
    val prefix = currencySymbol.ifBlank { "$" }
    if (number == null) return "$prefix${clean.ifBlank { "0" }}"
    val fmt = rememberNumberFormat(number)
    return "$prefix$fmt"
}

private fun rememberNumberFormat(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("es", "CO"))
    nf.maximumFractionDigits = if (value % 1.0 == 0.0) 0 else 2
    return nf.format(value)
}
