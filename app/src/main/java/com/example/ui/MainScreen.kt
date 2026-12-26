package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.EditProductDialog
import com.example.ui.components.ImportExcelDialog
import com.example.ui.components.ReceiptDialog
import com.example.ui.screens.CartScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductListScreen
import com.example.ui.theme.AppWindowSize
import com.example.ui.theme.windowSizeFromWidth
import kotlinx.coroutines.flow.collectLatest

@Composable
fun MainScreen(viewModel: PosViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cartLines by viewModel.cartLines.collectAsStateWithLifecycle()
    val selectedPaymentMethod by viewModel.selectedPaymentMethod.collectAsStateWithLifecycle()
    val amountPaidInput by viewModel.amountPaidInput.collectAsStateWithLifecycle()
    val customerName by viewModel.customerName.collectAsStateWithLifecycle()
    val customerFileNumber by viewModel.customerFileNumber.collectAsStateWithLifecycle()
    val customerPhone by viewModel.customerPhone.collectAsStateWithLifecycle()
    val completedReceipt by viewModel.completedReceipt.collectAsStateWithLifecycle()
    val receipts by viewModel.receipts.collectAsStateWithLifecycle()
    val totalRevenue by viewModel.totalRevenue.collectAsStateWithLifecycle()
    val selectedReceiptForDetail by viewModel.selectedReceiptForDetail.collectAsStateWithLifecycle()

    // Pagination & Filtres
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val hasMoreProducts by viewModel.hasMoreProducts.collectAsStateWithLifecycle()
    val totalProductsCount by viewModel.totalProductsCount.collectAsStateWithLifecycle()
    val historyDateFilter by viewModel.historyDateFilter.collectAsStateWithLifecycle()
    val customDateRange by viewModel.customDateRange.collectAsStateWithLifecycle()

    // Dialog states
    val showEditDialog by viewModel.showEditDialog.collectAsStateWithLifecycle()
    val editingProduct by viewModel.editingProduct.collectAsStateWithLifecycle()
    val showImportDialog by viewModel.showImportDialog.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val importErrorMessage by viewModel.importErrorMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val totalCartItems = cartLines.sumOf { it.quantity }

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Gestion du retour système vers l'onglet Caisse
    BackHandler(enabled = currentTab != PosTab.POS) {
        viewModel.setTab(PosTab.POS)
    }

    // Adaptation responsive (@media Android) : NavigationRail sur tablette (>=600dp), NavigationBar sur téléphone
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val windowSize = windowSizeFromWidth(maxWidth)
        val useNavigationRail = windowSize != AppWindowSize.COMPACT

        val activeScreenContent: @Composable () -> Unit = {
            when (currentTab) {
                PosTab.POS -> {
                    PosScreen(
                        products = products,
                        searchQuery = searchQuery,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        cartLines = cartLines,
                        onAddToCart = viewModel::addToCart,
                        onNavigateToCart = { viewModel.setTab(PosTab.CART) },
                        onUpdateCartLineTier = viewModel::updateCartLineTier,
                        onUpdateCartLineQuantity = viewModel::updateCartLineQuantity,
                        onUpdateCartLinePosology = viewModel::updateCartLinePosology,
                        onRemoveCartLine = viewModel::removeCartLine,
                        onClearCart = viewModel::clearCart,
                        customerName = customerName,
                        onCustomerNameChange = viewModel::setCustomerName,
                        customerFileNumber = customerFileNumber,
                        onCustomerFileNumberChange = viewModel::setCustomerFileNumber,
                        customerPhone = customerPhone,
                        onCustomerPhoneChange = viewModel::setCustomerPhone,
                        selectedPaymentMethod = selectedPaymentMethod,
                        onSelectPaymentMethod = viewModel::setPaymentMethod,
                        amountPaidInput = amountPaidInput,
                        onAmountPaidChange = viewModel::setAmountPaidInput,
                        onCompleteSale = viewModel::completeSale,
                        onLoadMore = viewModel::loadMoreProducts,
                        isLoadingMore = isLoadingMore,
                        hasMore = hasMoreProducts,
                        totalProductsCount = totalProductsCount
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
                        onOpenImportExcel = viewModel::openImportDialog,
                        onLoadMore = viewModel::loadMoreProducts,
                        isLoadingMore = isLoadingMore,
                        hasMore = hasMoreProducts,
                        totalProductsCount = totalProductsCount
                    )
                }

                PosTab.HISTORY -> {
                    HistoryScreen(
                        receipts = receipts,
                        totalRevenue = totalRevenue,
                        onReceiptSelected = viewModel::viewReceiptDetail,
                        currentDateFilter = historyDateFilter,
                        onSelectDateFilter = viewModel::setDateFilter,
                        customDateRange = customDateRange,
                        onSetCustomDateRange = viewModel::setCustomDateRange
                    )
                }

                PosTab.CART -> {
                    CartScreen(
                        cartLines = cartLines,
                        onUpdateCartLineTier = viewModel::updateCartLineTier,
                        onUpdateCartLineQuantity = viewModel::updateCartLineQuantity,
                        onUpdateCartLinePosology = viewModel::updateCartLinePosology,
                        onRemoveCartLine = viewModel::removeCartLine,
                        onClearCart = viewModel::clearCart,
                        customerName = customerName,
                        onCustomerNameChange = viewModel::setCustomerName,
                        customerFileNumber = customerFileNumber,
                        onCustomerFileNumberChange = viewModel::setCustomerFileNumber,
                        customerPhone = customerPhone,
                        onCustomerPhoneChange = viewModel::setCustomerPhone,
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

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Vertical + WindowInsetsSides.Start
                    ),
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.weight(1f))

                    NavigationRailItem(
                        selected = currentTab == PosTab.POS,
                        onClick = { viewModel.setTab(PosTab.POS) },
                        icon = { Icon(Icons.Default.PointOfSale, contentDescription = "Caisse") },
                        label = { Text("Caisse") },
                        modifier = Modifier.testTag("nav_pos")
                    )

                    Spacer(modifier = Modifier.padding(vertical = 4.dp))

                    NavigationRailItem(
                        selected = currentTab == PosTab.PRODUCTS,
                        onClick = { viewModel.setTab(PosTab.PRODUCTS) },
                        icon = { Icon(Icons.Default.Inventory, contentDescription = "Catalogue") },
                        label = { Text("Catalogue") },
                        modifier = Modifier.testTag("nav_products")
                    )

                    Spacer(modifier = Modifier.padding(vertical = 4.dp))

                    NavigationRailItem(
                        selected = currentTab == PosTab.HISTORY,
                        onClick = { viewModel.setTab(PosTab.HISTORY) },
                        icon = { Icon(Icons.Default.History, contentDescription = "Reçus") },
                        label = { Text("Reçus") },
                        modifier = Modifier.testTag("nav_history")
                    )

                    Spacer(modifier = Modifier.padding(vertical = 4.dp))

                    NavigationRailItem(
                        selected = currentTab == PosTab.CART,
                        onClick = { viewModel.setTab(PosTab.CART) },
                        icon = {
                            if (totalCartItems > 0) {
                                BadgedBox(badge = { Badge { Text("$totalCartItems") } }) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = "Panier")
                                }
                            } else {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Panier")
                            }
                        },
                        label = { Text("Panier") },
                        modifier = Modifier.testTag("nav_cart")
                    )

                    Spacer(modifier = Modifier.weight(1f))
                }

                VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Vertical + WindowInsetsSides.End
                    )
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        activeScreenContent()
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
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
                    activeScreenContent()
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
