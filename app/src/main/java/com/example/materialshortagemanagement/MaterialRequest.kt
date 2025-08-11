package com.example.materialshortagemanagement

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.materialshortagemanagement.ui.theme.MaterialShortageManagementTheme
import kotlinx.coroutines.launch

private const val PREFS_NAME = "MSM_PREFS"
private const val KEY_DEVICE_ID = "device_id"

class MaterialRequest : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialShortageManagementTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MaterialRequestContent(onBackClick = { finish() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialRequestContent(onSubmitClick: () -> Unit = {}, onBackClick: () -> Unit = {}) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // read device id from SharedPreferences
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    var savedDeviceId by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        savedDeviceId = prefs.getString(KEY_DEVICE_ID, "") ?: ""
    }

    var materialBarcode by remember { mutableStateOf("") }
    var partInfo by remember { mutableStateOf("") } // will be populated from API
    var threshold by remember { mutableStateOf("") }
    var storeLocation by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var remark by remember { mutableStateOf("") }

    // API key field (format in example: "admin;adminpass")
    var apiKey by remember { mutableStateOf("admin;adminpass") }

    val priorityOptions = listOf("High", "Medium", "Low", "Urgent")
    var expanded by remember { mutableStateOf(false) }
    var selectedPriority by remember { mutableStateOf(priorityOptions[0]) }

    var isLoadingFetch by remember { mutableStateOf(false) }
    var isLoadingRaise by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "MATERIAL REQUEST",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Fill in the request details",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // show saved device id (readonly) so user knows which device is used
                    if (savedDeviceId.isBlank()) {
                        Text(
                            text = "Device ID not found. Please login first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = "Device ID: $savedDeviceId",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Barcode input
                    OutlinedTextField(
                        value = materialBarcode,
                        onValueChange = { materialBarcode = it },
                        label = { Text("Material Barcode") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Fetch details button
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (isLoadingFetch) {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp))
                        } else {
                            Button(onClick = {
                                // Validate inputs and saved device id
                                if (savedDeviceId.isBlank()) {
                                    Toast.makeText(context, "Device ID missing — please login", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (materialBarcode.isBlank()) {
                                    Toast.makeText(context, "Enter barcode", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                coroutineScope.launch {
                                    isLoadingFetch = true
                                    try {
                                        val request = ValidateBarcodeRequest(
                                            deviceid = savedDeviceId,
                                            barcode = materialBarcode.trim()
                                        )
                                        val response = RetrofitClient.apiService.validateBarcode(request)

                                        if (response.message?.equals("success", true) == true) {
                                            // populate fields with API response safely (null-coalesce)
                                            partInfo = listOfNotNull(response.name, response.part_number)
                                                .joinToString(" / ")
                                            threshold = response.threshould ?: ""
                                            storeLocation = response.store_location ?: ""
                                            quantity = response.qty_available ?: ""
                                            Toast.makeText(context, "Details fetched", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Failed: ${response.message ?: "Unknown"}", Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Fetch error: ${e.localizedMessage ?: e.toString()}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isLoadingFetch = false
                                    }
                                }
                            }) {
                                Text("Fetch Details")
                            }
                        }
                    }

                    // Fields populated by the fetch
                    OutlinedTextField(
                        value = partInfo,
                        onValueChange = { partInfo = it },
                        label = { Text("Part Info (name / part number)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it },
                        label = { Text("Threshold") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = storeLocation,
                        onValueChange = { storeLocation = it },
                        label = { Text("Store Location") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Qty Available") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Priority dropdown
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedPriority,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Priority") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            priorityOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        selectedPriority = option
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text("Remark") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // API Key input (format: "user;pass") - required by raiserequest endpoint
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key (user;pass)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Submit (raise request) button
                    if (isLoadingRaise) {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    } else {
                        Button(
                            onClick = {
                                // Basic validation
                                if (apiKey.isBlank() || materialBarcode.isBlank()) {
                                    Toast.makeText(context, "API Key and barcode are required", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                coroutineScope.launch {
                                    isLoadingRaise = true
                                    try {
                                        val body = RaiseRequestRequest(
                                            key = apiKey.trim(),
                                            code = materialBarcode.trim(),
                                            priority = selectedPriority,
                                            remark = remark.trim()
                                        )
                                        val response = RetrofitClient.apiService.raiseRequest(body)
                                        if (response.message?.equals("success", true) == true) {
                                            Toast.makeText(context, "Request raised successfully", Toast.LENGTH_SHORT).show()
                                            // Optionally clear fields or navigate back
                                            (context as? Activity)?.finish()
                                        } else {
                                            Toast.makeText(context, "Failed: ${response.message ?: "Unknown"}", Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Raise error: ${e.localizedMessage ?: e.toString()}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isLoadingRaise = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Submit Request", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MaterialRequestPreview() {
    MaterialShortageManagementTheme {
        MaterialRequestContent()
    }
}
