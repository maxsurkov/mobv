package com.example.zadaniemobv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zadaniemobv.data.*
import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Screen { LOBBY, GAME, RESULT, HISTORY, DETAIL, CHALLENGES, PROFILE }
enum class HistorySort(val label: String) { NEWEST("Najnovšie"), SCORE("Najlepšie skóre"), TIME("Najrýchlejšie") }
data class GameUi(
    val question: Question? = null, val number: Int = 1, val correct: Int = 0,
    val remainingMillis: Long = GameSession.LIMIT, val elapsedMillis: Long = 0,
    val ready: Boolean = false, val loading: Boolean = false, val error: String? = null,
    val saving: Boolean = false, val canAbandon: Boolean = true
)
data class QuizUiState(
    val screen: Screen = Screen.LOBBY,
    val config: QuizConfig = QuizConfig(), val categories: List<Category> = emptyList(),
    val categoriesLoading: Boolean = true, val categoryError: String? = null,
    val game: GameUi = GameUi(), val result: GameEntity? = null,
    val detail: GameDetail? = null, val detailLoading: Boolean = false,
    val error: String? = null, val profileSaving: Boolean = false,
    val historySort: HistorySort = HistorySort.NEWEST, val historyCategory: String? = null
)
class QuizViewModel(
    private val repository: QuizRepository,
    private val profiles: ProfileStore,
    private val tick: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val wall: () -> Long = System::currentTimeMillis,
    private val notifyBest: (Int) -> Unit = {}
) : ViewModel() {
    private val mutableState = MutableStateFlow(QuizUiState())
    val state = mutableState.asStateFlow()
    val profile: StateFlow<Profile?> = profiles.profile
        .catch { mutableState.update { it.copy(error = "Profil sa nepodarilo načítať. Reštartujte aplikáciu.") } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val games = repository.games.catch {
        mutableState.update { it.copy(error = "Históriu sa nepodarilo načítať. Reštartujte aplikáciu.") }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val mutableToday = MutableStateFlow(LocalDate.now())
    val today = mutableToday.asStateFlow()
    private var session: GameSession? = null
    private val queue = ArrayDeque<Question>()
    private var batchJob: Job? = null
    private var timerJob: Job? = null
    private var saveJob: Job? = null
    private var detailJob: Job? = null
    private var pending: CompletedGame? = null
    private var gameStartTick = 0L

    init {
        loadCategories()
        viewModelScope.launch { while (isActive) { mutableToday.value = LocalDate.now(); delay(30_000) } }
    }
    fun loadCategories() {
        if (!state.value.categoriesLoading && state.value.categories.isNotEmpty()) return
        mutableState.update { it.copy(categoriesLoading = true, categoryError = null) }
        viewModelScope.launch {
            repository.categories().fold(
                onSuccess = { list -> mutableState.update { it.copy(categories = list, categoriesLoading = false) } },
                onFailure = { error -> mutableState.update { it.copy(categoriesLoading = false, categoryError = error.message) } })
        }
    }
    fun configure(config: QuizConfig) { if (session == null) mutableState.update { it.copy(config = config) } }
    fun navigate(screen: Screen) {
        if (session != null || pending != null) return
        detailJob?.cancel()
        mutableState.update { it.copy(screen = screen, error = null) }
    }
    fun sort(sort: HistorySort) { mutableState.update { it.copy(historySort = sort) } }
    fun filter(category: String?) { mutableState.update { it.copy(historyCategory = category) } }
    fun saveProfile(name: String, avatar: Int) {
        if (state.value.profileSaving) return
        mutableState.update { it.copy(profileSaving = true, error = null) }
        viewModelScope.launch {
            try {
                profiles.save(name, avatar)
                mutableState.update { it.copy(profileSaving = false, screen = Screen.LOBBY) }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) {
                mutableState.update { it.copy(profileSaving = false, error = "Profil sa nepodarilo uložiť. Skúste znova.") }
            }
        }
    }
    fun markOpened() {
        mutableToday.value = LocalDate.now()
        viewModelScope.launch {
            try { profiles.markOpened(wall()) } catch (e: CancellationException) { throw e } catch (_: Exception) { }
        }
    }
    fun start() {
        if (state.value.screen == Screen.GAME || pending != null) return
        queue.clear()
        mutableState.update { it.copy(screen = Screen.GAME, result = null, game = GameUi(loading = true), error = null) }
        fetchBatch()
    }
    private fun fetchBatch() {
        if (batchJob?.isActive == true) return
        val config = state.value.config
        mutableState.update { it.copy(game = it.game.copy(loading = true, error = null)) }
        batchJob = viewModelScope.launch {
            repository.questions(config).fold(onSuccess = { questions ->
                queue.addAll(questions)
                if (session == null) {
                    gameStartTick = tick()
                    session = GameSession(config, wall(), gameStartTick)
                    startTimer()
                }
                mutableState.update { it.copy(game = it.game.copy(loading = false, error = null)) }
                if (session?.question == null) offerNext()
            }, onFailure = { error ->
                mutableState.update { it.copy(game = it.game.copy(loading = false, error = error.message)) }
            })
            batchJob = null
        }
    }
    private fun offerNext() {
        val active = session ?: return
        if (active.finished) return
        if (queue.isEmpty()) {
            mutableState.update { it.copy(game = it.game.copy(question = null, ready = false, number = active.number)) }
            if (state.value.game.error == null) fetchBatch()
            return
        }
        active.offer(queue.removeFirst())
        mutableState.update { it.copy(game = it.game.copy(question = active.question, number = active.number,
            correct = active.answers.count { answer -> answer.correct }, remainingMillis = GameSession.LIMIT, ready = false)) }
        if (active.config.mode == GameMode.MARATHON && queue.size <= 10 && state.value.game.error == null) fetchBatch()
    }
    fun questionShown(number: Int) {
        val active = session ?: return
        if (active.number != number || active.finished) return
        active.markShown(tick())
        mutableState.update { it.copy(game = it.game.copy(ready = true)) }
    }
    fun answer(number: Int, index: Int?) {
        val active = session ?: return
        if (active.number != number) return
        active.answer(index, tick()) ?: return
        mutableState.update { it.copy(game = it.game.copy(question = null, ready = false)) }
        if (active.finished) {
            timerJob?.cancel()
            batchJob?.cancel()
            batchJob = null
            val now = wall()
            pending = active.complete(now, Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate())
            saveResult()
        } else offerNext()
    }
    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val active = session ?: break
                val remaining = active.remainingMillis(tick())
                mutableState.update { it.copy(game = it.game.copy(remainingMillis = remaining,
                    elapsedMillis = (tick() - gameStartTick).coerceAtLeast(0))) }
                if (active.shownAt != null && remaining == 0L) answer(active.number, null)
                delay(100)
            }
        }
    }
    fun retryGame() { if (pending != null) saveResult() else fetchBatch() }
    private fun saveResult() {
        val completed = pending ?: return
        if (saveJob?.isActive == true) return
        mutableState.update { it.copy(game = it.game.copy(saving = true, loading = false, error = null, canAbandon = false)) }
        saveJob = viewModelScope.launch {
            repository.save(completed).fold(onSuccess = { game ->
                session = null
                pending = null
                queue.clear()
                mutableState.update { it.copy(screen = Screen.RESULT, result = game, game = GameUi()) }
                if (game.personalBest) notifyBest(game.correct)
            }, onFailure = { error ->
                mutableState.update { it.copy(game = it.game.copy(saving = false,
                    error = "Výsledok nie je uložený. ${error.message}")) }
            })
        }
    }
    fun abandon() {
        if (pending != null) return
        timerJob?.cancel(); batchJob?.cancel(); batchJob = null
        session = null; queue.clear()
        mutableState.update { it.copy(screen = Screen.LOBBY, game = GameUi()) }
    }
    fun showDetail(id: String) {
        if (session != null || pending != null) return
        detailJob?.cancel()
        mutableState.update { it.copy(screen = Screen.DETAIL, detail = null, detailLoading = true, error = null) }
        detailJob = viewModelScope.launch {
            repository.detail(id).fold(
                onSuccess = { detail -> mutableState.update { it.copy(detail = detail, detailLoading = false) } },
                onFailure = { error -> mutableState.update { it.copy(error = error.message, detailLoading = false) } })
        }
    }
}
