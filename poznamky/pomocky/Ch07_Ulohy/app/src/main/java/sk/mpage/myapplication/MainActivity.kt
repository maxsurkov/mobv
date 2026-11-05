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
    data class Success(val properties: List<MarsPropertyDto>) : MarsUiState
    data class Error(val message: String) : MarsUiState
    object Loading : MarsUiState
}

enum class MarsFilter(val label: String, val typeValue: String?) {
    ALL("Všetky", null),
    RENT("Prenájom", "rent"),
    BUY("Predaj", "buy")
}

class MarsViewModel(private val marsRepository: MarsRepository) : ViewModel() {
    
    private val _marsProperties = MutableStateFlow<List<MarsPropertyDto>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _error = MutableStateFlow<String?>(null)
    
    val currentFilter = MutableStateFlow(MarsFilter.ALL)
    
    val uiState: StateFlow<MarsUiState> = combine(
        _marsProperties, _isLoading, _error, currentFilter
    ) { properties, isLoading, error, filter ->
        when {
            isLoading -> MarsUiState.Loading
            error != null -> MarsUiState.Error(error)
            else -> {
                val filtered = if (filter.typeValue == null) {
                    properties
                } else {
                    properties.filter { it.type == filter.typeValue }
                }
                MarsUiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MarsUiState.Loading
    )

    init {
        getMarsProperties()
    }

    fun getMarsProperties() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                _marsProperties.value = marsRepository.getProperties()
            } catch (e: Exception) {
                _error.value = e.message ?: "Neznáma chyba siete"
            } finally {
                _isLoading.value = false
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
                val repository = NetworkMarsRepository(MarsApi.retrofitService)
                return MarsViewModel(repository) as T
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarsExplorerApp(viewModel: MarsViewModel = viewModel(factory = MarsViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    val isRefreshing = uiState is MarsUiState.Loading
    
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
            onRefresh = { viewModel.getMarsProperties() },
            state = pullRefreshState,
            modifier = Modifier.fillMaxSize()
        ) {
            when (uiState) {
                is MarsUiState.Loading -> {
                    // Loading handled visually by PullToRefreshBox
                }
                is MarsUiState.Success -> {
                    val properties = (uiState as MarsUiState.Success).properties
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(4.dp)
                    ) {
                        items(properties, key = { it.id }) { property ->
                            PropertyCard(property)
                        }
                    }
                }
                is MarsUiState.Error -> {
                    val errorMessage = (uiState as MarsUiState.Error).message
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(text = "Chyba: $errorMessage", color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.getMarsProperties() }) {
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