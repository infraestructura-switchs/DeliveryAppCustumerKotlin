package com.freshfastfood.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import com.freshfastfood.model.CatItem
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.launch

class CategoryFragment : Fragment() {

    companion object {
        @JvmStatic
        fun newInstance(param1: String?, param2: String?): CategoryFragment = CategoryFragment()
    }

    private lateinit var sessionManager: SessionManager
    private val repo = RemoteCustomerFragmentsRepository()

    private var loading by mutableStateOf(false)
    private var categories by mutableStateOf<List<CatItem>>(emptyList())
    private var errorMsg by mutableStateOf<String?>(null)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        sessionManager = SessionManager(requireContext())
        HomeActivity.getInstance()?.setFrameMargin(60)
        loadCategories()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    if (loading && categories.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ChasquiColors.BrandAction)
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (!errorMsg.isNullOrBlank()) {
                                Box(modifier = Modifier.padding(16.dp)) {
                                    ChasquiErrorBanner(message = errorMsg!!)
                                }
                            }
                            if (categories.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                    ChasquiCard {
                                        Text(
                                            text = "No hay categorías disponibles.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = ChasquiColors.TextSecondary
                                        )
                                    }
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    contentPadding = PaddingValues(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(categories, key = { it.id ?: it.catname.orEmpty() }) { cat ->
                                        ChasquiCard(
                                            modifier = Modifier.clickable {
                                                HomeActivity.homeActivity?.showMenu()
                                                val sub = SubCategoryFragment().apply {
                                                    arguments = Bundle().apply {
                                                        putInt("id", cat.id?.toIntOrNull() ?: 0)
                                                        putString("titel", cat.catname.orEmpty())
                                                    }
                                                }
                                                HomeActivity.getInstance()?.callFragment(sub)
                                            }
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = cat.catname.orEmpty(),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = ChasquiColors.TextPrimary,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2
                                                )
                                                if (!cat.count.isNullOrBlank()) {
                                                    Text(
                                                        text = "${cat.count} items",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ChasquiColors.BrandPrimary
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
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewShow()
        HomeActivity.getInstance()?.setFrameMargin(60)
    }

    private fun loadCategories() {
        val uid = sessionManager.uidForApi() ?: "00"
        loading = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.fetchCategories(uid)) {
                is AppResult.Success -> {
                    loading = false
                    categories = res.data
                }
                is AppResult.Error -> {
                    loading = false
                    errorMsg = res.message
                }
            }
        }
    }
}
