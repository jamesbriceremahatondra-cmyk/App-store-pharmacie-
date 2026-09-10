package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ProductEntity
import com.example.util.Formatters

private const val SAMPLE_REAL_DATA = """libele	quantite	prix	prix2	prix3
ACT 6-13 ans	7	1300	1400	1000
ACT Ad	1	2500	2800	1700
Albenda 400mg	422	1200	1500	1039
Alerid sp 30ml	0	5000	6000	2300
Allopirunol	565	300	400	162
Consultation	1	13000	13000	1
Amino 100mg	0	100	200	17
Amoxy 250mg sp	17	5890	6000	2640
Amoxy 500mg	1645	280	350	193
Amoxyclanic 625mg	286	1600	1900	824
Ampi 500mg	4170	300	350	141
Anti-Acid cp	4028	450	550	177
Apdyl-H sp	81	18000	18500	12500
Azithromicyne 500mg cp	231	4300	4500	2360"""

@Composable
fun ImportExcelDialog(
    onDismiss: () -> Unit,
    onParseText: (String) -> Unit,
    onParseFileUri: (Uri) -> Unit,
    onConfirmImport: (replaceAll: Boolean) -> Unit,
    previewProducts: List<ProductEntity>?,
    errorMessage: String?
) {
    var selectedInputMethod by remember { mutableIntStateOf(0) } // 0: Fichier, 1: Coller texte
    var pastedText by remember { mutableStateOf("") }
    var replaceAll by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onParseFileUri(uri)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Importer Fichier Excel",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Mettez à jour le catalogue avec les colonnes : libele, quantite, prix, prix2, prix3",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (previewProducts == null) {
                    // Onglets : Fichier Excel (.xlsx/.csv) ou Coller texte
                    TabRow(selectedTabIndex = selectedInputMethod) {
                        Tab(
                            selected = selectedInputMethod == 0,
                            onClick = { selectedInputMethod = 0 },
                            text = { Text("Sélectionner Fichier") },
                            icon = { Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedInputMethod == 1,
                            onClick = { selectedInputMethod = 1 },
                            text = { Text("Coller Texte / Tableau") },
                            icon = { Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedInputMethod == 0) {
                        // Sélection de fichier
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(42.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Formats acceptés : .xlsx, .csv, .tsv, .txt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        filePickerLauncher.launch(
                                            arrayOf(
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "application/vnd.ms-excel",
                                                "text/csv",
                                                "text/tab-separated-values",
                                                "text/plain",
                                                "*/*"
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("choose_excel_file_button")
                                ) {
                                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Choisir un fichier")
                                }
                            }
                        }
                    } else {
                        // Coller du texte
                        Column {
                            OutlinedTextField(
                                value = pastedText,
                                onValueChange = { pastedText = it },
                                label = { Text("Collez vos lignes Excel ou CSV ici") },
                                placeholder = { Text("libele\tquantite\tprix\tprix2\tprix3...") },
                                minLines = 4,
                                maxLines = 8,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pasted_excel_text")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        pastedText = SAMPLE_REAL_DATA
                                        onParseText(SAMPLE_REAL_DATA)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Exemple réel", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = { onParseText(pastedText) },
                                    enabled = pastedText.isNotBlank(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Analyser")
                                }
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    // Aperçu des produits détectés avant confirmation
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${previewProducts.size} produits détectés",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = { onParseText("") }) {
                                Text("Changer")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Mini tableau aperçu
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ) {
                            LazyColumn(modifier = Modifier.padding(8.dp)) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Produit", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(2f))
                                        Text("Qte", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                        Text("Prix 1", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.5f))
                                        Text("Prix 2", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.5f))
                                        Text("Prix 3", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.5f))
                                    }
                                    HorizontalDivider()
                                }
                                items(previewProducts) { p ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(p.libele, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(2f))
                                        Text("${p.quantite}", fontSize = 11.sp, modifier = Modifier.weight(1f))
                                        Text(Formatters.formatAriary(p.prix), fontSize = 11.sp, modifier = Modifier.weight(1.5f))
                                        Text(Formatters.formatAriary(p.prix2), fontSize = 11.sp, modifier = Modifier.weight(1.5f))
                                        Text(Formatters.formatAriary(p.prix3), fontSize = 11.sp, modifier = Modifier.weight(1.5f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Options d'importation
                        Text(
                            text = "Mode d'importation :",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = !replaceAll,
                                onClick = { replaceAll = false }
                            )
                            Text(
                                text = "Mettre à jour et ajouter (Fusionner)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = replaceAll,
                                onClick = { replaceAll = true }
                            )
                            Text(
                                text = "Remplacer tout le catalogue",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Boutons de validation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Annuler")
                            }

                            Button(
                                onClick = { onConfirmImport(replaceAll) },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("confirm_import_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Importer dans SQL")
                            }
                        }
                    }
                }
            }
        }
    }
}
