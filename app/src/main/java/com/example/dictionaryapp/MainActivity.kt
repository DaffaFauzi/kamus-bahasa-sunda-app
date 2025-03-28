package com.example.dictionaryapp



import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dictionaryapp.models.Word
import com.example.dictionaryapp.ui.theme.DictionaryAppTheme
import com.example.dictionaryapp.viewmodel.WordViewModel
import androidx.compose.material3.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import retrofit2.http.Query


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DictionaryScreen()
        }
    }
}

@Composable
fun DictionaryScreen(viewModel : WordViewModel = viewModel()) {
    val words by viewModel.words.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val searchQuery = viewModel.searchQuery

    var isDarkMode  by remember { mutableStateOf(false) }

    DictionaryAppTheme(darkTheme = isDarkMode) {
        Surface {
            Scaffold(
                modifier = Modifier.padding(17.dp),
                topBar = {
                    SearchBars(searchQuery) {
                            newQuery -> viewModel.searchingWords(newQuery)
                    }
                }
            ) {
                    paddingValues ->

                Column(modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 17.dp)) {

                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
                    } else {
                        Toggle(isDarkMode) {isDarkMode = it}
                        WordList(words.filter {
                            it.sorangan.contains(searchQuery)
                        })
                    }
                }
            }
        }
    }

}


@Composable
fun SearchBars(searchQuery: String, onSearchQuery: (String) -> Unit) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = { onSearchQuery(it) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(6.dp, shape = RoundedCornerShape(25.dp)), // Shadow lebih smooth
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        placeholder = {
            Text("Cari kata Sunda...", style = MaterialTheme.typography.bodyLarge)
        },
        shape = RoundedCornerShape(25.dp), // Rounded lebih smooth
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
    }

@Composable
fun WordList(words: List<Word>) {
    LazyColumn {
        items(words) {
            word -> WordCard(word)
        }
    }
}

@Composable
fun WordCard(word: Word) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .shadow(4.dp, shape = RoundedCornerShape(20.dp)), // Rounded & shadow
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant // Soft color
        ),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = word.sorangan,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = word.bindo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            }
        }
    }

@Composable
fun Toggle(isDarkMode: Boolean, onToggleChange: (Boolean) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Switch(
            checked = isDarkMode,
            onCheckedChange = { onToggleChange(it) }
        )
    }

}


