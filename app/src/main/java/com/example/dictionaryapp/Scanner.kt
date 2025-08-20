package com.example.dictionaryapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.google.cloud.translate.Translate
import com.google.cloud.translate.TranslateOptions
import com.google.cloud.translate.Translation
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private fun createImageUri(context: Context): Uri {
    val imageFile = File.createTempFile(
        "JPEG_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}_",
        ".jpg",
        context.cacheDir
    )
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.provider",
        imageFile
    )
}

private suspend fun translateText(
    textToTranslate: String,
    apiKey: String,
    sourceLang: String,
    targetLang: String
): String {
    return withContext(Dispatchers.IO) {
        try {
            val translateOptions = TranslateOptions.newBuilder().setApiKey(apiKey).build()
            val translateService: Translate = translateOptions.service

            val translation: Translation = translateService.translate(
                textToTranslate,
                Translate.TranslateOption.sourceLanguage(sourceLang),
                Translate.TranslateOption.targetLanguage(targetLang)
            )
            translation.translatedText
        } catch (e: Exception) {
            Log.e("CloudTranslate", "Translation failed", e)
            "Gagal menerjemahkan: ${e.message}"
        }
    }
}

@Composable
fun ScannerScreen(navController: NavController) {
    IndoToSundaTranslateScreen(navController)
}

@Composable
fun IndoToSundaTranslateScreen(navController: NavController) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var extractedText by remember { mutableStateOf<String?>(null) }
    var translatedText by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Switch untuk arah
    var isIndoToSunda by remember { mutableStateOf(true) }

    val apiKey = com.example.dictionaryapp.BuildConfig.TRANSLATE_API_KEY
    var tempUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempUri != null) {
            imageUri = tempUri
            isLoading = true
            extractedText = null
            translatedText = null
            errorMessage = null

            processImage(context, coroutineScope, tempUri!!, apiKey, isIndoToSunda) { detected, translated, error ->
                extractedText = detected
                translatedText = translated
                errorMessage = error
                isLoading = false
            }
        } else {
            errorMessage = "Pengambilan gambar dibatalkan atau gagal."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = createImageUri(context)
            tempUri = uri
            cameraLauncher.launch(uri)
        } else {
            errorMessage = "Izin kamera diperlukan."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            imageUri = uri
            isLoading = true
            extractedText = null
            translatedText = null
            errorMessage = null

            processImage(context, coroutineScope, uri, apiKey, isIndoToSunda) { detected, translated, error ->
                extractedText = detected
                translatedText = translated
                errorMessage = error
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.background, shape = RoundedCornerShape(12.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Identifikasi & Terjemahkan", style = MaterialTheme.typography.headlineSmall)
        Text("Ambil gambar teks, terjemahkan dua arah.", style = MaterialTheme.typography.bodyMedium)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ID ➜ SU")
            Switch(checked = isIndoToSunda, onCheckedChange = { isIndoToSunda = it })
            Text("SU ➜ ID")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (apiKey.isBlank()) {
                        errorMessage = "API Key belum diatur di local.properties!"
                        return@Button
                    }
                    when (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)) {
                        PackageManager.PERMISSION_GRANTED -> {
                            val uri = createImageUri(context)
                            tempUri = uri
                            cameraLauncher.launch(uri)
                        }
                        else -> permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                enabled = !isLoading
            ) {
                Text("Kamera")
            }

            Button(
                onClick = {
                    if (apiKey.isBlank()) {
                        errorMessage = "API Key belum diatur di local.properties!"
                        return@Button
                    }
                    galleryLauncher.launch("image/*")
                },
                enabled = !isLoading
            ) {
                Text("Galeri")
            }
        }

        if (isLoading) {
            CircularProgressIndicator()
            Text("Memproses...")
        }

        errorMessage?.let { Text("Error: $it", color = Color.Red) }

        imageUri?.let {
            Image(
                painter = rememberAsyncImagePainter(it),
                contentDescription = "Hasil Gambar",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(vertical = 8.dp)
            )
        }

        extractedText?.let {
            Text("Teks Terdeteksi:", style = MaterialTheme.typography.titleMedium)
            Text(it, style = MaterialTheme.typography.bodyLarge)
        }

        translatedText?.let { translated ->
            Text("Hasil Terjemahan:", style = MaterialTheme.typography.titleMedium)
            Text(translated, style = MaterialTheme.typography.bodyLarge)

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Hasil terjemahan: $translated")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan ke..."))
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Bagikan")
            }
        }
    }
}

private fun processImage(
    context: Context,
    coroutineScope: CoroutineScope,
    uri: Uri,
    apiKey: String,
    isIndoToSunda: Boolean,
    onResult: (String?, String?, String?) -> Unit
) {
    coroutineScope.launch {
        try {
            val inputImage = InputImage.fromFilePath(context, uri)
            val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val visionText = textRecognizer.process(inputImage).await()
            val detectedText = visionText.text

            if (detectedText.isBlank()) {
                onResult("Tidak ada teks terdeteksi.", null, null)
            } else {
                val sourceLang = if (isIndoToSunda) "id" else "su"
                val targetLang = if (isIndoToSunda) "su" else "id"
                val translatedText = translateText(detectedText, apiKey, sourceLang, targetLang)
                onResult(detectedText, translatedText, null)
            }
        } catch (e: Exception) {
            Log.e("OCR", "OCR failed", e)
            onResult(null, null, "Gagal memproses gambar: ${e.message}")
        }
    }
}