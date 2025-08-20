package com.example.dictionaryapp

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.*
import com.example.dictionaryapp.models.Word
import com.example.dictionaryapp.ui.SettingsScreen
import com.example.dictionaryapp.viewmodel.WordViewModel
import com.example.dictionaryapp.ui.theme.DictionaryAppTheme
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DictionaryAppTheme {
                AppNavigator()
            }
        }
    }
}

@Composable
fun AppNavigator() {
    val navController = rememberNavController()
    var isDarkMode by remember { mutableStateOf(false) }
    val viewModel: WordViewModel = viewModel()

    DictionaryAppTheme(darkTheme = isDarkMode) {
        Scaffold(
            bottomBar = { BottomNavigationBar(navController) }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "dictionary_screen",
                modifier = Modifier.padding(innerPadding)
            ) {
                composable("dictionary_screen") {
                    DictionaryScreen(navController, viewModel, isDarkMode) { isDarkMode = it }
                }
                composable("about_screen") {
                    ScannerScreen(navController)
                }
                composable("settings_screen") {
                    SettingsScreen(viewModel, isDarkMode) { isDarkMode = it }
                }
            }
        }
    }
}

@Composable
fun DictionaryScreen(
    navController: NavController,
    viewModel: WordViewModel,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val words by viewModel.words.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val searchQuery = viewModel.searchQuery
    val context = LocalContext.current

    val tts = remember {
        TextToSpeech(context, null)
    }
    LaunchedEffect(tts) {
        tts.language = Locale("su")
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spokenText = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.getOrNull(0)
        spokenText?.let {
            viewModel.searchingWords(it)
            Toast.makeText(context, "Mencari: $it", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            Column {
                SearchBars(
                    searchQuery = searchQuery,
                    onSearchQuery = { viewModel.searchingWords(it) },
                    onVoiceSearch = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                        }
                        launcher.launch(intent)
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(Color(0xFF00695C))
                )
                Image(
                    painter = painterResource(id = R.drawable.kujang_icon),
                    contentDescription = "Kujang Icon",
                    modifier = Modifier
                        .size(50.dp)
                        .align(Alignment.CenterHorizontally)
                )
                Text(
                    text = "Kamus Sunda",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .align(Alignment.CenterHorizontally)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(horizontal = 17.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                WordList(
                    words.filter {
                        it.sorangan.contains(searchQuery, ignoreCase = true) ||
                                it.bindo.contains(searchQuery, ignoreCase = true)
                    },
                    tts,
                    viewModel
                )
            }
        }
    }
}

@Composable
fun SearchBars(
    searchQuery: String,
    onSearchQuery: (String) -> Unit,
    onVoiceSearch: () -> Unit
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = { onSearchQuery(it) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(6.dp, shape = RoundedCornerShape(25.dp)),
        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
        trailingIcon = {
            IconButton(onClick = onVoiceSearch) {
                Icon(Icons.Default.Mic, contentDescription = "Voice Search")
            }
        },
        placeholder = {
            Text("Cari kata Sunda...", style = MaterialTheme.typography.bodyLarge)
        },
        shape = RoundedCornerShape(25.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            errorBorderColor = Color.Transparent,
            focusedLabelColor = Color.Transparent,
            unfocusedLabelColor = Color.Transparent
        )
    )
}

@Composable
fun WordList(words: List<Word>, tts: TextToSpeech, viewModel: WordViewModel) {
    LazyColumn {
        items(words) { word ->
            WordCard(
                word = word,
                tts = tts,
                isFavorite = viewModel.favorites.value.contains(word),
                onToggleFavorite = viewModel::toggleFavorite
            )
        }
    }
}

@Composable
fun WordCard(
    word: Word,
    tts: TextToSpeech,
    isFavorite: Boolean,
    onToggleFavorite: (Word) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .shadow(4.dp, shape = RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(word.sorangan, style = MaterialTheme.typography.headlineSmall)
                    Text(word.bindo, style = MaterialTheme.typography.bodyMedium)
                }
                Row {
                    IconButton(onClick = {
                        tts.speak(word.sorangan, TextToSpeech.QUEUE_FLUSH, null, null)
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play Sound")
                    }
                    IconButton(onClick = {
                        onToggleFavorite(word)
                    }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    NavigationBar {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Search, contentDescription = "Kamus") },
            label = { Text("Kamus") },
            selected = false,
            onClick = { navController.navigate("dictionary_screen") }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.CameraAlt, contentDescription = "Identifikasi") },
            label = { Text("Identifikasi") },
            selected = false,
            onClick = { navController.navigate("about_screen") }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = "Pengaturan") },
            label = { Text("Pengaturan") },
            selected = false,
            onClick = { navController.navigate("settings_screen") }
        )
    }
}
