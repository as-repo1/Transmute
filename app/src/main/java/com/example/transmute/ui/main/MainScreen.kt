package com.example.transmute.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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

  var activeTab by remember { mutableStateOf("documents") } // documents, images

  var searchQuery by remember { mutableStateOf("") }
  var showRenameDialogForTask by remember { mutableStateOf<ConversionTask?>(null) }
  var renameText by remember { mutableStateOf("") }

  var showSettingsDialog by remember { mutableStateOf(false) }

  val showManual by viewModel.showManual.collectAsState()
  var showManualDialog by remember { mutableStateOf(false) }

  LaunchedEffect(showManual) {
    if (showManual) {
      showManualDialog = true
    }
  }

  LaunchedEffect(Unit) {
    viewModel.loadHistory(context)
  }

  LaunchedEffect(intentPdfUri) {
    if (intentPdfUri != null) {
      val type = context.contentResolver.getType(intentPdfUri) ?: ""
      val isImage = type.startsWith("image/") || 
                    intentPdfUri.path?.endsWith(".jpg", ignoreCase = true) == true ||
                    intentPdfUri.path?.endsWith(".jpeg", ignoreCase = true) == true ||
                    intentPdfUri.path?.endsWith(".png", ignoreCase = true) == true ||
                    intentPdfUri.path?.endsWith(".webp", ignoreCase = true) == true
      if (isImage) {
        activeTab = "images"
        viewModel.setImageUri(intentPdfUri)
      } else {
        activeTab = "documents"
        viewModel.addPdfFiles(context, listOf(intentPdfUri))
      }
    }
  }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments()
  ) { uris ->
    if (uris.isNotEmpty()) {
      viewModel.addPdfFiles(context, uris)
    }
  }

  val filteredTasks = remember(tasks, searchQuery) {
    if (searchQuery.isBlank()) {
      tasks
    } else {
      tasks.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
  }

  val backgroundBrush = androidx.compose.ui.graphics.Brush.linearGradient(
    colors = listOf(
      MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
      MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
    )
  )

  Scaffold(
    containerColor = androidx.compose.ui.graphics.Color.Transparent,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Transmute",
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
          containerColor = androidx.compose.ui.graphics.Color.Transparent,
          titleContentColor = MaterialTheme.colorScheme.onBackground
        )
      )
    },
    bottomBar = {
      NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        tonalElevation = 0.dp
      ) {
        NavigationBarItem(
          selected = activeTab == "documents",
          onClick = { activeTab = "documents" },
          icon = { Icon(Icons.Default.Description, contentDescription = "Documents") },
          label = { Text("Documents") }
        )
        NavigationBarItem(
          selected = activeTab == "images",
          onClick = { activeTab = "images" },
          icon = { Icon(Icons.Default.Image, contentDescription = "Images") },
          label = { Text("Image Suite") }
        )
      }
    },
    modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .background(backgroundBrush)
  ) { paddingValues ->
    Box(
      modifier = Modifier
          .fillMaxSize()
          .padding(paddingValues)
    ) {
      if (activeTab == "documents") {
        // --- Document Converter Tab ---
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
                  onDeleteClick = { viewModel.removeTask(context, task.id) },
                  onFormatChange = { newFormat -> viewModel.setTargetFormat(task.id, newFormat) }
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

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
      } else {
        // --- Image Suite Tab ---
        ImageSuiteView(viewModel = viewModel)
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
            "Welcome to Transmute!\n\n" +
            "1. Tap 'Add Documents' to select PDF, TXT, or DOCX files.\n" +
            "2. Under pending documents, choose your target format (EPUB, PDF, or DOCX) where supported.\n" +
            "3. Tap 'Convert All' to start converting.\n" +
            "4. Go to the 'Image Suite' tab to crop, resize, and compress images down to custom target file sizes (e.g. 200 KB) in JPEG, PNG, or WEBP formats.\n" +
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
      val accentTheme by viewModel.accentTheme.collectAsState()
      val defaultImageFormat by viewModel.defaultImageFormat.collectAsState()
      val defaultImageSizeKb by viewModel.defaultImageSizeKb.collectAsState()
      val autoOpenFiles by viewModel.autoOpenFiles.collectAsState()

      val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
      ) { uri ->
        if (uri != null) {
          viewModel.setCustomOutputFolder(context, uri)
        }
      }

      AlertDialog(
        onDismissRequest = { showSettingsDialog = false },
        title = { 
          Text(
            text = "Advanced Settings", 
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge
          ) 
        },
        text = {
          Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            // --- APPEARANCE SECTION ---
            Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            // Accent Color Dots Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Accent Color Palette", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                listOf(
                  "violet" to androidx.compose.ui.graphics.Color(0xFF9D66FF),
                  "cyan" to androidx.compose.ui.graphics.Color(0xFF00E5FF),
                  "gold" to androidx.compose.ui.graphics.Color(0xFFFFB300),
                  "emerald" to androidx.compose.ui.graphics.Color(0xFF00E676)
                ).forEach { (themeId, color) ->
                  Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                          width = if (accentTheme == themeId) 2.5.dp else 1.dp,
                          color = if (accentTheme == themeId) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f),
                          shape = CircleShape
                        )
                        .clickable { viewModel.setAccentTheme(context, themeId) },
                    contentAlignment = Alignment.Center
                  ) {
                    if (accentTheme == themeId) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.Black,
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  }
                }
              }
            }

            // Theme selection
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Theme Mode", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (value, label) ->
                  Button(
                    onClick = { viewModel.setThemeMode(context, value) },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = if (themeMode == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                      contentColor = if (themeMode == value) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                  ) {
                    Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                  }
                }
              }
            }

            // Premium Icon toggle
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Premium App Icon", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text("Use folder icon instead of standard bird", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(
                checked = useFolderIcon,
                onCheckedChange = { viewModel.setUseFolderIcon(context, it) }
              )
            }

            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)))

            // --- CONVERSION DEFAULTS ---
            Text("Image Suite Defaults", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Default Output Format", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                listOf("JPEG", "JPG", "PNG", "WEBP").forEach { fmt ->
                  Button(
                    onClick = { viewModel.setDefaultImageFormat(context, fmt) },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = if (defaultImageFormat == fmt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                      contentColor = if (defaultImageFormat == fmt) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                  ) {
                    Text(fmt, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                  }
                }
              }
            }

            OutlinedTextField(
              value = defaultImageSizeKb,
              onValueChange = { viewModel.setDefaultImageSizeKb(context, it.filter { char -> char.isDigit() }) },
              label = { Text("Default Size (KB)") },
              placeholder = { Text("Optional: e.g. 200") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              suffix = { Text("KB") }
            )

            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)))

            // --- FILE AUTOMATION ---
            Text("Automation & Storage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Open Files", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text("Automatically view file upon successful conversion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(
                checked = autoOpenFiles,
                onCheckedChange = { viewModel.setAutoOpenFiles(context, it) }
              )
            }

            // Output location chooser
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Default Output Directory", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
              Text(
                text = if (customOutputFolderUri != null) {
                  val uri = Uri.parse(customOutputFolderUri)
                  uri.path ?: "Custom Folder"
                } else {
                  "Downloads/Transmute/documents"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = { folderPickerLauncher.launch(null) },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(8.dp)
                ) {
                  Text("Change Folder", style = MaterialTheme.typography.labelMedium)
                }
                if (customOutputFolderUri != null) {
                  TextButton(
                    onClick = { viewModel.clearCustomOutputFolder(context) }
                  ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)))

            // --- MAINTENANCE ---
            Text("Maintenance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            OutlinedButton(
              onClick = { 
                viewModel.clearTasks(context)
                Toast.makeText(context, "History cleared successfully", Toast.LENGTH_SHORT).show()
              },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(8.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
              Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Clear Conversion History Cache")
            }
          }
        },
        confirmButton = {
          Button(onClick = { showSettingsDialog = false }) {
            Text("Done")
          }
        }
      )
    }
  }
}

@Composable
fun ImageSuiteView(
  viewModel: MainScreenViewModel,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val state by viewModel.imageEditorState.collectAsState()

  val imagePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri ->
    viewModel.setImageUri(uri)
  }

  val selectedImageUri = state.selectedImageUri
  val bitmap = remember(selectedImageUri) {
    if (selectedImageUri != null) {
      try {
        if (android.os.Build.VERSION.SDK_INT < 28) {
          @Suppress("DEPRECATION")
          android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, selectedImageUri)
        } else {
          val source = android.graphics.ImageDecoder.createSource(context.contentResolver, selectedImageUri)
          android.graphics.ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.isMutableRequired = true
            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
          }
        }
      } catch (e: Exception) {
        e.printStackTrace()
        null
      }
    } else null
  }

  val imageAspectRatio = remember(bitmap) {
    if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
      bitmap.width.toFloat() / bitmap.height.toFloat()
    } else {
      1f
    }
  }

  // Local bounds for cropping (0f to 1f normalized coordinates)
  var leftBound by remember(state.selectedImageUri) { mutableStateOf(0f) }
  var rightBound by remember(state.selectedImageUri) { mutableStateOf(1f) }
  var topBound by remember(state.selectedImageUri) { mutableStateOf(0f) }
  var bottomBound by remember(state.selectedImageUri) { mutableStateOf(1f) }

  // Adjust bounds when crop ratio changes
  LaunchedEffect(state.cropRatio, state.customWidthRatio, state.customHeightRatio, bitmap) {
    if (bitmap == null) return@LaunchedEffect
    val bmpW = bitmap.width
    val bmpH = bitmap.height
    if (bmpW <= 0 || bmpH <= 0) return@LaunchedEffect
    
    val imageAspect = bmpW.toFloat() / bmpH.toFloat()
    
    val targetRatio = when (state.cropRatio) {
      "original" -> imageAspect
      "1:1" -> 1f
      "4:3" -> 4f / 3f
      "16:9" -> 16f / 9f
      "custom" -> {
        val w = state.customWidthRatio.toFloatOrNull() ?: 1f
        val h = state.customHeightRatio.toFloatOrNull() ?: 1f
        if (w > 0 && h > 0) w / h else imageAspect
      }
      else -> null
    }
    
    if (targetRatio != null) {
      if (targetRatio > imageAspect) {
        leftBound = 0f
        rightBound = 1f
        val heightPct = imageAspect / targetRatio
        topBound = (0.5f - heightPct / 2f).coerceIn(0f, 1f)
        bottomBound = (0.5f + heightPct / 2f).coerceIn(0f, 1f)
      } else {
        topBound = 0f
        bottomBound = 1f
        val widthPct = targetRatio / imageAspect
        leftBound = (0.5f - widthPct / 2f).coerceIn(0f, 1f)
        rightBound = (0.5f + widthPct / 2f).coerceIn(0f, 1f)
      }
    }
  }

  Column(
    modifier = modifier
        .fillMaxSize()
        .padding(16.dp)
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    if (state.selectedImageUri == null || bitmap == null) {
      Card(
        modifier = Modifier.fillMaxWidth().glassmorphic(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
      ) {
        Column(
          modifier = Modifier.padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Image,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
          )
          Text("No Image Selected", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "Upload an image to crop, change ratio, compress, and output to custom sizes (KB) in JPEG, PNG, or WEBP.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
          )
          Button(onClick = { imagePickerLauncher.launch("image/*") }) {
            Text("Select Image")
          }
        }
      }
    } else {
      // Image selected: show preview with crop border and cropping tools
      Card(
        modifier = Modifier.fillMaxWidth().glassmorphic(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Cropping Preview", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
          
          Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .clip(RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                  .aspectRatio(imageAspectRatio)
                  .fillMaxSize()
            ) {
              // Draw Bitmap in background
              androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
              )

              // Draw Dimming and Highlight Overlay on top
              Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                
                val rL = leftBound * w
                val rT = topBound * h
                val rR = rightBound * w
                val rB = bottomBound * h
                
                val overlayColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f)
                
                // Top
                drawRect(
                  color = overlayColor,
                  topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                  size = androidx.compose.ui.geometry.Size(w, rT)
                )
                // Bottom
                drawRect(
                  color = overlayColor,
                  topLeft = androidx.compose.ui.geometry.Offset(0f, rB),
                  size = androidx.compose.ui.geometry.Size(w, h - rB)
                )
                // Left
                drawRect(
                  color = overlayColor,
                  topLeft = androidx.compose.ui.geometry.Offset(0f, rT),
                  size = androidx.compose.ui.geometry.Size(rL, rB - rT)
                )
                // Right
                drawRect(
                  color = overlayColor,
                  topLeft = androidx.compose.ui.geometry.Offset(rR, rT),
                  size = androidx.compose.ui.geometry.Size(w - rR, rB - rT)
                )
                
                // Highlight Border
                drawRect(
                  color = androidx.compose.ui.graphics.Color.White,
                  topLeft = androidx.compose.ui.geometry.Offset(rL, rT),
                  size = androidx.compose.ui.geometry.Size(rR - rL, rB - rT),
                  style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
              }
            }
          }

          // Aspect Ratio Selector
          Text("Aspect Ratio", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              listOf("original" to "Original", "1:1" to "1:1", "4:3" to "4:3").forEach { (value, label) ->
                Button(
                  onClick = { viewModel.setImageRatio(value) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.cropRatio == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (state.cropRatio == value) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                  ),
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                ) {
                  Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              listOf("16:9" to "16:9", "free" to "Free", "custom" to "Custom").forEach { (value, label) ->
                Button(
                  onClick = { viewModel.setImageRatio(value) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.cropRatio == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (state.cropRatio == value) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                  ),
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                ) {
                  Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
              }
            }
          }

          if (state.cropRatio == "custom") {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Custom Ratio Values", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              OutlinedTextField(
                value = state.customWidthRatio,
                onValueChange = { viewModel.setCustomWidthRatio(it.filter { char -> char.isDigit() }) },
                label = { Text("Width Ratio") },
                placeholder = { Text("e.g. 3") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
              )
              OutlinedTextField(
                value = state.customHeightRatio,
                onValueChange = { viewModel.setCustomHeightRatio(it.filter { char -> char.isDigit() }) },
                label = { Text("Height Ratio") },
                placeholder = { Text("e.g. 4") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
              )
            }
          }

          // Crop boundary Sliders (visible only in "free" crop mode)
          if (state.cropRatio == "free") {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Adjust Crop Box (Free Selection)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            
            Column {
              Text("Left Boundary: ${(leftBound * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
              Slider(
                value = leftBound,
                onValueChange = { leftBound = it.coerceAtMost(rightBound - 0.1f) },
                valueRange = 0f..1f
              )
              Text("Right Boundary: ${(rightBound * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
              Slider(
                value = rightBound,
                onValueChange = { rightBound = it.coerceAtLeast(leftBound + 0.1f) },
                valueRange = 0f..1f
              )
              Text("Top Boundary: ${(topBound * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
              Slider(
                value = topBound,
                onValueChange = { topBound = it.coerceAtMost(bottomBound - 0.1f) },
                valueRange = 0f..1f
              )
              Text("Bottom Boundary: ${(bottomBound * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
              Slider(
                value = bottomBound,
                onValueChange = { bottomBound = it.coerceAtLeast(topBound + 0.1f) },
                valueRange = 0f..1f
              )
            }
          }
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth().glassmorphic(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          Text("Compression Constraints", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

          // Format selector
          Column {
            Text("Output Format", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              listOf("JPEG", "JPG", "PNG", "WEBP").forEach { fmt ->
                val isSelected = state.outputFormat == fmt
                Box(
                  modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(8.dp))
                      .background(
                        if (isSelected) MaterialTheme.colorScheme.primary 
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                      )
                      .clickable { viewModel.setImageFormat(fmt) }
                      .padding(vertical = 8.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = fmt,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary 
                            else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }

          // Target Dimensions (Width & Height in Pixels)
          Column {
            Text("Target Dimensions (Optional)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              OutlinedTextField(
                value = state.targetWidthPx,
                onValueChange = { viewModel.setTargetWidthPx(it.filter { char -> char.isDigit() }) },
                label = { Text("Width (px)") },
                placeholder = { Text("e.g. 1080") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
              )
              OutlinedTextField(
                value = state.targetHeightPx,
                onValueChange = { viewModel.setTargetHeightPx(it.filter { char -> char.isDigit() }) },
                label = { Text("Height (px)") },
                placeholder = { Text("e.g. 1920") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
              )
            }
          }

          // Target Size in KB
          OutlinedTextField(
            value = state.targetSizeKb,
            onValueChange = { viewModel.setTargetSizeKb(it.filter { char -> char.isDigit() }) },
            label = { Text("Target Size (KB)") },
            placeholder = { Text("Optional: e.g. 100, 200, 12") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            suffix = { Text("KB") }
          )

          // Save / Process Controls
          Button(
            onClick = {
              viewModel.processAndSaveImage(context, bitmap, leftBound, topBound, rightBound, bottomBound)
            },
            enabled = !state.isProcessing,
            modifier = Modifier.fillMaxWidth()
          ) {
            if (state.isProcessing) {
              Text("Processing Compression...")
            } else {
              Text("Process and Save Image")
            }
          }

          if (state.processingResult != null) {
            Card(
              modifier = Modifier.fillMaxWidth().glassmorphic(),
              elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
              colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = state.processingResult ?: "",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.primary
                )
                
                if (state.processedImageUri != null) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    OutlinedButton(
                      onClick = { openEpubFile(context, state.processedImageUri) },
                      modifier = Modifier.weight(1f),
                      shape = RoundedCornerShape(8.dp)
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Open Image", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                      onClick = { shareEpubFile(context, state.processedImageUri) },
                      modifier = Modifier.weight(1f),
                      shape = RoundedCornerShape(8.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Share Image", style = MaterialTheme.typography.labelMedium)
                    }
                  }
                }
              }
            }
          }

          // Clear selected image
          TextButton(
            onClick = { viewModel.setImageUri(null) },
            modifier = Modifier.align(Alignment.CenterHorizontally)
          ) {
            Text("Choose Another Image", color = MaterialTheme.colorScheme.error)
          }
        }
      }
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
          text = "Select one or multiple files (PDF, TXT, or DOCX) to convert them. Converted files are saved in the public Downloads/Transmute/documents folder.",
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        Button(
          onClick = onSelectPdfClick,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Select Files")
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
  onFormatChange: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  var showMenu by remember { mutableStateOf(false) }

  Card(
    modifier = modifier.fillMaxWidth().glassmorphic(),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    colors = CardDefaults.cardColors(
      containerColor = androidx.compose.ui.graphics.Color.Transparent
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

          // Target format Selector if pending
          if (!task.isRunning && !task.isCompleted) {
            val extension = task.name.substringAfterLast(".").lowercase()
            if (extension == "pdf" || extension == "docx") {
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text("Convert to:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                val formats = if (extension == "pdf") listOf("EPUB", "DOCX") else listOf("EPUB", "PDF")
                formats.forEach { format ->
                  val isSelected = task.targetFormat == format
                  Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                          if (isSelected) MaterialTheme.colorScheme.primary 
                          else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                        )
                        .clickable { onFormatChange(format) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = format,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Bold,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimary 
                              else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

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
                  imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                  contentDescription = "Open converted file",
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
      "com.example.transmute.fileprovider",
      File(path)
    )
  } else {
    uri
  }
  
  val ext = uri.path?.substringAfterLast(".")?.lowercase() ?: "epub"
  val mime = when (ext) {
    "pdf" -> "application/pdf"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "webp" -> "image/webp"
    else -> "application/epub+zip"
  }

  val intent = Intent(Intent.ACTION_VIEW).apply {
    setDataAndType(contentUri, mime)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (e: Exception) {
    Toast.makeText(context, "No application found to open $ext files on this device", Toast.LENGTH_SHORT).show()
  }
}

fun openFolderLocation(context: Context, customFolderUriString: String?) {
  val intent = Intent(Intent.ACTION_VIEW).apply {
    if (customFolderUriString != null) {
      setDataAndType(Uri.parse(customFolderUriString), "vnd.android.document/directory")
    } else {
      val primaryUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload%2FTransmute%2Fdocuments")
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
      Toast.makeText(context, "Saved in Download/Transmute/documents", Toast.LENGTH_LONG).show()
    }
  }
}

fun shareEpubFile(context: Context, uri: Uri?) {
  if (uri == null) return
  val contentUri = if (uri.scheme == "file") {
    val path = uri.path ?: return
    FileProvider.getUriForFile(
      context,
      "com.example.transmute.fileprovider",
      File(path)
    )
  } else {
    uri
  }
  
  val ext = uri.path?.substringAfterLast(".")?.lowercase() ?: "epub"
  val mime = when (ext) {
    "pdf" -> "application/pdf"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "webp" -> "image/webp"
    else -> "application/epub+zip"
  }

  val intent = Intent(Intent.ACTION_SEND).apply {
    type = mime
    putExtra(Intent.EXTRA_STREAM, contentUri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(Intent.createChooser(intent, "Share File"))
}

fun shareMultipleEpubFiles(context: Context, uris: List<Uri>) {
  if (uris.isEmpty()) return
  val contentUris = ArrayList<Uri>()
  for (uri in uris) {
    val contentUri = if (uri.scheme == "file") {
      val path = uri.path ?: continue
      FileProvider.getUriForFile(
        context,
        "com.example.transmute.fileprovider",
        File(path)
      )
    } else {
      uri
    }
    contentUris.add(contentUri)
  }
  if (contentUris.isEmpty()) return
  val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
    type = "*/*"
    putParcelableArrayListExtra(Intent.EXTRA_STREAM, contentUris)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(Intent.createChooser(intent, "Share Files"))
}

fun Modifier.glassmorphic(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp)
): Modifier = composed {
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val bgColor = if (isLight) {
        androidx.compose.ui.graphics.Color(0xB3FFFFFF) // 70% opacity white
    } else {
        androidx.compose.ui.graphics.Color(0x73141226) // obsidian glassy
    }
    val borderColor = if (isLight) {
        androidx.compose.ui.graphics.Color(0x40FFFFFF)
    } else {
        androidx.compose.ui.graphics.Color(0x20FFFFFF)
    }
    this
        .clip(shape)
        .background(bgColor)
        .border(1.dp, borderColor, shape)
}
