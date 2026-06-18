package com.example.pdftoepub.ui.main

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pdftoepub.converter.DocumentToEpubConverter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

data class ConversionTask(
    val id: String = UUID.randomUUID().toString(),
    val inputUri: Uri,
    val name: String,
    val progress: Float = 0f,
    val status: String = "Pending",
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
    val error: String? = null,
    val outputUri: Uri? = null,
    val fileSize: String = "",
    val pageCount: Int = 0
)

sealed interface MainScreenUiState {
    data class Success(val tasks: List<ConversionTask>) : MainScreenUiState
}

class MainScreenViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<MainScreenUiState>(MainScreenUiState.Success(emptyList()))
    val uiState: StateFlow<MainScreenUiState> = _uiState.asStateFlow()

    // Map to keep track of active conversion jobs for cancellation
    private val activeJobs = ConcurrentHashMap<String, Job>()

    // Preferences states
    private val _themeMode = MutableStateFlow("system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _useFolderIcon = MutableStateFlow(false)
    val useFolderIcon: StateFlow<Boolean> = _useFolderIcon.asStateFlow()

    private val _customOutputFolderUri = MutableStateFlow<String?>(null)
    val customOutputFolderUri: StateFlow<String?> = _customOutputFolderUri.asStateFlow()

    private val _showManual = MutableStateFlow(true)
    val showManual: StateFlow<Boolean> = _showManual.asStateFlow()

    fun loadPreferences(context: Context) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        _themeMode.value = prefs.getString("theme_mode", "system") ?: "system"
        _useFolderIcon.value = prefs.getBoolean("use_folder_icon", false)
        _customOutputFolderUri.value = prefs.getString("custom_output_folder_uri", null)
        _showManual.value = prefs.getBoolean("show_manual", true)
    }

    fun setThemeMode(context: Context, mode: String) {
        _themeMode.value = mode
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("theme_mode", mode)
            .apply()
    }

    fun setShowManual(context: Context, show: Boolean) {
        _showManual.value = show
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("show_manual", show)
            .apply()
    }

    fun setCustomOutputFolder(context: Context, uri: Uri) {
        try {
            val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val uriString = uri.toString()
        _customOutputFolderUri.value = uriString
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("custom_output_folder_uri", uriString)
            .apply()
        
        // Reload history to scan files in new folder
        loadHistory(context)
    }

    fun clearCustomOutputFolder(context: Context) {
        _customOutputFolderUri.value = null
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit()
            .remove("custom_output_folder_uri")
            .apply()
        
        // Reload history to scan files in default folder
        loadHistory(context)
    }

    fun setUseFolderIcon(context: Context, useFolder: Boolean) {
        _useFolderIcon.value = useFolder
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("use_folder_icon", useFolder)
            .apply()

        // Dynamically toggle activity alias
        val pm = context.packageManager
        val cockatielAlias = android.content.ComponentName(context, "com.example.pdftoepub.MainActivityCockatiel")
        val folderAlias = android.content.ComponentName(context, "com.example.pdftoepub.MainActivityFolder")

        if (useFolder) {
            pm.setComponentEnabledSetting(
                folderAlias,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                cockatielAlias,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        } else {
            pm.setComponentEnabledSetting(
                cockatielAlias,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                folderAlias,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    fun loadHistory(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            // Read preferences first
            loadPreferences(context)

            // Migrate files from legacy folders if they exist
            migrateLegacyFolders(context)

            val pdfDir = getPublicAppDirectory(context, "pdf")

            val docFiles = pdfDir.listFiles { _, name -> 
                val ext = name.lowercase()
                ext.endsWith(".pdf") || ext.endsWith(".txt") || ext.endsWith(".docx")
            } ?: emptyArray()

            // Scan EPUBs in either custom SAF output folder or default epub folder
            val customUriString = _customOutputFolderUri.value
            val epubFiles = if (customUriString != null) {
                try {
                    val treeUri = Uri.parse(customUriString)
                    val parentDoc = DocumentFile.fromTreeUri(context, treeUri)
                    parentDoc?.listFiles()?.filter { it.name?.lowercase()?.endsWith(".epub") == true } ?: emptyList()
                } catch (e: Exception) {
                    e.printStackTrace()
                    emptyList()
                }
            } else {
                val epubDir = getPublicAppDirectory(context, "epub")
                (epubDir.listFiles { _, name -> name.lowercase().endsWith(".epub") } ?: emptyArray()).map {
                    DocumentFile.fromFile(it)
                }
            }

            val tasks = mutableListOf<ConversionTask>()

            // 1. Process matching source documents and EPUBs
            docFiles.forEach { docFile ->
                val baseName = docFile.nameWithoutExtension
                val matchingEpub = epubFiles.find { it.name?.substringBeforeLast(".") == baseName }
                val formattedSize = formatFileSize(docFile.length())
                
                val ext = docFile.extension.lowercase()
                val pages = when (ext) {
                    "pdf" -> getPdfPageCount(docFile)
                    "txt" -> (getTxtWordCount(docFile) / 300).coerceAtLeast(1)
                    "docx" -> (getDocxWordCount(docFile) / 300).coerceAtLeast(1)
                    else -> 0
                }

                if (matchingEpub != null) {
                    tasks.add(
                        ConversionTask(
                            inputUri = Uri.fromFile(docFile),
                            name = docFile.name,
                            progress = 1.0f,
                            status = "Completed",
                            isCompleted = true,
                            outputUri = matchingEpub.uri,
                            fileSize = formattedSize,
                            pageCount = pages
                        )
                    )
                } else {
                    tasks.add(
                        ConversionTask(
                            inputUri = Uri.fromFile(docFile),
                            name = docFile.name,
                            progress = 0.0f,
                            status = "Pending",
                            fileSize = formattedSize,
                            pageCount = pages
                        )
                    )
                }
            }

            // 2. Process orphaned EPUBs
            epubFiles.forEach { epubFile ->
                val epubName = epubFile.name ?: "document.epub"
                val baseName = epubName.substringBeforeLast(".")
                val matchingDoc = docFiles.find { it.nameWithoutExtension == baseName }
                if (matchingDoc == null) {
                    tasks.add(
                        ConversionTask(
                            inputUri = Uri.EMPTY,
                            name = baseName + ".pdf",
                            progress = 1.0f,
                            status = "Completed",
                            isCompleted = true,
                            outputUri = epubFile.uri,
                            fileSize = "N/A",
                            pageCount = 0
                        )
                    )
                }
            }

            _uiState.update { MainScreenUiState.Success(tasks) }
        }
    }

    fun addPdfFiles(context: Context, uris: List<Uri>) {
        viewModelScope.launch(Dispatchers.IO) {
            val docDir = getPublicAppDirectory(context, "pdf")
            val newTasks = uris.mapNotNull { uri ->
                val originalName = getFileName(context, uri) ?: "document"
                val extension = originalName.substringAfterLast(".").lowercase()
                
                if (extension != "pdf" && extension != "txt" && extension != "docx") {
                    return@mapNotNull null
                }
                
                val cleanName = originalName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                val destFile = File(docDir, cleanName)

                val copied = copyUriToFile(context, uri, destFile)
                if (copied) {
                    val formattedSize = formatFileSize(destFile.length())
                    val pages = when (extension) {
                        "pdf" -> getPdfPageCount(destFile)
                        "txt" -> (getTxtWordCount(destFile) / 300).coerceAtLeast(1)
                        "docx" -> (getDocxWordCount(destFile) / 300).coerceAtLeast(1)
                        else -> 0
                    }
                    
                    ConversionTask(
                        inputUri = Uri.fromFile(destFile),
                        name = cleanName,
                        fileSize = formattedSize,
                        pageCount = pages
                    )
                } else {
                    null
                }
            }

            _uiState.update { state ->
                val currentTasks = (state as? MainScreenUiState.Success)?.tasks ?: emptyList()
                val filteredNewTasks = newTasks.filter { newTask ->
                    currentTasks.none { it.inputUri == newTask.inputUri }
                }
                MainScreenUiState.Success(currentTasks + filteredNewTasks)
            }
        }
    }

    fun startConversions(context: Context) {
        val state = _uiState.value as? MainScreenUiState.Success ?: return
        val pendingTasks = state.tasks.filter { !it.isRunning && !it.isCompleted }

        pendingTasks.forEach { task ->
            val job = viewModelScope.launch {
                updateTask(task.id) {
                    it.copy(isRunning = true, status = "Initializing...")
                }

                val cleanName = task.name.substringBeforeLast(".") + ".epub"
                val baseTitle = task.name.substringBeforeLast(".")

                val customUriString = _customOutputFolderUri.value
                val outputStreamResult = runCatching {
                    if (customUriString != null) {
                        val treeUri = Uri.parse(customUriString)
                        val parentDoc = DocumentFile.fromTreeUri(context, treeUri)
                        val existingFile = parentDoc?.findFile(cleanName)
                        val targetDoc = if (existingFile != null) {
                            existingFile.delete()
                            parentDoc.createFile("application/epub+zip", cleanName)
                        } else {
                            parentDoc?.createFile("application/epub+zip", cleanName)
                        }
                        val uri = targetDoc?.uri ?: throw java.io.IOException("Failed to create SAF document")
                        val stream = context.contentResolver.openOutputStream(uri) 
                            ?: throw java.io.IOException("Failed to open output stream")
                        Pair(uri, stream)
                    } else {
                        val epubDir = getPublicAppDirectory(context, "epub")
                        val outputFile = File(epubDir, cleanName)
                        val uri = Uri.fromFile(outputFile)
                        val stream = java.io.FileOutputStream(outputFile)
                        Pair(uri, stream)
                    }
                }

                if (outputStreamResult.isFailure) {
                    val err = outputStreamResult.exceptionOrNull()?.localizedMessage ?: "Failed to open output"
                    updateTask(task.id) {
                        it.copy(isRunning = false, status = "Failed", error = err)
                    }
                    return@launch
                }

                val (targetUri, outputStream) = outputStreamResult.getOrThrow()

                val extension = task.name.substringAfterLast(".").lowercase()
                val result = when (extension) {
                    "pdf" -> DocumentToEpubConverter.convertPdf(
                        context = context,
                        inputUri = task.inputUri,
                        outputStream = outputStream,
                        titleFallback = baseTitle,
                        onProgress = { progress: Float, status: String ->
                            updateTask(task.id) {
                                it.copy(progress = progress, status = status)
                            }
                        }
                    )
                    "txt" -> DocumentToEpubConverter.convertTxt(
                        context = context,
                        inputUri = task.inputUri,
                        outputStream = outputStream,
                        titleFallback = baseTitle,
                        onProgress = { progress: Float, status: String ->
                            updateTask(task.id) {
                                it.copy(progress = progress, status = status)
                            }
                        }
                    )
                    "docx" -> DocumentToEpubConverter.convertDocx(
                        context = context,
                        inputUri = task.inputUri,
                        outputStream = outputStream,
                        titleFallback = baseTitle,
                        onProgress = { progress: Float, status: String ->
                            updateTask(task.id) {
                                it.copy(progress = progress, status = status)
                            }
                        }
                    )
                    else -> Result.failure<Unit>(IllegalArgumentException("Unsupported format: $extension"))
                }

                result.fold(
                    onSuccess = {
                        updateTask(task.id) {
                            it.copy(
                                isRunning = false,
                                isCompleted = true,
                                progress = 1.0f,
                                status = "Completed",
                                outputUri = targetUri
                            )
                        }
                    },
                    onFailure = { throwable ->
                        val isCancelled = throwable is kotlinx.coroutines.CancellationException
                        updateTask(task.id) {
                            it.copy(
                                isRunning = false,
                                isCompleted = isCancelled,
                                progress = if (isCancelled) 0.0f else it.progress,
                                status = if (isCancelled) "Cancelled" else "Failed",
                                error = if (isCancelled) null else (throwable.localizedMessage ?: "Unknown error")
                            )
                        }
                    }
                )
            }
            
            activeJobs[task.id] = job
            job.invokeOnCompletion { activeJobs.remove(task.id) }
        }
    }

    fun cancelConversion(taskId: String) {
        activeJobs[taskId]?.cancel()
        updateTask(taskId) {
            it.copy(
                isRunning = false,
                status = "Cancelled",
                progress = 0f
            )
        }
    }

    fun renameTask(context: Context, taskId: String, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value as? MainScreenUiState.Success ?: return@launch
            val tasks = state.tasks
            val task = tasks.find { it.id == taskId } ?: return@launch
            
            var cleanNewName = newName.trim()
            if (cleanNewName.isEmpty()) return@launch
            
            val extension = task.name.substringAfterLast(".").lowercase()
            if (!cleanNewName.lowercase().endsWith(".$extension")) {
                cleanNewName += ".$extension"
            }
            
            cleanNewName = cleanNewName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val newBaseName = cleanNewName.substringBeforeLast(".")
            
            val docDir = getPublicAppDirectory(context, "pdf")
            var updatedInputUri = task.inputUri
            var updatedOutputUri = task.outputUri
            
            // Rename Source document
            if (task.inputUri.scheme == "file") {
                val oldDocFile = File(task.inputUri.path ?: "")
                if (oldDocFile.exists()) {
                    val newDocFile = File(docDir, cleanNewName)
                    if (oldDocFile.renameTo(newDocFile)) {
                        updatedInputUri = Uri.fromFile(newDocFile)
                    }
                }
            }
            
            // Rename Converted EPUB
            if (task.outputUri != null) {
                if (task.outputUri.scheme == "content") {
                    try {
                        val docFile = DocumentFile.fromSingleUri(context, task.outputUri)
                        if (docFile != null && docFile.exists()) {
                            if (docFile.renameTo("$newBaseName.epub")) {
                                // Re-resolve URI after rename if possible, or keep original SAF Uri
                                // Usually the SAF Uri remains the same but points to the renamed file
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                } else if (task.outputUri.scheme == "file") {
                    val oldEpubFile = File(task.outputUri.path ?: "")
                    if (oldEpubFile.exists()) {
                        val newEpubFile = File(oldEpubFile.parentFile, "$newBaseName.epub")
                        if (oldEpubFile.renameTo(newEpubFile)) {
                            updatedOutputUri = Uri.fromFile(newEpubFile)
                        }
                    }
                }
            }
            
            updateTask(taskId) {
                it.copy(
                    name = cleanNewName,
                    inputUri = updatedInputUri,
                    outputUri = updatedOutputUri
                )
            }
        }
    }

    fun clearTasks(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            // Cancel active jobs first
            activeJobs.forEach { (_, job) -> job.cancel() }
            activeJobs.clear()

            val state = _uiState.value as? MainScreenUiState.Success ?: return@launch
            state.tasks.forEach { task ->
                if (task.inputUri.scheme == "file") {
                    task.inputUri.path?.let { File(it).delete() }
                }
                if (task.outputUri != null) {
                    if (task.outputUri.scheme == "content") {
                        try {
                            DocumentFile.fromSingleUri(context, task.outputUri)?.delete()
                        } catch (_: Exception) {}
                    } else if (task.outputUri.scheme == "file") {
                        task.outputUri.path?.let { File(it).delete() }
                    }
                }
            }
            _uiState.update { MainScreenUiState.Success(emptyList()) }
        }
    }

    fun removeTask(context: Context, taskId: String) {
        // Cancel if running
        cancelConversion(taskId)
        
        _uiState.update { state ->
            val tasks = (state as? MainScreenUiState.Success)?.tasks ?: emptyList()
            val task = tasks.find { it.id == taskId }
            if (task != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    if (task.inputUri.scheme == "file") {
                        task.inputUri.path?.let { File(it).delete() }
                    }
                    if (task.outputUri != null) {
                        if (task.outputUri.scheme == "content") {
                            try {
                                DocumentFile.fromSingleUri(context, task.outputUri)?.delete()
                            } catch (_: Exception) {}
                        } else if (task.outputUri.scheme == "file") {
                            task.outputUri.path?.let { File(it).delete() }
                        }
                    }
                }
            }
            MainScreenUiState.Success(tasks.filter { it.id != taskId })
        }
    }

    private fun updateTask(taskId: String, block: (ConversionTask) -> ConversionTask) {
        _uiState.update { state ->
            val tasks = (state as? MainScreenUiState.Success)?.tasks ?: emptyList()
            MainScreenUiState.Success(
                tasks.map { task ->
                    if (task.id == taskId) block(task) else task
                }
            )
        }
    }

    private fun getFileName(context: Context, uri: Uri): String? {
        var name: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) {
                        name = cursor.getString(index)
                    }
                }
            }
        }
        return name ?: uri.path?.substringAfterLast('/')
    }

    private fun copyUriToFile(context: Context, uri: Uri, destFile: File): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun formatFileSize(sizeInBytes: Long): String {
        if (sizeInBytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(sizeInBytes.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format("%.1f %s", sizeInBytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
    }

    private fun getPdfPageCount(file: File): Int {
        var pages = 0
        try {
            if (file.exists()) {
                PDDocument.load(file).use { doc ->
                    pages = doc.numberOfPages
                }
            }
        } catch (_: Exception) {}
        return pages
    }

    private fun getTxtWordCount(file: File): Int {
        var wordCount = 0
        try {
            if (file.exists()) {
                file.bufferedReader(Charsets.UTF_8).use { reader ->
                    reader.forEachLine { line ->
                        val words = line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                        wordCount += words.size
                    }
                }
            }
        } catch (_: Exception) {}
        return wordCount
    }

    private fun getDocxWordCount(file: File): Int {
        var wordCount = 0
        try {
            if (file.exists()) {
                val zip = ZipInputStream(file.inputStream())
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val parser = Xml.newPullParser()
                        parser.setInput(zip, "UTF-8")
                        var eventType = parser.eventType
                        while (eventType != XmlPullParser.END_DOCUMENT) {
                            if (eventType == XmlPullParser.START_TAG) {
                                val name = parser.name.substringAfter(':')
                                if (name == "t") {
                                    val text = parser.nextText()
                                    val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                                    wordCount += words.size
                                }
                            }
                            eventType = parser.next()
                        }
                        break
                    }
                    entry = zip.nextEntry
                }
                zip.close()
            }
        } catch (_: Exception) {}
        return wordCount
    }

    private fun getPublicAppDirectory(context: Context, subDirName: String): File {
        return try {
            val downloadDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val appDir = File(downloadDir, "pdf2epub/$subDirName")
            if (!appDir.exists()) {
                appDir.mkdirs()
            }
            if (appDir.exists() && appDir.canWrite()) {
                appDir
            } else {
                File(context.getExternalFilesDir(null), subDirName).apply { mkdirs() }
            }
        } catch (e: Exception) {
            File(context.getExternalFilesDir(null), subDirName).apply { mkdirs() }
        }
    }

    private fun migrateLegacyFolders(context: Context) {
        try {
            val downloadDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val parentDir = File(downloadDir, "pdf2epub")
            if (!parentDir.exists()) return

            val newPdfDir = File(parentDir, "pdf")
            if (!newPdfDir.exists()) newPdfDir.mkdirs()

            val legacyNames = listOf("Source PDFs", "Source Documents", "target-files")
            legacyNames.forEach { name ->
                val legacyFolder = File(parentDir, name)
                if (legacyFolder.exists() && legacyFolder.isDirectory) {
                    val files = legacyFolder.listFiles()
                    files?.forEach { file ->
                        if (file.isFile) {
                            val destFile = File(newPdfDir, file.name)
                            file.renameTo(destFile)
                        }
                    }
                    legacyFolder.delete()
                }
            }
        } catch (_: Exception) {}
    }
}
