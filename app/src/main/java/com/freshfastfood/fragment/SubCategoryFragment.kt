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
import com.freshfastfood.R
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import com.freshfastfood.model.SubcatItem
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.launch

class SubCategoryFragment : Fragment() {

    companion object {
        @JvmStatic
        fun newInstance(param1: String?, param2: String?): SubCategoryFragment = SubCategoryFragment()
    }

    private lateinit var sessionManager: SessionManager
    private val repo = RemoteCustomerFragmentsRepository()

    private var cid: Int = 0
    private var titleText: String = ""
    private var loading by mutableStateOf(false)
    private var subCategories by mutableStateOf<List<SubcatItem>>(emptyList())
    private var errorMsg by mutableStateOf<String?>(null)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        sessionManager = SessionManager(requireContext())
        cid = arguments?.getInt("id") ?: 0
        titleText = arguments?.getString("titel").orEmpty()
        HomeActivity.getInstance()?.setFrameMargin(60)
        loadSubCategories()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (titleText.isNotBlank()) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = ChasquiColors.BrandPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                        if (!errorMsg.isNullOrBlank()) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                ChasquiErrorBanner(message = errorMsg!!)
                            }
                        }
                        if (loading && subCategories.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ChasquiColors.BrandAction)
                            }
                        } else if (subCategories.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                ChasquiCard {
                                    Text(
                                        text = "No hay subcategorías disponibles.",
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
                                items(subCategories, key = { it.id ?: it.name.orEmpty() }) { sub ->
                                    ChasquiCard(
                                        modifier = Modifier.clickable {
                                            HomeActivity.homeActivity?.showMenu()
                                            val itemFrag = ItemListFragment().apply {
                                                arguments = Bundle().apply {
                                                    putInt("cid", sub.catId?.toIntOrNull() ?: cid)
                                                    putInt("scid", sub.id?.toIntOrNull() ?: 0)
                                                }
                                            }
                                            HomeActivity.getInstance()?.callFragment(itemFrag)
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = sub.name.orEmpty(),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = ChasquiColors.TextPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2
                                            )
                                            if (!sub.count.isNullOrBlank()) {
                                                Text(
                                                    text = "${sub.count} productos",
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

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewShow()
        HomeActivity.getInstance()?.setFrameMargin(60)
        val user = sessionManager.getUserDetails("")
        if (user != null) {
            HomeActivity.getInstance()?.titleChange(getString(R.string.hello_user, user.name.orEmpty()))
        }
    }

    private fun loadSubCategories() {
        loading = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.fetchSubCategories(cid)) {
                is AppResult.Success -> {
                    loading = false
                    subCategories = res.data
                }
                is AppResult.Error -> {
                    loading = false
                    errorMsg = res.message
                }
            }
        }
    }
}
