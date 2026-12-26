package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.RemoveShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ProductEntity

@Composable
fun EditProductDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onSave: (libele: String, quantite: Int, prix: Long, prix2: Long, prix3: Long) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var libele by remember { mutableStateOf(product.libele) }
    var quantiteText by remember { mutableStateOf(product.quantite.toString()) }
    var prixText by remember { mutableStateOf(product.prix.toString()) }
    var prix2Text by remember { mutableStateOf(product.prix2.toString()) }
    var prix3Text by remember { mutableStateOf(product.prix3.toString()) }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Titre
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (product.id == 0L) Icons.Default.Inventory else Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (product.id == 0L) "Nouveau Produit" else "Modifier le Produit",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Libellé
                OutlinedTextField(
                    value = libele,
                    onValueChange = { libele = it },
                    label = { Text("Libellé / Désignation *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_product_libele")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Quantité en stock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quantiteText,
                        onValueChange = { quantiteText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Quantité en stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_product_quantite")
                    )

                    // Bouton pour vider / supprimer la quantité disponible ("on supprime les quantités disponibles")
                    OutlinedButton(
                        onClick = { quantiteText = "0" },
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Text("Vider stock (0)")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Tarifs en Ariary (MGA)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Prix 1
                OutlinedTextField(
                    value = prixText,
                    onValueChange = { prixText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Prix 1 (Principal) *") },
                    suffix = { Text("Ar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_product_prix1")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Prix 2
                OutlinedTextField(
                    value = prix2Text,
                    onValueChange = { prix2Text = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Prix 2 (Intermédiaire / Gros)") },
                    suffix = { Text("Ar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_product_prix2")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Prix 3
                OutlinedTextField(
                    value = prix3Text,
                    onValueChange = { prix3Text = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Prix 3 (Préférentiel / Spécial)") },
                    suffix = { Text("Ar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_product_prix3")
                )

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(16.dp))

                // Boutons d'action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (product.id != 0L && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true }
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Supprimer le produit",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TextButton(onClick = onDismiss) {
                        Text("Annuler")
                    }

                    Button(
                        onClick = {
                            val qte = quantiteText.toIntOrNull() ?: 0
                            val p1 = prixText.toLongOrNull() ?: 0L
                            val p2 = prix2Text.toLongOrNull() ?: p1
                            val p3 = prix3Text.toLongOrNull() ?: p1
                            onSave(libele, qte, p1, p2, p3)
                        },
                        enabled = libele.isNotBlank(),
                        modifier = Modifier.testTag("save_product_button")
                    ) {
                        Text("Enregistrer")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Supprimer le produit ?") },
            text = { Text("Êtes-vous sûr de vouloir supprimer définitivement \"${product.libele}\" du catalogue ?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDismiss()
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}
