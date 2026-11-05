package sk.mpage.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sk.mpage.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        MarsExplorerApp()
                    }
                }
            }
        }
    }
}

sealed interface MarsUiState {
    data class Success(
        val properties: List<MarsPropertyDto>,
        val isRefreshing: Boolean,
        val errorMessage: String?
    ) : MarsUiState
    data class Error(val message: String) : MarsUiState
    object Loading : MarsUiState
}

enum class MarsFilter(val label: String, val typeValue: String?) {
    ALL("Všetky", null),
    RENT("Prenájom", "rent"),
    BUY("Predaj", "buy")
}

class MarsViewModel(private val marsRepository: MarsRepository) : ViewModel() {
    
    private val _isRefreshing = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    
    val currentFilter = MutableStateFlow(MarsFilter.ALL)
    
    val uiState: StateFlow<MarsUiState> = combine(
        marsRepository.getPropertiesStream(), _isRefreshing, _error, currentFilter
    ) { properties, isRefreshing, error, filter ->
        
        val filtered = if (filter.typeValue == null) {
            properties
        } else {
            properties.filter { it.type == filter.typeValue }
        }
        
        when {
            properties.isEmpty() && isRefreshing -> MarsUiState.Loading
            properties.isEmpty() && error != null -> MarsUiState.Error(error)
            else -> MarsUiState.Success(
                properties = filtered,
                isRefreshing = isRefreshing,
                errorMessage = error
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MarsUiState.Loading
    )

    init {
        refreshData()
    }

    fun refreshData() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _error.value = null
            try {
                marsRepository.refreshProperties()
            } catch (e: Exception) {
                _error.value = e.message ?: "Neznáma chyba siete"
            } finally {
                _isRefreshing.value = false
            }
        }
    }
    
    fun setFilter(filter: MarsFilter) {
        currentFilter.value = filter
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                // Pre demonstráciu používame application context
                // V produkcii by to riešil Dependency Injection (napr. Hilt)
                // Ale kvôli obmedzeniam `create` metódy to sem musíme posunúť, resp. ViewModelProvider vytvoríme cez factory.
                error("Use factory that takes context")
            }
        }
        
        fun provideFactory(context: android.content.Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val database = MarsDatabase.getDatabase(context)
                val repository = OfflineFirstMarsRepository(database.marsDao, MarsApi.retrofitService)
                return MarsViewModel(repository) as T
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarsExplorerApp(viewModel: MarsViewModel = viewModel(factory = MarsViewModel.provideFactory(LocalContext.current))) {
    val uiState by viewModel.uiState.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    
    // Zistime ci sme v stave refreshovania podla uiState
    val isRefreshing = when (uiState) {
        is MarsUiState.Loading -> true
        is MarsUiState.Success -> (uiState as MarsUiState.Success).isRefreshing
        is MarsUiState.Error -> false
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        val currentFilter by viewModel.currentFilter.collectAsState()
        
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MarsFilter.entries.forEach { filter ->
                FilterChip(
                    selected = currentFilter == filter,
                    onClick = { viewModel.setFilter(filter) },
                    label = { Text(filter.label) }
                )
            }
        }
        
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refreshData() },
            state = pullRefreshState,
            modifier = Modifier.fillMaxSize()
        ) {
            when (val state = uiState) {
                is MarsUiState.Loading -> {
                    // Loading handled visually by PullToRefreshBox
                }
                is MarsUiState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state.errorMessage != null) {
                            Text(
                                text = "Nepodarilo sa obnoviť dáta: ${state.errorMessage}",
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(150.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            items(state.properties, key = { it.id }) { property ->
                                PropertyCard(property)
                            }
                        }
                    }
                }
                is MarsUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(text = "Chyba: ${state.message}", color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.refreshData() }) {
                            Text("Skúsiť znova")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PropertyCard(property: MarsPropertyDto) {
    Card(modifier = Modifier.padding(4.dp).fillMaxWidth().height(200.dp)) {
        Column {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(property.imgSrc.replace("http://", "https://"))
                    .crossfade(true)
                    .build(),
                contentDescription = "Mars property",
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = "$${property.price}", 
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (property.type == "rent") "Prenájom" else "Predaj", 
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}