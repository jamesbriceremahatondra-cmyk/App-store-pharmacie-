package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CartLine
import com.example.data.DateFilterShortcut
import com.example.data.PosRepository
import com.example.data.PriceTier
import com.example.data.ProductEntity
import com.example.data.ReceiptEntity
import com.example.data.ReceiptWithItems
import com.example.util.ExcelImporter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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

    companion object {
        const val PAGE_SIZE = 50
    }

    private val repository: PosRepository

    // --- Navigation ---
    private val _currentTab = MutableStateFlow(PosTab.POS)
    val currentTab: StateFlow<PosTab> = _currentTab.asStateFlow()

    fun setTab(tab: PosTab) {
        _currentTab.value = tab
    }

    // --- Produits & Pagination & Recherche ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pagedProducts = MutableStateFlow<List<ProductEntity>>(emptyList())
    val products: StateFlow<List<ProductEntity>> = _pagedProducts.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _hasMoreProducts = MutableStateFlow(true)
    val hasMoreProducts: StateFlow<Boolean> = _hasMoreProducts.asStateFlow()

    private val _totalProductsCount = MutableStateFlow(0)
    val totalProductsCount: StateFlow<Int> = _totalProductsCount.asStateFlow()

    private var currentSearchJob: Job? = null

    init {
        val db = AppDatabase.getDatabase(application, viewModelScope)
        repository = PosRepository(db)

        // S'assurer que la base initiale a des données au premier démarrage si vide
        viewModelScope.launch {
            val count = db.productDao().countProducts()
            if (count == 0) {
                AppDatabase.populateInitialProducts(db.productDao())
            }
            loadFirstPage("")
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        loadFirstPage(query)
    }

    fun loadFirstPage(query: String = _searchQuery.value) {
        currentSearchJob?.cancel()
        currentSearchJob = viewModelScope.launch {
            _isLoadingMore.value = true
            try {
                val totalCount = repository.countProducts(query.trim())
                _totalProductsCount.value = totalCount
                val firstBatch = repository.getProductsPaged(
                    query = query.trim(),
                    limit = PAGE_SIZE,
                    offset = 0
                )
                _pagedProducts.value = firstBatch
                _hasMoreProducts.value = firstBatch.size < totalCount
            } catch (e: Exception) {
                // silencieux
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    fun loadMoreProducts() {
        if (_isLoadingMore.value || !_hasMoreProducts.value) return
        val currentList = _pagedProducts.value
        val query = _searchQuery.value.trim()

        viewModelScope.launch {
            _isLoadingMore.value = true
            try {
                val nextBatch = repository.getProductsPaged(
                    query = query,
                    limit = PAGE_SIZE,
                    offset = currentList.size
                )
                if (nextBatch.isNotEmpty()) {
                    val updated = currentList + nextBatch
                    _pagedProducts.value = updated
                    _hasMoreProducts.value = updated.size < _totalProductsCount.value
                } else {
                    _hasMoreProducts.value = false
                }
            } catch (e: Exception) {
                // silencieux
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    fun refreshProducts() {
        viewModelScope.launch {
            try {
                val query = _searchQuery.value.trim()
                val totalCount = repository.countProducts(query)
                _totalProductsCount.value = totalCount
                val loadedCount = maxOf(PAGE_SIZE, _pagedProducts.value.size)
                val refreshed = repository.getProductsPaged(
                    query = query,
                    limit = loadedCount,
                    offset = 0
                )
                _pagedProducts.value = refreshed
                _hasMoreProducts.value = refreshed.size < totalCount
            } catch (e: Exception) {
                // silencieux
            }
        }
    }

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

    /**
     * Met à jour la posologie d'un article dans le panier (ex: "1 comprimé matin et soir")
     */
    fun updateCartLinePosology(index: Int, posology: String) {
        val current = _cartLines.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(posology = posology)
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

    // --- Informations Client (Obligatoires avant validation de la vente) ---
    private val _customerName = MutableStateFlow("")
    val customerName: StateFlow<String> = _customerName.asStateFlow()

    fun setCustomerName(name: String) {
        _customerName.value = name
    }

    private val _customerFileNumber = MutableStateFlow("")
    val customerFileNumber: StateFlow<String> = _customerFileNumber.asStateFlow()

    /**
     * Saisie du numéro de fichier (ex: "37/26J").
     * Supprime automatiquement les espaces au fur et à mesure de la saisie.
     */
    fun setCustomerFileNumber(raw: String) {
        val filtered = raw.filter { !it.isWhitespace() }
        _customerFileNumber.value = filtered
    }

    private val _customerPhone = MutableStateFlow("")
    val customerPhone: StateFlow<String> = _customerPhone.asStateFlow()

    fun setCustomerPhone(phone: String) {
        _customerPhone.value = phone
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

        val name = _customerName.value.trim()
        val fileNumber = _customerFileNumber.value.trim()
        if (name.isBlank() || fileNumber.isBlank()) {
            viewModelScope.launch {
                _uiMessage.emit("Veuillez renseigner le nom du client et le numéro de fichier !")
            }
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
                    paymentMethod = _selectedPaymentMethod.value,
                    customerName = name,
                    customerFileNumber = fileNumber,
                    customerPhone = _customerPhone.value.trim()
                )

                // Charger le reçu complet pour affichage
                val receipt = repository.getReceiptById(receiptId).firstOrNull()
                _completedReceipt.value = receipt

                // Réinitialiser le panier et les champs de saisie
                clearCart()
                _amountPaidInput.value = ""
                _customerName.value = ""
                _customerFileNumber.value = ""
                _customerPhone.value = ""
                _uiMessage.emit("Vente validée avec succès ! Stock mis à jour.")
                refreshProducts()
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
                refreshProducts()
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
                refreshProducts()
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
                refreshProducts()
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
                refreshProducts()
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
                refreshProducts()
                _uiMessage.emit("Catalogue réinitialisé avec les données médicales réelles !")
            } catch (e: Exception) {
                _uiMessage.emit("Erreur : ${e.localizedMessage}")
            }
        }
    }

    // --- Historique des Reçus SQL & Filtres par date ---
    private val _historyDateFilter = MutableStateFlow(DateFilterShortcut.ALL)
    val historyDateFilter: StateFlow<DateFilterShortcut> = _historyDateFilter.asStateFlow()

    private val _customDateRange = MutableStateFlow<Pair<Long?, Long?>>(Pair(null, null))
    val customDateRange: StateFlow<Pair<Long?, Long?>> = _customDateRange.asStateFlow()

    fun setDateFilter(shortcut: DateFilterShortcut) {
        _historyDateFilter.value = shortcut
    }

    fun setCustomDateRange(start: Long?, end: Long?) {
        _customDateRange.value = Pair(start, end)
        _historyDateFilter.value = DateFilterShortcut.CUSTOM
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val receipts: StateFlow<List<ReceiptWithItems>> = combine(
        _historyDateFilter,
        _customDateRange
    ) { shortcut, customRange ->
        shortcut.calculateTimestamps(customRange)
    }.flatMapLatest { (start, end) ->
        repository.getReceiptsFiltered(start, end)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val totalRevenue: StateFlow<Long> = combine(
        _historyDateFilter,
        _customDateRange
    ) { shortcut, customRange ->
        shortcut.calculateTimestamps(customRange)
    }.flatMapLatest { (start, end) ->
        repository.getTotalRevenueFiltered(start, end)
    }.stateIn(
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
