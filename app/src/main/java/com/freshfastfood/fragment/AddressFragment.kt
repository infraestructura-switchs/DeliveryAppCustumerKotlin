package com.freshfastfood.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.freshfastfood.R
import com.freshfastfood.activity.AddressActivity
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import com.freshfastfood.model.Address
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.AddressTypes
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles
import kotlinx.coroutines.launch

class AddressFragment : Fragment() {

    companion object {
        @JvmStatic
        fun newInstance(): AddressFragment = AddressFragment()
    }

    private lateinit var sessionManager: SessionManager
    private val repo = RemoteCustomerFragmentsRepository()

    private var loading by mutableStateOf(false)
    private var addresses by mutableStateOf<List<Address>>(emptyList())
    private var errorMsg by mutableStateOf<String?>(null)
    private var selectedIndex by mutableIntStateOf(-1)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        sessionManager = SessionManager(requireContext())
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    AddressListScreen(
                        loading = loading,
                        addresses = addresses,
                        errorMsg = errorMsg,
                        isSelectMode = Utiles.isSelect,
                        selectedIndex = selectedIndex,
                        onSelect = { idx, addr ->
                            selectedIndex = idx
                            Utiles.seletAddress = idx
                            sessionManager.setAddress(SessionManager.address1, addr)
                            requireActivity().supportFragmentManager.popBackStack()
                        },
                        onEdit = { addr ->
                            startActivity(Intent(requireContext(), AddressActivity::class.java).putExtra("MyClass", addr))
                        },
                        onDelete = { addr -> deleteAddress(addr) },
                        onAddAddress = {
                            Utiles.isRef = false
                            startActivity(Intent(requireContext(), AddressActivity::class.java))
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewHide()
        HomeActivity.getInstance()?.setFrameMargin(0)
        Utiles.isRef = false
        loadAddresses()
    }

    private fun resolveUid(): String? =
        sessionManager.uidForApi() ?: SessionManager.uidForApi(sessionManager.getUserDetails(""))

    private fun loadAddresses() {
        val uid = resolveUid()
        if (uid.isNullOrBlank()) {
            addresses = emptyList()
            errorMsg = getString(R.string.address_not_found)
            return
        }
        loading = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.fetchAddresses(uid)) {
                is AppResult.Success -> {
                    loading = false
                    val data = res.data
                    if ("true".equals(data.result, ignoreCase = true) && !data.resultData.isNullOrEmpty()) {
                        addresses = data.resultData
                    } else {
                        addresses = emptyList()
                        errorMsg = data.responseMsg?.takeIf { it.isNotBlank() } ?: getString(R.string.address_not_found)
                    }
                }
                is AppResult.Error -> {
                    loading = false
                    errorMsg = res.message
                }
            }
        }
    }

    private fun deleteAddress(addr: Address) {
        val uid = resolveUid() ?: return
        val aid = addr.id ?: return
        loading = true
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.deleteAddress(uid, aid)) {
                is AppResult.Success -> {
                    loading = false
                    Toast.makeText(requireContext(), res.data.responseMsg ?: "Dirección eliminada.", Toast.LENGTH_SHORT).show()
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        addresses = addresses.filterNot { it.id == aid }
                    }
                }
                is AppResult.Error -> {
                    loading = false
                    Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
private fun AddressListScreen(
    loading: Boolean,
    addresses: List<Address>,
    errorMsg: String?,
    isSelectMode: Boolean,
    selectedIndex: Int,
    onSelect: (Int, Address) -> Unit,
    onEdit: (Address) -> Unit,
    onDelete: (Address) -> Unit,
    onAddAddress: () -> Unit
) {
    val context = LocalContext.current
    var pendingDeleteAddress by androidx.compose.runtime.remember { mutableStateOf<Address?>(null) }

    pendingDeleteAddress?.let { addrToDelete ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDeleteAddress = null },
            title = { Text("Eliminar dirección") },
            text = { Text("¿Seguro que deseas eliminar esta dirección guardada?") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        pendingDeleteAddress = null
                        onDelete(addrToDelete)
                    }
                ) {
                    Text("Sí, eliminar", color = ChasquiColors.Danger)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingDeleteAddress = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (loading && addresses.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ChasquiColors.BrandAction)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!errorMsg.isNullOrBlank() && addresses.isEmpty()) {
                    item { ChasquiErrorBanner(message = errorMsg) }
                }
                if (addresses.isEmpty() && errorMsg.isNullOrBlank()) {
                    item {
                        ChasquiCard {
                            Text(
                                text = "No tienes direcciones guardadas.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ChasquiColors.TextSecondary
                            )
                        }
                    }
                }
                itemsIndexed(addresses, key = { idx, item -> item.id ?: idx.toString() }) { idx, addr ->
                    ChasquiCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { m -> if (isSelectMode) m.clickable { onSelect(idx, addr) } else m },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isSelectMode) {
                                RadioButton(
                                    selected = selectedIndex == idx,
                                    onClick = { onSelect(idx, addr) }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = AddressTypes.label(context, addr.type),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChasquiColors.BrandPrimary
                                )
                                Text(
                                    text = addr.displayLine(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChasquiColors.TextPrimary
                                )
                            }
                            IconButton(onClick = { onEdit(addr) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Editar", tint = ChasquiColors.BrandAction)
                            }
                            IconButton(onClick = { pendingDeleteAddress = addr }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = ChasquiColors.Danger)
                            }
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            ChasquiPrimaryButton(
                text = "Agregar dirección",
                onClick = onAddAddress
            )
        }
    }
}
