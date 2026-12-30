@file:OptIn(ExperimentalMaterial3Api::class)

package com.agenda.clienti.presentation.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.agenda.clienti.domain.model.Client
import com.agenda.clienti.presentation.viewmodel.ClientViewModel
import com.agenda.clienti.utils.getContactInfo
import com.agenda.clienti.utils.PhoneUtils
import kotlinx.coroutines.launch

@Composable
fun ClientListScreen(
    navController: NavController,
    clientViewModel: ClientViewModel,
    selectMode: Boolean = false,
    onClientSelected: (Client) -> Unit = {}
) {
    val context = LocalContext.current
    val clients by clientViewModel.clients.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    
    var newName by remember { mutableStateOf("") }
    var newSmsName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val filteredClients = remember(clients, searchQuery) {
        if (searchQuery.isBlank()) {
            clients
        } else {
            val q = searchQuery.trim().lowercase()
            clients.filter { client ->
                client.name.lowercase().contains(q) ||
                    client.smsName.lowercase().contains(q) ||
                    client.phone.lowercase().contains(q)
            }
        }
    }

    // Selettore contatti Android
    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            data?.data?.let { contactUri ->
                val contactInfo = getContactInfo(context.contentResolver, contactUri)
                if (contactInfo != null) {
                    val (name, phone) = contactInfo
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        val exists = clients.any { PhoneUtils.normalizePhone(it.phone) == PhoneUtils.normalizePhone(phone) }
                        if (!exists) {
                            clientViewModel.addClient(
                                Client(
                                    name = name,
                                    smsName = name,
                                    phone = phone
                                )
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar("Contatto '$name' aggiunto")
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Numero ${PhoneUtils.sanitizePhone(phone)} già presente in rubrica")
                            }
                        }
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Contatto senza nome o numero di telefono")
                        }
                    }
                } else {
                    scope.launch {
                        snackbarHostState.showSnackbar("Contatto senza numero di telefono")
                    }
                }
            }
        }
    }

    // Permessi contatti
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Permesso negato. Abilitalo dalle impostazioni.")
            }
        }
    }

    fun openContactPicker() {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }
    
    fun openEditDialog(client: Client) {
        editingClient = client
        newName = client.name
        newSmsName = client.smsName
        newPhone = client.phone
        showEditDialog = true
    }

    var clientToDelete by remember { mutableStateOf<Client?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selectMode) "Seleziona Cliente" else "Rubrica Clienti") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (!selectMode) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Nuovo Cliente")
                        }
                        IconButton(onClick = { openContactPicker() }) {
                            Icon(Icons.Default.Contacts, contentDescription = "Seleziona da rubrica")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (clients.isEmpty()) {
                EmptyClientListState(
                    onAddClient = { showAddDialog = true },
                    onImportContact = { openContactPicker() },
                    selectMode = selectMode
                )
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Cerca per nome, SMS o telefono") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Cancella ricerca"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = if (searchQuery.isBlank()) {
                                "${clients.size} clienti in rubrica"
                            } else {
                                "${filteredClients.size} di ${clients.size} clienti"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    if (filteredClients.isEmpty()) {
                        item {
                            Text(
                                text = "Nessun cliente trovato per \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            )
                        }
                    } else {
                        items(filteredClients, key = { it.id }) { client ->
                            ClientItem(
                                client = client,
                                selectMode = selectMode,
                                onSelect = {
                                    if (selectMode) {
                                        clientViewModel.selectClient(client)
                                        navController.navigateUp()
                                    }
                                },
                                onEdit = {
                                    if (!selectMode) {
                                        openEditDialog(client)
                                    }
                                },
                                onDelete = {
                                    if (!selectMode) {
                                        clientToDelete = client
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog di conferma eliminazione cliente
    if (clientToDelete != null) {
        AlertDialog(
            onDismissRequest = { clientToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Elimina cliente",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Sei sicuro di voler eliminare \"${clientToDelete?.name}\"? Questa azione non può essere annullata.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        clientToDelete?.let { client ->
                            clientViewModel.deleteClient(client.id)
                            clientToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = { clientToDelete = null }) {
                    Text("Annulla")
                }
            }
        )
    }

    // Dialog per aggiungere cliente manualmente
    if (showAddDialog) {
        var addName by remember { mutableStateOf("") }
        var addSmsName by remember { mutableStateOf("") }
        var addPhone by remember { mutableStateOf("") }

        val addPhoneDuplicate = addPhone.isNotBlank() && clients.any { PhoneUtils.normalizePhone(it.phone) == PhoneUtils.normalizePhone(addPhone) }
        val isAddFormValid = addName.isNotBlank() && addSmsName.isNotBlank() && PhoneUtils.isValidPhone(addPhone) && !addPhoneDuplicate

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                addName = ""
                addSmsName = ""
                addPhone = ""
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Nuovo cliente",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    OutlinedTextField(
                        value = addName,
                        onValueChange = { addName = it },
                        label = { Text("Nome *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    OutlinedTextField(
                        value = addSmsName,
                        onValueChange = { addSmsName = it },
                        label = { Text("Nome per SMS *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        supportingText = {
                            Text(
                                text = "Nome breve da usare nei messaggi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Sms,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    OutlinedTextField(
                        value = addPhone,
                        onValueChange = { addPhone = PhoneUtils.enforcePhoneLimit(it) },
                        label = { Text("Telefono *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = (!PhoneUtils.isValidPhone(addPhone) && addPhone.isNotBlank()) || addPhoneDuplicate,
                        supportingText = {
                            if (!PhoneUtils.isValidPhone(addPhone) && addPhone.isNotBlank()) {
                                Text(
                                    text = "Numero non valido (es. 3331234567 o +393331234567)",
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (addPhoneDuplicate) {
                                Text(
                                    text = "Numero già presente in rubrica",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clientViewModel.addClient(
                            Client(
                                name = addName,
                                smsName = addSmsName,
                                phone = addPhone
                            )
                        )
                        showAddDialog = false
                    },
                    enabled = isAddFormValid
                ) {
                    Text("Salva")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    addName = ""
                    addSmsName = ""
                    addPhone = ""
                }) {
                    Text("Annulla")
                }
            }
        )
    }
    
    // Dialog per modificare cliente
    if (showEditDialog) {
        val editClient = editingClient
        if (editClient != null) {
        val editPhoneDuplicate = newPhone.isNotBlank() && clients.any { it.id != editClient.id && PhoneUtils.normalizePhone(it.phone) == PhoneUtils.normalizePhone(newPhone) }
        val isEditFormValid = newName.isNotBlank() && newSmsName.isNotBlank() && PhoneUtils.isValidPhone(newPhone) && !editPhoneDuplicate

        AlertDialog(
            onDismissRequest = {
                showEditDialog = false
                editingClient = null
                newName = ""
                newSmsName = ""
                newPhone = ""
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Modifica cliente",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nome *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    OutlinedTextField(
                        value = newSmsName,
                        onValueChange = { newSmsName = it },
                        label = { Text("Nome per SMS *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        supportingText = {
                            Text(
                                text = "Nome breve da usare nei messaggi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Sms,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = PhoneUtils.enforcePhoneLimit(it) },
                        label = { Text("Telefono *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = (!PhoneUtils.isValidPhone(newPhone) && newPhone.isNotBlank()) || editPhoneDuplicate,
                        supportingText = {
                            if (!PhoneUtils.isValidPhone(newPhone) && newPhone.isNotBlank()) {
                                Text(
                                    text = "Numero non valido (es. 3331234567 o +393331234567)",
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (editPhoneDuplicate) {
                                Text(
                                    text = "Numero già presente in rubrica",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedClient = editClient.copy(
                            name = newName,
                            smsName = newSmsName,
                            phone = newPhone
                        )
                        clientViewModel.updateClient(updatedClient)
                        showEditDialog = false
                        editingClient = null
                    },
                    enabled = isEditFormValid
                ) {
                    Text("Salva modifiche")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEditDialog = false
                    editingClient = null
                    newName = ""
                    newSmsName = ""
                    newPhone = ""
                }) {
                    Text("Annulla")
                }
            }
        )
        }
    }
}


@Composable
private fun EmptyClientListState(
    onAddClient: () -> Unit,
    onImportContact: () -> Unit,
    selectMode: Boolean,
    iconScale: Float = 1f
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Icona centrale in un contenitore circolare elevato
        Card(
            modifier = Modifier.size(96.dp),
            shape = CircleShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Contacts,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Nessun cliente in rubrica",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Aggiungi clienti dalla rubrica del telefono o manualmente",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!selectMode) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onAddClient,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Aggiungi cliente")
                }

                OutlinedButton(
                    onClick = onImportContact,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Contacts,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Seleziona da rubrica")
                }
            }
        }
    }
}

@Composable
fun ClientItem(
    client: Client,
    selectMode: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selectMode) Modifier.clickable(onClick = onSelect) else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar circolare con iniziale
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = client.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = client.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = client.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (client.smsName != client.name) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "SMS: ${client.smsName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!selectMode) {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Modifica",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Elimina",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
