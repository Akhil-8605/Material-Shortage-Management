package com.example.materialshortagemanagement

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.materialshortagemanagement.ui.theme.MaterialShortageManagementTheme
import kotlinx.coroutines.launch

class AcknowledgedRequestsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialShortageManagementTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AcknowledgedRequestsContent(onBackClick = { finish() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcknowledgedRequestsContent(onBackClick: () -> Unit = {}) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var apiKey by remember { mutableStateOf("admin;admin") } // default - change if needed
    var isLoading by remember { mutableStateOf(false) }
    var itemsList by remember { mutableStateOf(listOf<AcknowledgedItem>()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ACKNOWLEDGED REQUESTS",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Acknowledged Requests",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // API Key row + Refresh button
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API Key") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            coroutineScope.launch {
                                isLoading = true
                                try {
                                    val resp = RetrofitClient.apiService.getAcknowledgedList(
                                        RequestAcknowledgedListRequest(key = apiKey.trim())
                                    )
                                    itemsList = resp
                                    if (resp.isEmpty()) {
                                        Toast.makeText(context, "No acknowledged requests", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Fetch error: ${e.localizedMessage ?: e}", Toast.LENGTH_LONG).show()
                                } finally {
                                    isLoading = false
                                }
                            }
                        }) {
                            Text("Refresh")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Table header: AlertId | Barcode | Acknowledged By | Remark | Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
                    ) {
                        TableHeaderCellAck("Alert Id", Modifier.weight(1f))
                        TableHeaderCellAck("Barcode", Modifier.weight(1f))
                        TableHeaderCellAck("Acknowledged By", Modifier.weight(1f))
                        TableHeaderCellAck("Remark", Modifier.weight(1f))
                        TableHeaderCellAck("Actions", Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isLoading) {
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(itemsList) { item ->
                                AcknowledgedRowAck(
                                    acknowledgedItem = item,
                                    onResolveClick = { ackItem ->
                                        // open ResolveAlertActivity and pass extras
                                        val intent = Intent(context, ResolveAlertActivity::class.java).apply {
                                            putExtra("alertid", ackItem.alertid)
                                            putExtra("barcode", ackItem.barcode)
                                            putExtra("apiKey", apiKey)
                                        }
                                        context.startActivity(intent)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AcknowledgedRowAck(acknowledgedItem: AcknowledgedItem, onResolveClick: (AcknowledgedItem) -> Unit) {
    val isEven = acknowledgedItem.alertid % 2 == 0
    val background = if (isEven) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(vertical = 12.dp)
    ) {
        TableCellAck(acknowledgedItem.alertid.toString(), Modifier.weight(1f))
        TableCellAck(acknowledgedItem.barcode, Modifier.weight(1f))
        TableCellAck(acknowledgedItem.acknowledgedby ?: "None", Modifier.weight(1f))
        TableCellAck(acknowledgedItem.remark ?: "-", Modifier.weight(1f))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Button(
                onClick = { onResolveClick(acknowledgedItem) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Resolve")
            }
        }
    }
}

/**
 * Unique header/cell composables for this file only (names end with "Ack").
 * This prevents overload/ambiguity errors with same-named functions in other files.
 */
@Composable
fun TableHeaderCellAck(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(12.dp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        fontSize = 14.sp
    )
}

@Composable
fun TableCellAck(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(12.dp),
        textAlign = TextAlign.Center,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurface
    )
}
