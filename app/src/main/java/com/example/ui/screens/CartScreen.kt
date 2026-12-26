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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CartLine
import com.example.data.PriceTier
import com.example.ui.components.PriceTierSelector
import com.example.ui.components.StockBadge
import com.example.ui.theme.AdaptiveLayoutInfo
import com.example.ui.theme.MediaBreakpoints
import com.example.util.Formatters

@Composable
fun CartScreen(
    cartLines: List<CartLine>,
    onUpdateCartLineTier: (Int, PriceTier) -> Unit,
    onUpdateCartLineQuantity: (Int, Int) -> Unit,
    onUpdateCartLinePosology: (Int, String) -> Unit,
    onRemoveCartLine: (Int) -> Unit,
    onClearCart: () -> Unit,
    customerName: String,
    onCustomerNameChange: (String) -> Unit,
    customerFileNumber: String,
    onCustomerFileNumberChange: (String) -> Unit,
    customerPhone: String = "",
    onCustomerPhoneChange: ((String) -> Unit)? = null,
    selectedPaymentMethod: String,
    onSelectPaymentMethod: (String) -> Unit,
    amountPaidInput: String,
    onAmountPaidChange: (String) -> Unit,
    onCompleteSale: () -> Unit,
    onNavigateToPos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalAmount = cartLines.sumOf { it.lineTotal }
    val totalItems = cartLines.sumOf { it.quantity }
    val parsedPaid = amountPaidInput.toLongOrNull() ?: totalAmount
    val changeDue = maxOf(0L, parsedPaid - totalAmount)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val layoutInfo = AdaptiveLayoutInfo(width = maxWidth, height = maxHeight)
        val useSupportingPane = layoutInfo.width >= MediaBreakpoints.SUPPORTING_PANE_MIN_WIDTH
        val gridColumns = layoutInfo.gridColumns

        Column(modifier = Modifier.fillMaxSize()) {
            // En-tête du panier
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNavigateToPos,
                            modifier = Modifier.testTag("cart_back_to_pos_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Retour à la caisse",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Panier ($totalItems article${if (totalItems > 1) "s" else ""})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Total : ${Formatters.formatAriary(totalAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (cartLines.isNotEmpty()) {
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
                            Text("Vider", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (cartLines.isEmpty()) {
                // État vide
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.widthIn(max = 500.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(80.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AddShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Votre panier est vide",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Rendez-vous dans l'onglet Caisse pour rechercher et ajouter simplement des médicaments.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onNavigateToPos,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PointOfSale, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Aller à la Caisse")
                        }
                    }
                }
            } else if (useSupportingPane) {
                // Tablette large (>= 720dp) : Supporting Pane (articles à gauche, encaissement à droite)
                val leftGridCols = if (layoutInfo.width >= 1040.dp) 2 else 1
                Row(modifier = Modifier.fillMaxSize()) {
                    if (leftGridCols > 1) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(leftGridCols),
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxHeight()
                                .testTag("cart_list"),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(cartLines) { index, line ->
                                CartLineCard(
                                    lineIndex = index,
                                    line = line,
                                    onTierSelected = { tier -> onUpdateCartLineTier(index, tier) },
                                    onQuantityChanged = { newQty -> onUpdateCartLineQuantity(index, newQty) },
                                    onPosologyChanged = { pos -> onUpdateCartLinePosology(index, pos) },
                                    onRemove = { onRemoveCartLine(index) }
                                )
                            }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                OutlinedButton(
                                    onClick = onNavigateToPos,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("+ Ajouter d'autres produits depuis la Caisse")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                                .testTag("cart_list"),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(cartLines) { index, line ->
                                CartLineCard(
                                    lineIndex = index,
                                    line = line,
                                    onTierSelected = { tier -> onUpdateCartLineTier(index, tier) },
                                    onQuantityChanged = { newQty -> onUpdateCartLineQuantity(index, newQty) },
                                    onPosologyChanged = { pos -> onUpdateCartLinePosology(index, pos) },
                                    onRemove = { onRemoveCartLine(index) }
                                )
                            }
                            item {
                                OutlinedButton(
                                    onClick = onNavigateToPos,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("+ Ajouter d'autres produits depuis la Caisse")
                                }
                            }
                        }
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .widthIn(min = 320.dp, max = 460.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f))
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        CartCheckoutSummaryCard(
                            totalAmount = totalAmount,
                            customerName = customerName,
                            onCustomerNameChange = onCustomerNameChange,
                            customerFileNumber = customerFileNumber,
                            onCustomerFileNumberChange = onCustomerFileNumberChange,
                            customerPhone = customerPhone,
                            onCustomerPhoneChange = onCustomerPhoneChange,
                            selectedPaymentMethod = selectedPaymentMethod,
                            onSelectPaymentMethod = onSelectPaymentMethod,
                            amountPaidInput = amountPaidInput,
                            onAmountPaidChange = onAmountPaidChange,
                            changeDue = changeDue,
                            onCompleteSale = onCompleteSale
                        )
                    }
                }
            } else if (gridColumns == 1) {
                // Téléphone : liste verticale à 1 colonne
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("cart_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Articles du panier
                    itemsIndexed(cartLines) { index, line ->
                        CartLineCard(
                            lineIndex = index,
                            line = line,
                            onTierSelected = { tier -> onUpdateCartLineTier(index, tier) },
                            onQuantityChanged = { newQty -> onUpdateCartLineQuantity(index, newQty) },
                            onPosologyChanged = { pos -> onUpdateCartLinePosology(index, pos) },
                            onRemove = { onRemoveCartLine(index) }
                        )
                    }

                    // Bouton pour retourner ajouter des produits
                    item {
                        OutlinedButton(
                            onClick = onNavigateToPos,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("+ Ajouter d'autres produits depuis la Caisse")
                        }
                    }

                    // Section informations client & récapitulatif & mode de paiement & validation
                    item {
                        CartCheckoutSummaryCard(
                            totalAmount = totalAmount,
                            customerName = customerName,
                            onCustomerNameChange = onCustomerNameChange,
                            customerFileNumber = customerFileNumber,
                            onCustomerFileNumberChange = onCustomerFileNumberChange,
                            customerPhone = customerPhone,
                            onCustomerPhoneChange = onCustomerPhoneChange,
                            selectedPaymentMethod = selectedPaymentMethod,
                            onSelectPaymentMethod = onSelectPaymentMethod,
                            amountPaidInput = amountPaidInput,
                            onAmountPaidChange = onAmountPaidChange,
                            changeDue = changeDue,
                            onCompleteSale = onCompleteSale
                        )
                    }
                }
            } else {
                // Tablette : grille adaptative (2 colonnes entre 600 et 900dp, 3 colonnes au-delà de 900dp)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("cart_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Articles du panier
                    itemsIndexed(cartLines) { index, line ->
                        CartLineCard(
                            lineIndex = index,
                            line = line,
                            onTierSelected = { tier -> onUpdateCartLineTier(index, tier) },
                            onQuantityChanged = { newQty -> onUpdateCartLineQuantity(index, newQty) },
                            onPosologyChanged = { pos -> onUpdateCartLinePosology(index, pos) },
                            onRemove = { onRemoveCartLine(index) }
                        )
                    }

                    // Bouton pour retourner ajouter des produits (pleine largeur)
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OutlinedButton(
                            onClick = onNavigateToPos,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("+ Ajouter d'autres produits depuis la Caisse")
                        }
                    }

                    // Section récapitulatif & client & mode de paiement & validation (pleine largeur)
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CartCheckoutSummaryCard(
                            totalAmount = totalAmount,
                            customerName = customerName,
                            onCustomerNameChange = onCustomerNameChange,
                            customerFileNumber = customerFileNumber,
                            onCustomerFileNumberChange = onCustomerFileNumberChange,
                            customerPhone = customerPhone,
                            onCustomerPhoneChange = onCustomerPhoneChange,
                            selectedPaymentMethod = selectedPaymentMethod,
                            onSelectPaymentMethod = onSelectPaymentMethod,
                            amountPaidInput = amountPaidInput,
                            onAmountPaidChange = onAmountPaidChange,
                            changeDue = changeDue,
                            onCompleteSale = onCompleteSale
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CartCheckoutSummaryCard(
    totalAmount: Long,
    customerName: String,
    onCustomerNameChange: (String) -> Unit,
    customerFileNumber: String,
    onCustomerFileNumberChange: (String) -> Unit,
    customerPhone: String = "",
    onCustomerPhoneChange: ((String) -> Unit)? = null,
    selectedPaymentMethod: String,
    onSelectPaymentMethod: (String) -> Unit,
    amountPaidInput: String,
    onAmountPaidChange: (String) -> Unit,
    changeDue: Long,
    onCompleteSale: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCustomerValid = customerName.isNotBlank() && customerFileNumber.isNotBlank()

    Spacer(modifier = Modifier.height(8.dp))
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Section Informations Client Obligatoires
            Text(
                text = "Informations client (Obligatoires) :",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChange,
                    label = { Text("Nom du client *") },
                    placeholder = { Text("Nom et prénom") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer_name_input"),
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = customerFileNumber,
                    onValueChange = { raw ->
                        // Filtre ou supprime automatiquement les espaces au fur et à mesure
                        onCustomerFileNumberChange(raw.filter { !it.isWhitespace() })
                    },
                    label = { Text("Numéro de fichier *") },
                    placeholder = { Text("Ex: 37/26J") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer_file_number_input"),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            if (!isCustomerValid) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "* Le nom du client et le numéro de fichier sont obligatoires pour valider la vente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(14.dp))

            // Total à payer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TOTAL COMMANDE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Formatters.formatAriary(totalAmount),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(14.dp))

            // Mode de règlement : UNIQUEMENT ESPÈCES ET À CRÉDIT
            Text(
                text = "Mode de règlement :",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val paymentOptions = listOf(
                    PaymentOption(
                        name = "Espèces",
                        icon = Icons.Default.Payments,
                        subtitle = "Paiement direct"
                    ),
                    PaymentOption(
                        name = "À crédit",
                        icon = Icons.Default.CreditCard,
                        subtitle = "Dette / Crédit client"
                    )
                )

                paymentOptions.forEach { opt ->
                    val isSelected = selectedPaymentMethod == opt.name
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPaymentMethod(opt.name) },
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = if (isSelected) 4.dp else 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = opt.name,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = opt.subtitle,
                                fontSize = 10.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Détail selon le mode de paiement choisi
            if (selectedPaymentMethod == "Espèces") {
                // Saisie montant reçu & monnaie
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = amountPaidInput,
                        onValueChange = onAmountPaidChange,
                        label = { Text("Montant reçu") },
                        placeholder = { Text(totalAmount.toString()) },
                        suffix = { Text("Ar") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("amount_paid_input")
                    )

                    Column(modifier = Modifier.weight(0.9f)) {
                        Text(
                            text = "Monnaie à rendre :",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatAriary(changeDue),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (changeDue > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                // Information pour la vente à crédit
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Vente enregistrée À CRÉDIT",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Le montant total de ${Formatters.formatAriary(totalAmount)} sera imputé en compte crédit sans encaissement immédiat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Bouton principal de validation du ticket
            Button(
                onClick = onCompleteSale,
                enabled = isCustomerValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("validate_sale_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PointOfSale, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedPaymentMethod == "À crédit") "Valider la Vente (À crédit)" else "Valider la Vente (Reçu)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(24.dp))
}

data class PaymentOption(
    val name: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val subtitle: String
)

/**
 * Carte pour un article du panier avec ajustement de quantité, tarif, posologie et suppression
 */
@Composable
fun CartLineCard(
    lineIndex: Int,
    line: CartLine,
    onTierSelected: (PriceTier) -> Unit,
    onQuantityChanged: (Int) -> Unit,
    onPosologyChanged: (String) -> Unit,
    onRemove: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_line_$lineIndex"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // En-tête de ligne : Nom du produit + Bouton suppression
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = line.product.libele,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StockBadge(quantite = line.product.quantite, compact = true)
                        if (line.quantity > line.product.quantite) {
                            Text(
                                text = "Dépasse le stock !",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Supprimer la ligne",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Choix du palier de prix (Prix 1, Prix 2, Prix 3) sur la ligne
            Text(
                text = "Tarif appliqué :",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            PriceTierSelector(
                product = line.product,
                selectedTier = line.chosenPriceTier,
                onTierSelected = onTierSelected,
                compact = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Champ de saisie posologie par article (facultatif)
            OutlinedTextField(
                value = line.posology,
                onValueChange = onPosologyChanged,
                label = { Text("Posologie (facultatif)", fontSize = 12.sp) },
                placeholder = { Text("Ex: 1 comprimé matin et soir", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("posology_input_$lineIndex"),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(8.dp))

            // Contrôle de quantité et sous-total de la ligne
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stepper de quantité (cible tactile 48dp accessible, visuel compact 32dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = { onQuantityChanged(line.quantity - 1) }) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Diminuer", modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = "${line.quantity}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(onClick = { onQuantityChanged(line.quantity + 1) }) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Augmenter",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Sous-total de la ligne en Ariary
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatAriary(line.lineTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${line.quantity} x ${Formatters.formatAriary(line.unitPrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
