package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.EditProductDialog
import com.example.ui.components.ImportExcelDialog
import com.example.ui.components.ReceiptDialog
import com.example.ui.screens.CartScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductListScreen
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: PosViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cartLines by viewModel.cartLines.collectAsStateWithLifecycle()
    val selectedPaymentMethod by viewModel.selectedPaymentMethod.collectAsStateWithLifecycle()
    val amountPaidInput by viewModel.amountPaidInput.collectAsStateWithLifecycle()
    val completedReceipt by viewModel.completedReceipt.collectAsStateWithLifecycle()
    val receipts by viewModel.receipts.collectAsStateWithLifecycle()
    val totalRevenue by viewModel.totalRevenue.collectAsStateWithLifecycle()
    val selectedReceiptForDetail by viewModel.selectedReceiptForDetail.collectAsStateWithLifecycle()

    // Dialog states
    val showEditDialog by viewModel.showEditDialog.collectAsStateWithLifecycle()
    val editingProduct by viewModel.editingProduct.collectAsStateWithLifecycle()
    val showImportDialog by viewModel.showImportDialog.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val importErrorMessage by viewModel.importErrorMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_fanafody_logo),
                            contentDescription = "Logo Fanafody+",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Fanafody+",
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            val totalCartItems = cartLines.sumOf { it.quantity }
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                // Onglet 1: Caisse (POS - Ajout simple de produits)
                NavigationBarItem(
                    selected = currentTab == PosTab.POS,
                    onClick = { viewModel.setTab(PosTab.POS) },
                    icon = {
                        Icon(Icons.Default.PointOfSale, contentDescription = "Caisse")
                    },
                    label = { Text("Caisse") },
                    modifier = Modifier.testTag("nav_pos")
                )

                // Onglet 2: Produits (Catalogue, Prix, Stock)
                NavigationBarItem(
                    selected = currentTab == PosTab.PRODUCTS,
                    onClick = { viewModel.setTab(PosTab.PRODUCTS) },
                    icon = { Icon(Icons.Default.Inventory, contentDescription = "Catalogue") },
                    label = { Text("Catalogue") },
                    modifier = Modifier.testTag("nav_products")
                )

                // Onglet 3: Historique (Reçus)
                NavigationBarItem(
                    selected = currentTab == PosTab.HISTORY,
                    onClick = { viewModel.setTab(PosTab.HISTORY) },
                    icon = { Icon(Icons.Default.History, contentDescription = "Reçus") },
                    label = { Text("Reçus") },
                    modifier = Modifier.testTag("nav_history")
                )

                // Onglet 4: Panier (Produits ajoutés, Espèces / À crédit, Validation de vente)
                NavigationBarItem(
                    selected = currentTab == PosTab.CART,
                    onClick = { viewModel.setTab(PosTab.CART) },
                    icon = {
                        if (totalCartItems > 0) {
                            BadgedBox(
                                badge = {
                                    Badge { Text("$totalCartItems") }
                                }
                            ) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Panier")
                            }
                        } else {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Panier")
                        }
                    },
                    label = { Text("Panier") },
                    modifier = Modifier.testTag("nav_cart")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                PosTab.POS -> {
                    PosScreen(
                        products = products,
                        searchQuery = searchQuery,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        cartLines = cartLines,
                        onAddToCart = viewModel::addToCart,
                        onNavigateToCart = { viewModel.setTab(PosTab.CART) }
                    )
                }

                PosTab.PRODUCTS -> {
                    ProductListScreen(
                        products = products,
                        searchQuery = searchQuery,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onAddNewProduct = viewModel::openNewProductDialog,
                        onEditProduct = viewModel::openEditProductDialog,
                        onZeroStock = { product ->
                            viewModel.updateProductStock(product.id, 0)
                        },
                        onOpenImportExcel = viewModel::openImportDialog
                    )
                }

                PosTab.HISTORY -> {
                    HistoryScreen(
                        receipts = receipts,
                        totalRevenue = totalRevenue,
                        onReceiptSelected = viewModel::viewReceiptDetail
                    )
                }

                PosTab.CART -> {
                    CartScreen(
                        cartLines = cartLines,
                        onUpdateCartLineTier = viewModel::updateCartLineTier,
                        onUpdateCartLineQuantity = viewModel::updateCartLineQuantity,
                        onRemoveCartLine = viewModel::removeCartLine,
                        onClearCart = viewModel::clearCart,
                        selectedPaymentMethod = selectedPaymentMethod,
                        onSelectPaymentMethod = viewModel::setPaymentMethod,
                        amountPaidInput = amountPaidInput,
                        onAmountPaidChange = viewModel::setAmountPaidInput,
                        onCompleteSale = viewModel::completeSale,
                        onNavigateToPos = { viewModel.setTab(PosTab.POS) }
                    )
                }
            }
        }
    }

    // Modal du reçu après validation de vente
    completedReceipt?.let { receipt ->
        ReceiptDialog(
            receiptWithItems = receipt,
            onDismiss = viewModel::dismissCompletedReceipt,
            onStartNewSale = {
                viewModel.dismissCompletedReceipt()
                viewModel.setTab(PosTab.POS)
            }
        )
    }

    // Modal du reçu sélectionné dans l'historique
    selectedReceiptForDetail?.let { receipt ->
        ReceiptDialog(
            receiptWithItems = receipt,
            onDismiss = viewModel::closeReceiptDetail
        )
    }

    // Modal d'édition / création de produit (Prix 1, Prix 2, Prix 3 et Stock modifiables)
    if (showEditDialog && editingProduct != null) {
        EditProductDialog(
            product = editingProduct!!,
            onDismiss = viewModel::closeEditDialog,
            onSave = { libele, quantite, p1, p2, p3 ->
                viewModel.saveProduct(libele, quantite, p1, p2, p3)
            },
            onDelete = if (editingProduct!!.id != 0L) {
                { viewModel.deleteProduct(editingProduct!!) }
            } else null
        )
    }

    // Modal d'importation Excel / CSV
    if (showImportDialog) {
        ImportExcelDialog(
            onDismiss = viewModel::closeImportDialog,
            onParseText = viewModel::parsePastedText,
            onParseFileUri = viewModel::parseFileUri,
            onConfirmImport = viewModel::confirmImport,
            previewProducts = importPreview,
            errorMessage = importErrorMessage
        )
    }
}
