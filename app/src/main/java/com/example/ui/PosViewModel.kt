package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CartLine
import com.example.data.PosRepository
import com.example.data.PriceTier
import com.example.data.ProductEntity
import com.example.data.ReceiptEntity
import com.example.data.ReceiptWithItems
import com.example.util.ExcelImporter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PosTab(val title: String) {
    POS("Caisse"),
    PRODUCTS("Catalogue & Prix"),
    HISTORY("Reçus"),
    CART("Panier")
}

class PosViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PosRepository

    init {
        val db = AppDatabase.getDatabase(application, viewModelScope)
        repository = PosRepository(db)

        // S'assurer que la base initiale a des données au premier démarrage si vide
        viewModelScope.launch {
            val count = db.productDao().countProducts()
            if (count == 0) {
                AppDatabase.populateInitialProducts(db.productDao())
            }
        }
    }

    // --- Navigation ---
    private val _currentTab = MutableStateFlow(PosTab.POS)
    val currentTab: StateFlow<PosTab> = _currentTab.asStateFlow()

    fun setTab(tab: PosTab) {
        _currentTab.value = tab
    }

    // --- Produits & Recherche ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    val products: StateFlow<List<ProductEntity>> = combine(
        repository.allProducts,
        _searchQuery
    ) { all, query ->
        if (query.isBlank()) {
            all
        } else {
            all.filter { it.libele.contains(query, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // --- Panier / Lignes d'ajouts multiples en caisse ---
    private val _cartLines = MutableStateFlow<List<CartLine>>(emptyList())
    val cartLines: StateFlow<List<CartLine>> = _cartLines.asStateFlow()

    fun addToCart(product: ProductEntity, chosenTier: PriceTier = PriceTier.PRICE_1, quantity: Int = 1) {
        val currentList = _cartLines.value.toMutableList()
        // Vérifier si une ligne existe déjà avec le même produit ET le même palier de prix
        val existingIndex = currentList.indexOfFirst {
            it.product.id == product.id && it.chosenPriceTier == chosenTier
        }

        if (existingIndex >= 0) {
            val existing = currentList[existingIndex]
            currentList[existingIndex] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            currentList.add(
                CartLine(
                    product = product,
                    chosenPriceTier = chosenTier,
                    quantity = quantity
                )
            )
        }
        _cartLines.value = currentList
    }

    /**
     * Change le palier de prix pour une ligne du panier (Prix 1, Prix 2, ou Prix 3)
     */
    fun updateCartLineTier(index: Int, newTier: PriceTier) {
        val current = _cartLines.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(chosenPriceTier = newTier)
            _cartLines.value = current
        }
    }

    fun updateCartLineQuantity(index: Int, newQuantity: Int) {
        val current = _cartLines.value.toMutableList()
        if (index in current.indices) {
            if (newQuantity <= 0) {
                current.removeAt(index)
            } else {
                current[index] = current[index].copy(quantity = newQuantity)
            }
            _cartLines.value = current
        }
    }

    fun removeCartLine(index: Int) {
        val current = _cartLines.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _cartLines.value = current
        }
    }

    fun clearCart() {
        _cartLines.value = emptyList()
    }

    // --- Validation & Encaissement ---
    private val _selectedPaymentMethod = MutableStateFlow("Espèces")
    val selectedPaymentMethod: StateFlow<String> = _selectedPaymentMethod.asStateFlow()

    fun setPaymentMethod(method: String) {
        _selectedPaymentMethod.value = method
    }

    private val _amountPaidInput = MutableStateFlow("")
    val amountPaidInput: StateFlow<String> = _amountPaidInput.asStateFlow()

    fun setAmountPaidInput(input: String) {
        _amountPaidInput.value = input
    }

    private val _completedReceipt = MutableStateFlow<ReceiptWithItems?>(null)
    val completedReceipt: StateFlow<ReceiptWithItems?> = _completedReceipt.asStateFlow()

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    fun completeSale() {
        val lines = _cartLines.value
        if (lines.isEmpty()) {
            viewModelScope.launch { _uiMessage.emit("Le panier est vide !") }
            return
        }

        val totalAmount = lines.sumOf { it.lineTotal }
        val effectivePaid = if (_selectedPaymentMethod.value == "À crédit") {
            _amountPaidInput.value.toLongOrNull() ?: 0L
        } else {
            val parsedPaid = _amountPaidInput.value.toLongOrNull() ?: totalAmount
            if (parsedPaid < totalAmount) totalAmount else parsedPaid
        }

        viewModelScope.launch {
            try {
                val receiptId = repository.completeSale(
                    cartLines = lines,
                    amountPaid = effectivePaid,
                    paymentMethod = _selectedPaymentMethod.value
                )

                // Charger le reçu complet pour affichage
                val receipt = repository.getReceiptById(receiptId).firstOrNull()
                _completedReceipt.value = receipt

                // Réinitialiser le panier et les champs de saisie
                clearCart()
                _amountPaidInput.value = ""
                _uiMessage.emit("Vente validée avec succès ! Stock mis à jour.")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur lors de la vente : ${e.localizedMessage}")
            }
        }
    }

    fun dismissCompletedReceipt() {
        _completedReceipt.value = null
    }

    // --- Édition / Ajout de Produit (prix modifiables, stock) ---
    private val _editingProduct = MutableStateFlow<ProductEntity?>(null)
    val editingProduct: StateFlow<ProductEntity?> = _editingProduct.asStateFlow()

    private val _showEditDialog = MutableStateFlow(false)
    val showEditDialog: StateFlow<Boolean> = _showEditDialog.asStateFlow()

    fun openNewProductDialog() {
        _editingProduct.value = ProductEntity(
            id = 0,
            libele = "",
            quantite = 0,
            prix = 0,
            prix2 = 0,
            prix3 = 0
        )
        _showEditDialog.value = true
    }

    fun openEditProductDialog(product: ProductEntity) {
        _editingProduct.value = product
        _showEditDialog.value = true
    }

    fun closeEditDialog() {
        _showEditDialog.value = false
        _editingProduct.value = null
    }

    fun saveProduct(libele: String, quantite: Int, prix: Long, prix2: Long, prix3: Long) {
        val current = _editingProduct.value ?: return
        if (libele.isBlank()) {
            viewModelScope.launch { _uiMessage.emit("Le libellé ne peut pas être vide") }
            return
        }

        viewModelScope.launch {
            try {
                val updated = current.copy(
                    libele = libele.trim(),
                    quantite = quantite,
                    prix = prix,
                    prix2 = prix2,
                    prix3 = prix3,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveProduct(updated)
                closeEditDialog()
                _uiMessage.emit("Produit enregistré avec succès")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur : ${e.localizedMessage}")
            }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            try {
                repository.deleteProduct(product)
                _uiMessage.emit("Produit supprimé")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur : ${e.localizedMessage}")
            }
        }
    }

    fun updateProductStock(productId: Long, newQuantity: Int) {
        viewModelScope.launch {
            try {
                repository.updateProductStock(productId, newQuantity)
                _uiMessage.emit("Quantité mise à jour")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur : ${e.localizedMessage}")
            }
        }
    }

    // --- Import Excel / Fichier ---
    private val _showImportDialog = MutableStateFlow(false)
    val showImportDialog: StateFlow<Boolean> = _showImportDialog.asStateFlow()

    private val _importPreview = MutableStateFlow<List<ProductEntity>?>(null)
    val importPreview: StateFlow<List<ProductEntity>?> = _importPreview.asStateFlow()

    private val _importErrorMessage = MutableStateFlow<String?>(null)
    val importErrorMessage: StateFlow<String?> = _importErrorMessage.asStateFlow()

    fun openImportDialog() {
        _showImportDialog.value = true
        _importPreview.value = null
        _importErrorMessage.value = null
    }

    fun closeImportDialog() {
        _showImportDialog.value = false
        _importPreview.value = null
        _importErrorMessage.value = null
    }

    fun parsePastedText(text: String) {
        val result = ExcelImporter.importFromText(text)
        if (result.success) {
            _importPreview.value = result.products
            _importErrorMessage.value = null
        } else {
            _importErrorMessage.value = result.errorMessage ?: "Erreur de parsing"
            _importPreview.value = null
        }
    }

    fun parseFileUri(uri: Uri) {
        val result = ExcelImporter.importFromUri(getApplication(), uri)
        if (result.success) {
            _importPreview.value = result.products
            _importErrorMessage.value = null
        } else {
            _importErrorMessage.value = result.errorMessage ?: "Erreur de parsing du fichier"
            _importPreview.value = null
        }
    }

    fun confirmImport(replaceAll: Boolean) {
        val list = _importPreview.value ?: return
        viewModelScope.launch {
            try {
                repository.importProducts(list, replaceAll)
                closeImportDialog()
                _uiMessage.emit("${list.size} produits importés et mis à jour avec succès !")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur lors de l'enregistrement : ${e.localizedMessage}")
            }
        }
    }

    fun loadDefaultSampleData() {
        viewModelScope.launch {
            try {
                repository.resetToSampleData()
                _uiMessage.emit("Catalogue réinitialisé avec les données médicales réelles !")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur : ${e.localizedMessage}")
            }
        }
    }

    // --- Historique des Reçus SQL ---
    val receipts: StateFlow<List<ReceiptWithItems>> = repository.allReceipts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val totalRevenue: StateFlow<Long> = repository.totalRevenue.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0L
    )

    private val _selectedReceiptForDetail = MutableStateFlow<ReceiptWithItems?>(null)
    val selectedReceiptForDetail: StateFlow<ReceiptWithItems?> = _selectedReceiptForDetail.asStateFlow()

    fun viewReceiptDetail(receiptWithItems: ReceiptWithItems) {
        _selectedReceiptForDetail.value = receiptWithItems
    }

    fun closeReceiptDetail() {
        _selectedReceiptForDetail.value = null
    }

    fun deleteReceipt(receipt: ReceiptEntity) {
        viewModelScope.launch {
            try {
                repository.deleteReceipt(receipt)
                if (_selectedReceiptForDetail.value?.receipt?.id == receipt.id) {
                    _selectedReceiptForDetail.value = null
                }
                _uiMessage.emit("Reçu supprimé")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur : ${e.localizedMessage}")
            }
        }
    }
}
