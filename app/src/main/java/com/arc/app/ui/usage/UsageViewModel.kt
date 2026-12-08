package com.arc.app.ui.usage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.arc.app.data.usage.UsageRepository
import com.arc.app.data.usage.UsageResult
import com.arc.app.system.usage.AppUsage
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UsageUiState(val date: LocalDate = LocalDate.now(), val loading: Boolean = false, val result: UsageResult? = null, val error: Boolean = false, val hasAccess: Boolean = false)

data class TrendDay(val date: LocalDate, val observedMs: Long?)

data class AppDayUsage(val date: LocalDate, val durationMs: Long?, val source: String)
data class AppHistoryState(val app: AppUsage, val loading: Boolean = true, val days: List<AppDayUsage> = emptyList())

class UsageViewModel(private val repository: UsageRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(UsageUiState())
    val state: StateFlow<UsageUiState> = mutableState.asStateFlow()
    private var refreshJob: Job? = null
    private var trendJob: Job? = null
    private val mutableTrend = MutableStateFlow<List<TrendDay>>(emptyList())
    val trend: StateFlow<List<TrendDay>> = mutableTrend.asStateFlow()

    private fun loadTrend(endDate: LocalDate) {
        trendJob?.cancel()
        mutableTrend.value = emptyList()
        trendJob = viewModelScope.launch {
            val days = mutableListOf<TrendDay>()
            for (offset in 6L downTo 0L) {
                val date = endDate.minusDays(offset)
                val total = try {
                    when (val result = repository.read(date, ZoneId.systemDefault())) {
                        is UsageResult.Current -> result.data.totalObservedMs
                        is UsageResult.Cached -> result.totalObservedMs
                        else -> null
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled } catch (_: Exception) { null }
                days.add(TrendDay(date, total))
            }
            mutableTrend.value = days
        }
    }
    private var historyJob: Job? = null
    private val mutableHistory = MutableStateFlow<AppHistoryState?>(null)
    val history: StateFlow<AppHistoryState?> = mutableHistory.asStateFlow()

    fun showAppHistory(app: AppUsage) {
        historyJob?.cancel()
        val endDate = mutableState.value.date
        mutableHistory.value = AppHistoryState(app)
        historyJob = viewModelScope.launch {
            val days = mutableListOf<AppDayUsage>()
            for (offset in 0L..6L) {
                val date = endDate.minusDays(offset)
                val entry = try {
                    when (val result = repository.read(date, ZoneId.systemDefault())) {
                        is UsageResult.Current -> AppDayUsage(date, result.data.apps.firstOrNull { it.packageName == app.packageName }?.durationMs, "Observed · partial")
                        is UsageResult.Cached -> AppDayUsage(date, result.apps.firstOrNull { it.packageName == app.packageName }?.durationMs, "Saved · partial")
                        else -> AppDayUsage(date, null, "No record available")
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                  catch (_: Exception) { AppDayUsage(date, null, "Couldn’t load this day") }
                days.add(entry)
            }
            mutableHistory.value = AppHistoryState(app, loading = false, days = days)
        }
    }
    fun closeAppHistory() { historyJob?.cancel(); mutableHistory.value = null }

    fun selectDate(date: LocalDate) {
        refreshJob?.cancel()
        mutableState.value = UsageUiState(date = date, loading = true, hasAccess = repository.hasAccess())
        loadTrend(date)
        refreshJob = viewModelScope.launch {
            try {
                val result = repository.read(date, ZoneId.systemDefault())
                mutableState.value = UsageUiState(date = date, result = result, hasAccess = repository.hasAccess())
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = UsageUiState(date = date, error = true, hasAccess = repository.hasAccess())
            }
        }
    }
    fun refresh() = selectDate(mutableState.value.date)

    class Factory(private val repository: UsageRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(UsageViewModel::class.java))
            return UsageViewModel(repository) as T
        }
    }
}
