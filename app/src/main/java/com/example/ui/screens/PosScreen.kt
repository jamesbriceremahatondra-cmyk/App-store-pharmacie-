package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CartLine
import com.example.data.PriceTier
import com.example.data.ProductEntity
import com.example.ui.components.StockBadge
import com.example.ui.theme.AdaptiveLayoutInfo
import com.example.ui.theme.MediaBreakpoints
import com.example.util.Formatters

/**
 * Écran Caisse : dédié à la recherche rapide et à l'ajout direct des produits au panier.
 * Sur téléphone (<600dp) : liste verticale simple avec mini-barre d'accès au panier.
 * Sur tablette (>=600dp) : layout maître-détail avec catalogue à gauche et panier/récapitulatif d'encaissement à droite.
 */
@Composable
fun PosScreen(
    products: List<ProductEntity>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    cartLines: List<CartLine>,
    onAddToCart: (ProductEntity, PriceTier, Int) -> Unit,
    onNavigateToCart: () -> Unit,
    modifier: Modifier = Modifier,
    onUpdateCartLineTier: ((Int, PriceTier) -> Unit)? = null,
    onUpdateCartLineQuantity: ((Int, Int) -> Unit)? = null,
    onUpdateCartLinePosology: ((Int, String) -> Unit)? = null,
    onRemoveCartLine: ((Int) -> Unit)? = null,
    onClearCart: (() -> Unit)? = null,
    customerName: String = "",
    onCustomerNameChange: ((String) -> Unit)? = null,
    customerFileNumber: String = "",
    onCustomerFileNumberChange: ((String) -> Unit)? = null,
    customerPhone: String = "",
    onCustomerPhoneChange: ((String) -> Unit)? = null,
    selectedPaymentMethod: String = "Espèces",
    onSelectPaymentMethod: ((String) -> Unit)? = null,
    amountPaidInput: String = "",
    onAmountPaidChange: ((String) -> Unit)? = null,
    onCompleteSale: (() -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    isLoadingMore: Boolean = false,
    hasMore: Boolean = false,
    totalProductsCount: Int = products.size
) {
    val totalCartItems = cartLines.sumOf { it.quantity }
    val totalCartAmount = cartLines.sumOf { it.lineTotal }

    // Map pour savoir rapidement combien d'unités de chaque produit sont déjà dans le panier
    val cartQuantitiesByProductId = cartLines.groupBy { it.product.id }
        .mapValues { (_, lines) -> lines.sumOf { it.quantity } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val layoutInfo = AdaptiveLayoutInfo(width = maxWidth, height = maxHeight)
        val isTablet = layoutInfo.isTablet
        val leftCols = if (layoutInfo.width >= MediaBreakpoints.TWO_COLUMN_POS_LEFT_MIN_WIDTH) 2 else 1

        if (!isTablet) {
            // ==========================================
            // LAYOUT TÉLÉPHONE (< 600dp) : LISTE SIMPLE
            // ==========================================
            Column(modifier = Modifier.fillMaxSize()) {
                // En-tête de recherche compact
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_search_input"),
                            placeholder = { Text("Rechercher un médicament (nom, DCI)...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Effacer")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (totalProductsCount > products.size) "${products.size}/$totalProductsCount" else "$totalProductsCount"} médicament${if (totalProductsCount > 1) "s" else ""} disponible${if (totalProductsCount > 1) "s" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Ajout direct par tarif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Zone principale plein écran : Liste des médicaments
                if (products.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "Aucun médicament ne correspond à '$searchQuery'" else "Aucun produit dans le catalogue",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    val phoneListState = rememberLazyListState()
                    val shouldLoadMorePhone by remember {
                        derivedStateOf {
                            val total = phoneListState.layoutInfo.totalItemsCount
                            val lastVisible = phoneListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                            total > 0 && lastVisible >= total - 4
                        }
                    }
                    LaunchedEffect(shouldLoadMorePhone) {
                        if (shouldLoadMorePhone && hasMore && !isLoadingMore) {
                            onLoadMore?.invoke()
                        }
                    }

                    LazyColumn(
                        state = phoneListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("pos_products_list"),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(products, key = { it.id }) { product ->
                            val inCartCount = cartQuantitiesByProductId[product.id] ?: 0
                            ProductPosCard(
                                product = product,
                                inCartCount = inCartCount,
                                onQuickAdd = { tier ->
                                    onAddToCart(product, tier, 1)
                                }
                            )
                        }

                        if (isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Chargement des articles suivants...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mini-barre compacte d'accès au Panier (uniquement si le panier contient des articles)
                if (totalCartItems > 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BadgedBox(
                                    badge = {
                                        Badge { Text("$totalCartItems") }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "$totalCartItems article${if (totalCartItems > 1) "s" else ""} dans le Panier",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = Formatters.formatAriary(totalCartAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Button(
                                onClick = onNavigateToCart,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("pos_go_to_cart_button")
                            ) {
                                Text("Voir Panier", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // ==============================================================
            // LAYOUT TABLETTE (>= 600dp) : MAÎTRE-DÉTAIL (CATALOGUE + PANIER)
            // ==============================================================
            Row(modifier = Modifier.fillMaxSize()) {
                // Panneau Maître (Catalogue des médicaments)
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                ) {
                    // Barre de recherche
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pos_search_input"),
                                placeholder = { Text("Rechercher un médicament (nom, DCI)...") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Effacer")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (totalProductsCount > products.size) "${products.size}/$totalProductsCount" else "$totalProductsCount"} médicament${if (totalProductsCount > 1) "s" else ""} disponible${if (totalProductsCount > 1) "s" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Ajout direct par tarif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Grille ou liste de produits selon la largeur disponible
                    if (products.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (searchQuery.isNotBlank()) "Aucun médicament ne correspond à '$searchQuery'" else "Aucun produit dans le catalogue",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (leftCols == 1) {
                        val tabletListState = rememberLazyListState()
                        val shouldLoadMoreTablet by remember {
                            derivedStateOf {
                                val total = tabletListState.layoutInfo.totalItemsCount
                                val lastVisible = tabletListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                total > 0 && lastVisible >= total - 4
                            }
                        }
                        LaunchedEffect(shouldLoadMoreTablet) {
                            if (shouldLoadMoreTablet && hasMore && !isLoadingMore) {
                                onLoadMore?.invoke()
                            }
                        }

                        LazyColumn(
                            state = tabletListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("pos_products_list"),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(products, key = { it.id }) { product ->
                                val inCartCount = cartQuantitiesByProductId[product.id] ?: 0
                                ProductPosCard(
                                    product = product,
                                    inCartCount = inCartCount,
                                    onQuickAdd = { tier ->
                                        onAddToCart(product, tier, 1)
                                    }
                                )
                            }

                            if (isLoadingMore) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Chargement des articles suivants...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val tabletGridState = rememberLazyGridState()
                        val shouldLoadMoreTabletGrid by remember {
                            derivedStateOf {
                                val total = tabletGridState.layoutInfo.totalItemsCount
                                val lastVisible = tabletGridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                total > 0 && lastVisible >= total - 6
                            }
                        }
                        LaunchedEffect(shouldLoadMoreTabletGrid) {
                            if (shouldLoadMoreTabletGrid && hasMore && !isLoadingMore) {
                                onLoadMore?.invoke()
                            }
                        }

                        LazyVerticalGrid(
                            state = tabletGridState,
                            columns = GridCells.Fixed(leftCols),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("pos_products_list"),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(products, key = { it.id }) { product ->
                                val inCartCount = cartQuantitiesByProductId[product.id] ?: 0
                                ProductPosCard(
                                    product = product,
                                    inCartCount = inCartCount,
                                    onQuickAdd = { tier ->
                                        onAddToCart(product, tier, 1)
                                    }
                                )
                            }

                            if (isLoadingMore) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Chargement des articles suivants...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Séparateur vertical entre maître et détail
                VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                // Panneau Détail (Panier & Récapitulatif d'encaissement en temps réel)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f))
                ) {
                    // En-tête Panier
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Panier ($totalCartItems)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (cartLines.isNotEmpty() && onClearCart != null) {
                                TextButton(
                                    onClick = onClearCart,
                                    modifier = Modifier.testTag("clear_cart_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Vider", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    if (cartLines.isEmpty()) {
                        // État panier vide dans le panneau de droite
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    modifier = Modifier.size(64.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AddShoppingCart,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Panier vide",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Cliquez sur '+ Ajouter' sur un médicament à gauche pour composer la commande.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        // Liste déroulante des articles du panier
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(cartLines, key = { index, line -> "${line.product.id}_${line.chosenPriceTier}_$index" }) { index, line ->
                                CartLineCard(
                                    lineIndex = index,
                                    line = line,
                                    onTierSelected = { tier -> onUpdateCartLineTier?.invoke(index, tier) },
                                    onQuantityChanged = { newQty -> onUpdateCartLineQuantity?.invoke(index, newQty) },
                                    onPosologyChanged = { pos -> onUpdateCartLinePosology?.invoke(index, pos) },
                                    onRemove = { onRemoveCartLine?.invoke(index) }
                                )
                            }
                        }

                        // Panneau d'encaissement et de validation (scrollable sur écrans paysage courts)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = if (layoutInfo.isShortHeight) layoutInfo.height * 0.56f else 420.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            shadowElevation = 8.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp)
                            ) {
                                val isCustomerValid = customerName.isNotBlank() && customerFileNumber.isNotBlank()

                                // Informations client obligatoires
                                Text(
                                    text = "Informations client (Obligatoires) :",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = { onCustomerNameChange?.invoke(it) },
                                        label = { Text("Nom client *", fontSize = 11.sp) },
                                        placeholder = { Text("Nom et prénom", fontSize = 11.sp) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pos_customer_name_input"),
                                        shape = RoundedCornerShape(8.dp)
                                    )

                                    OutlinedTextField(
                                        value = customerFileNumber,
                                        onValueChange = { raw ->
                                            // Filtre ou supprime automatiquement les espaces
                                            onCustomerFileNumberChange?.invoke(raw.filter { !it.isWhitespace() })
                                        },
                                        label = { Text("N° fichier *", fontSize = 11.sp) },
                                        placeholder = { Text("Ex: 37/26J", fontSize = 11.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pos_customer_file_number_input"),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }

                                if (!isCustomerValid) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "* Le nom du client et le numéro de fichier sont obligatoires.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Total
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "TOTAL À PAYER",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatAriary(totalCartAmount),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Choix du mode : Espèces / À crédit
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val paymentOptions = listOf(
                                        PaymentOption("Espèces", Icons.Default.Payments, "Direct"),
                                        PaymentOption("À crédit", Icons.Default.CreditCard, "Dette")
                                    )
                                    paymentOptions.forEach { opt ->
                                        val isSelected = selectedPaymentMethod == opt.name
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onSelectPaymentMethod?.invoke(opt.name) },
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = opt.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = opt.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectedPaymentMethod == "Espèces") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val parsedPaid = amountPaidInput.toLongOrNull() ?: totalCartAmount
                                    val changeDue = maxOf(0L, parsedPaid - totalCartAmount)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = amountPaidInput,
                                            onValueChange = { onAmountPaidChange?.invoke(it) },
                                            label = { Text("Reçu (Ar)", fontSize = 11.sp) },
                                            placeholder = { Text(totalCartAmount.toString(), fontSize = 11.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .testTag("amount_paid_input")
                                        )

                                        Column(modifier = Modifier.weight(0.9f)) {
                                            Text(
                                                text = "Monnaie :",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = Formatters.formatAriary(changeDue),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (changeDue > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = { onCompleteSale?.invoke() },
                                    enabled = isCustomerValid,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("validate_sale_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (selectedPaymentMethod == "À crédit") "Valider (À crédit)" else "Valider la Vente",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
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

/**
 * Carte médicament dans la caisse : compacte, claire, avec les 3 prix cliquables
 */
@Composable
fun ProductPosCard(
    product: ProductEntity,
    inCartCount: Int = 0,
    onQuickAdd: (PriceTier) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_pos_${product.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Ligne supérieure : Titre du médicament + Stock + Badge si déjà au panier
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.libele,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (inCartCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "$inCartCount au panier",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    StockBadge(quantite = product.quantite)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3 boutons pour les 3 tarifs (Prix 1, Prix 2, Prix 3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Bouton Prix 1
                OutlinedButton(
                    onClick = { onQuickAdd(PriceTier.PRICE_1) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "P1: ${Formatters.formatAriary(product.prix)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text("+ Ajouter", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }

                // Bouton Prix 2
                OutlinedButton(
                    onClick = { onQuickAdd(PriceTier.PRICE_2) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "P2: ${Formatters.formatAriary(product.prix2)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text("+ Ajouter", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }

                // Bouton Prix 3
                OutlinedButton(
                    onClick = { onQuickAdd(PriceTier.PRICE_3) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "P3: ${Formatters.formatAriary(product.prix3)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text("+ Ajouter", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
