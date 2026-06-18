package com.example.pdftoepub.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  intentPdfUri: Uri?,
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel(),
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsState()
  val tasks = (uiState as? MainScreenUiState.Success)?.tasks ?: emptyList()

  var searchQuery by remember { mutableStateOf("") }
  var showRenameDialogForTask by remember { mutableStateOf<ConversionTask?>(null) }
  var renameText by remember { mutableStateOf("") }

  var showSettingsDialog by remember { mutableStateOf(false) }

  val showManual by viewModel.showManual.collectAsState()
  var showManualDialog by remember { mutableStateOf(false) }

  // Show manual if enabled on startup
  LaunchedEffect(showManual) {
    if (showManual) {
      showManualDialog = true
    }
  }

  // Load conversion history on start
  LaunchedEffect(Unit) {
    viewModel.loadHistory(context)
  }

  // Handle PDF intent if launched with one
  LaunchedEffect(intentPdfUri) {
    if (intentPdfUri != null) {
      viewModel.addPdfFiles(context, listOf(intentPdfUri))
    }
  }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments()
  ) { uris ->
    if (uris != null && uris.isNotEmpty()) {
      viewModel.addPdfFiles(context, uris)
    }
  }

  // Filter tasks based on search query
  val filteredTasks = remember(tasks, searchQuery) {
    if (searchQuery.isBlank()) {
      tasks
    } else {
      tasks.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "PDF to EPUB Converter",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge
          )
        },
        actions = {
          IconButton(onClick = { showSettingsDialog = true }) {
            Icon(Icons.Default.Settings, contentDescription = "Settings")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
      )
    },
    modifier = modifier.fillMaxSize()
  ) { paddingValues ->
    Box(
      modifier = Modifier
          .fillMaxSize()
          .padding(paddingValues)
    ) {
      if (tasks.isEmpty()) {
        EmptyStateView(
          onSelectPdfClick = {
            pdfPickerLauncher.launch(arrayOf(
              "application/pdf",
              "text/plain",
              "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            ))
          }
        )
      } else {
        Column(
          modifier = Modifier
              .fillMaxSize()
              .padding(16.dp)
        ) {
          // Action controls at the top
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Button(
              onClick = {
                pdfPickerLauncher.launch(arrayOf(
                  "application/pdf",
                  "text/plain",
                  "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                ))
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary
              )
            ) {
              Icon(Icons.Default.Add, contentDescription = "Add Documents")
              Spacer(Modifier.width(8.dp))
              Text("Add Documents")
            }

            IconButton(
              onClick = { viewModel.clearTasks(context) }
            ) {
              Icon(
                imageVector = Icons.Default.ClearAll,
                contentDescription = "Clear All Tasks",
                tint = MaterialTheme.colorScheme.error
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Search Bar
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search history...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
          )

          Spacer(modifier = Modifier.height(16.dp))

          // List of conversion tasks
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            items(filteredTasks, key = { it.id }) { task ->
              TaskItemRow(
                task = task,
                onOpenClick = { openEpubFile(context, task.outputUri) },
                onOpenLocationClick = { openFolderLocation(context, viewModel.customOutputFolderUri.value) },
                onShareClick = { shareEpubFile(context, task.outputUri) },
                onRenameClick = {
                  renameText = task.name.substringBeforeLast(".")
                  showRenameDialogForTask = task
                },
                onCancelClick = { viewModel.cancelConversion(task.id) },
                onDeleteClick = { viewModel.removeTask(context, task.id) }
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Main conversion controls at the bottom
          val hasPending = tasks.any { !it.isRunning && !it.isCompleted }
          val hasCompleted = tasks.any { it.isCompleted && it.outputUri != null }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Button(
              onClick = { viewModel.startConversions(context) },
              enabled = hasPending,
              modifier = Modifier.weight(1f),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
              )
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = "Convert")
              Spacer(Modifier.width(8.dp))
              Text("Convert All")
            }

            AnimatedVisibility(
              visible = hasCompleted,
              modifier = Modifier.weight(1f),
              enter = fadeIn(),
              exit = fadeOut()
            ) {
              Button(
                onClick = {
                  val completedUris = tasks.filter { it.isCompleted && it.outputUri != null }
                      .mapNotNull { it.outputUri }
                  shareMultipleEpubFiles(context, completedUris)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.tertiary
                )
              ) {
                Icon(Icons.Default.Share, contentDescription = "Share All")
                Spacer(Modifier.width(8.dp))
                Text("Share All")
              }
            }
          }
        }
      }
    }

    // Rename dialog
    if (showRenameDialogForTask != null) {
      AlertDialog(
        onDismissRequest = { showRenameDialogForTask = null },
        title = { Text("Rename File") },
        text = {
          OutlinedTextField(
            value = renameText,
            onValueChange = { renameText = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Enter new name") }
          )
        },
        confirmButton = {
          Button(
            onClick = {
              showRenameDialogForTask?.let { task ->
                viewModel.renameTask(context, task.id, renameText)
              }
              showRenameDialogForTask = null
            }
          ) {
            Text("Rename")
          }
        },
        dismissButton = {
          TextButton(onClick = { showRenameDialogForTask = null }) {
            Text("Cancel")
          }
        }
      )
    }

    // Instruction Manual Dialog
    if (showManualDialog) {
      AlertDialog(
        onDismissRequest = { showManualDialog = false },
        title = { Text("Instruction Manual") },
        text = {
          Text(
            "Welcome to PDF to EPUB Converter!\n\n" +
            "1. Tap 'Add Documents' or 'Select PDF Files' to select PDF, TXT, or DOCX files from your device.\n" +
            "2. Tap 'Convert All' to start converting all pending documents.\n" +
            "3. Converted files will be saved in your Downloads/pdf2epub/epub folder (or your selected custom folder).\n" +
            "4. Tap the 'Open' icon to read your EPUB with an e-book reader, or use the menu to Share, Rename, or Delete.\n" +
            "5. Tap the Settings (gear) icon in the top right to customize your theme, launcher icon, or set a custom output folder."
          )
        },
        confirmButton = {
          Button(
            onClick = { showManualDialog = false }
          ) {
            Text("Okay")
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              viewModel.setShowManual(context, false)
              showManualDialog = false
            }
          ) {
            Text("Never show further")
          }
        }
      )
    }

    // Settings Dialog
    if (showSettingsDialog) {
      val themeMode by viewModel.themeMode.collectAsState()
      val useFolderIcon by viewModel.useFolderIcon.collectAsState()
      val customOutputFolderUri by viewModel.customOutputFolderUri.collectAsState()

      val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
      ) { uri ->
        if (uri != null) {
          viewModel.setCustomOutputFolder(context, uri)
        }
      }

      AlertDialog(
        onDismissRequest = { showSettingsDialog = false },
        title = { Text("Settings") },
        text = {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            // Theme selection
            Text("Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Column(
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (value, label) ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                      .fillMaxWidth()
                      .clickable { viewModel.setThemeMode(context, value) }
                      .padding(vertical = 4.dp)
                ) {
                  RadioButton(
                    selected = themeMode == value,
                    onClick = { viewModel.setThemeMode(context, value) }
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(label, style = MaterialTheme.typography.bodyMedium)
                }
              }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // App Icon selection
            Text("App Icon", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth()
            ) {
              Text("Use Premium Folder Icon", modifier = Modifier.weight(1f))
              Switch(
                checked = useFolderIcon,
                onCheckedChange = { viewModel.setUseFolderIcon(context, it) }
              )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Custom Output Folder
            Text("Output Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = if (customOutputFolderUri != null) {
                val uri = Uri.parse(customOutputFolderUri)
                uri.path ?: "Custom Folder"
              } else {
                "Default (Downloads/pdf2epub/epub)"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = { folderPickerLauncher.launch(null) },
                modifier = Modifier.weight(1f)
              ) {
                Text("Choose Folder")
              }
              if (customOutputFolderUri != null) {
                TextButton(
                  onClick = { viewModel.clearCustomOutputFolder(context) }
                ) {
                  Text("Reset")
                }
              }
            }
          }
        },
        confirmButton = {
          Button(onClick = { showSettingsDialog = false }) {
            Text("Close")
          }
        }
      )
    }
  }
}

@Composable
fun EmptyStateView(
  onSelectPdfClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
        .fillMaxSize()
        .padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Card(
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
      ),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Folder,
          contentDescription = "Document Icon",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(64.dp)
        )
        Text(
          text = "No document files selected",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
          text = "Select one or multiple files (PDF, TXT, or DOCX) to convert them to EPUB format. Converted files are saved in the public Downloads/pdf2epub folder.",
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        Button(
          onClick = onSelectPdfClick,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Select PDF Files")
        }
      }
    }
  }
}

@Composable
fun TaskItemRow(
  task: ConversionTask,
  onOpenClick: () -> Unit,
  onOpenLocationClick: () -> Unit,
  onShareClick: () -> Unit,
  onRenameClick: () -> Unit,
  onCancelClick: () -> Unit,
  onDeleteClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showMenu by remember { mutableStateOf(false) }

  Card(
    modifier = modifier.fillMaxWidth(),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface
    )
  ) {
    Column(
      modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Left details column
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = task.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(4.dp))
          
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = task.status,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              color = if (task.error != null) {
                MaterialTheme.colorScheme.error
              } else if (task.isCompleted) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              }
            )
            
            if (task.pageCount > 0 || task.fileSize.isNotEmpty()) {
              Text(
                text = "•",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
              )
              val metaText = buildString {
                if (task.pageCount > 0) append("${task.pageCount} pgs")
                if (task.fileSize.isNotEmpty()) {
                  if (isNotEmpty()) append(" | ")
                  append(task.fileSize)
                }
              }
              Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right actions column
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.End
        ) {
          if (task.isRunning) {
            IconButton(
              onClick = onCancelClick,
              modifier = Modifier.size(40.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancel",
                tint = MaterialTheme.colorScheme.error
              )
            }
          } else {
            if (task.isCompleted && task.outputUri != null) {
              IconButton(
                onClick = onOpenClick,
                modifier = Modifier.size(40.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.OpenInNew,
                  contentDescription = "Open EPUB",
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            }

            Box {
              IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.size(40.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.MoreVert,
                  contentDescription = "More Options",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
              ) {
                if (task.isCompleted && task.outputUri != null) {
                  DropdownMenuItem(
                    text = { Text("Open Location") },
                    leadingIcon = { Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(20.dp)) },
                    onClick = {
                      showMenu = false
                      onOpenLocationClick()
                    }
                  )
                  DropdownMenuItem(
                    text = { Text("Share") },
                    leadingIcon = { Icon(Icons.Default.Share, null, modifier = Modifier.size(20.dp)) },
                    onClick = {
                      showMenu = false
                      onShareClick()
                    }
                  )
                }
                
                DropdownMenuItem(
                  text = { Text("Rename") },
                  leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(20.dp)) },
                  onClick = {
                    showMenu = false
                    onRenameClick()
                  }
                )

                DropdownMenuItem(
                  text = { Text("Delete") },
                  leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(20.dp)) },
                  onClick = {
                    showMenu = false
                    onDeleteClick()
                  }
                )
              }
            }
          }
        }
      }

      if (task.isRunning || (task.progress > 0f && !task.isCompleted)) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          LinearProgressIndicator(
            progress = { task.progress },
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${(task.progress * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
          )
        }
      }

      if (task.error != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Error: ${task.error}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error
        )
      }
    }
  }
}

fun openEpubFile(context: Context, uri: Uri?) {
  if (uri == null) return
  val contentUri = if (uri.scheme == "file") {
    val path = uri.path ?: return
    FileProvider.getUriForFile(
      context,
      "com.example.pdftoepub.fileprovider",
      File(path)
    )
  } else {
    uri
  }
  val intent = Intent(Intent.ACTION_VIEW).apply {
    setDataAndType(contentUri, "application/epub+zip")
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (e: Exception) {
    Toast.makeText(context, "No EPUB reader application found on this device", Toast.LENGTH_SHORT).show()
  }
}

fun openFolderLocation(context: Context, customFolderUriString: String?) {
  val intent = Intent(Intent.ACTION_VIEW).apply {
    if (customFolderUriString != null) {
      setDataAndType(Uri.parse(customFolderUriString), "vnd.android.document/directory")
    } else {
      val primaryUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload%2Fpdf2epub%2Fepub")
      setDataAndType(primaryUri, "vnd.android.document/directory")
    }
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (e: Exception) {
    try {
      val downloadsUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload")
      val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(downloadsUri, "vnd.android.document/directory")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(fallbackIntent)
    } catch (e2: Exception) {
      Toast.makeText(context, "Saved in Download/pdf2epub/epub", Toast.LENGTH_LONG).show()
    }
  }
}

fun shareEpubFile(context: Context, uri: Uri?) {
  if (uri == null) return
  val contentUri = if (uri.scheme == "file") {
    val path = uri.path ?: return
    FileProvider.getUriForFile(
      context,
      "com.example.pdftoepub.fileprovider",
      File(path)
    )
  } else {
    uri
  }
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "application/epub+zip"
    putExtra(Intent.EXTRA_STREAM, contentUri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(Intent.createChooser(intent, "Share EPUB File"))
}

fun shareMultipleEpubFiles(context: Context, uris: List<Uri>) {
  if (uris.isEmpty()) return
  val contentUris = ArrayList<Uri>()
  for (uri in uris) {
    val contentUri = if (uri.scheme == "file") {
      val path = uri.path ?: continue
      FileProvider.getUriForFile(
        context,
        "com.example.pdftoepub.fileprovider",
        File(path)
      )
    } else {
      uri
    }
    contentUris.add(contentUri)
  }
  if (contentUris.isEmpty()) return
  val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
    type = "application/epub+zip"
    putParcelableArrayListExtra(Intent.EXTRA_STREAM, contentUris)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(Intent.createChooser(intent, "Share EPUB Files"))
}
