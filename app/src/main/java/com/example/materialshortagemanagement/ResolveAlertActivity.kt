package com.example.materialshortagemanagement

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.materialshortagemanagement.ui.theme.MaterialShortageManagementTheme
import kotlinx.coroutines.launch

class ResolveAlertActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val alertid = intent?.getIntExtra("alertid", -1) ?: -1
        val barcode = intent?.getStringExtra("barcode") ?: ""
        val apiKey = intent?.getStringExtra("apiKey") ?: "admin;adminpass"

        setContent {
            MaterialShortageManagementTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ResolveAlertContent(alertid = alertid, barcode = barcode, apiKey = apiKey, onCancel = { finish() }, onResolved = { finish() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResolveAlertContent(alertid: Int, barcode: String, apiKey: String, onCancel: () -> Unit, onResolved: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val statusOptions = listOf("-- Select --", "Resolved", "Acknowledged", "In Progress")
    var expanded by remember { mutableStateOf(false) }
    var selectedStatus by remember { mutableStateOf(statusOptions[0]) }
    var remark by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Resolve Alert", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
            })
    }) { paddingValues ->
        Column(modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            OutlinedTextField(
                value = barcode,
                onValueChange = {},
                label = { Text("Barcode UID") },
                readOnly = true,
                modifier = Modifier.fillMaxWidth()
            )

            // status dropdown
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    value = selectedStatus,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select Status") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    statusOptions.forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = {
                            selectedStatus = option
                            expanded = false
                        })
                    }
                }
            }

            OutlinedTextField(
                value = remark,
                onValueChange = { remark = it },
                label = { Text("Remark") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    if (selectedStatus == "-- Select --") {
                        Toast.makeText(context, "Please select a status", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    coroutineScope.launch {
                        isSubmitting = true
                        try {
                            val body = CloseRequestRequest(
                                key = apiKey,
                                alertid = alertid,
                                status = selectedStatus,
                                remark = remark
                            )
                            val resp = RetrofitClient.apiService.closeRequest(body)
                            if (resp.message?.equals("success", true) == true) {
                                Toast.makeText(context, "Closed successfully", Toast.LENGTH_SHORT).show()
                                onResolved()
                            } else {
                                Toast.makeText(context, "Failed: ${resp.message ?: "Unknown"}", Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.localizedMessage ?: e.toString()}", Toast.LENGTH_LONG).show()
                        } finally {
                            isSubmitting = false
                        }
                    }
                }) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text("Submit")
                    }
                }

                OutlinedButton(onClick = onCancel) {
                    Text("Cancel")
                }
            }
        }
    }
}
