package com.archieapps.maratona.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.net.SessionExpired
import com.archieapps.maratona.ui.component.ErrorState
import com.archieapps.maratona.ui.component.LoadingBox
import com.archieapps.maratona.ui.component.NoticeEffect
import com.archieapps.maratona.ui.component.friendly
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Loaded<T>(
    val data: T? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val busy: Boolean = false,
)

abstract class LoadViewModel<T> : ViewModel(), RefreshesOnDataChange {
    private val _state = MutableStateFlow(Loaded<T>())
    val state: StateFlow<Loaded<T>> = _state.asStateFlow()
    private var job: Job? = null

    protected abstract suspend fun fetch(): T

    fun refresh() = load(refreshing = true)

    protected fun load(refreshing: Boolean = false) {
        job?.cancel()
        _state.update { it.copy(loading = it.data == null, refreshing = refreshing && it.data != null, error = null) }
        job = viewModelScope.launch {
            try {
                val data = fetch()
                _state.update { it.copy(data = data, loading = false, refreshing = false, error = null) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (expired: SessionExpired) {
                _state.update { it.copy(loading = false, refreshing = false) }
            } catch (error: Throwable) {
                _state.update {
                    if (it.data == null) it.copy(loading = false, refreshing = false, error = error.friendly())
                    else it.copy(loading = false, refreshing = false, notice = error.friendly())
                }
            }
        }
    }

    override fun onDataChanged() {
        if (job?.isActive != true) load(refreshing = false)
    }

    protected fun reload() {
        job?.cancel()
        _state.update { it.copy(data = null) }
        load()
    }

    protected fun updateData(transform: (T) -> T) {
        _state.update { state -> state.data?.let { state.copy(data = transform(it)) } ?: state }
    }

    protected fun notify(message: String) {
        _state.update { it.copy(notice = message) }
    }

    fun consumeNotice() {
        _state.update { it.copy(notice = null) }
    }

    protected fun act(success: String? = null, onDone: () -> Unit = {}, block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
                _state.update { it.copy(busy = false, notice = success ?: it.notice) }
                onDone()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (expired: SessionExpired) {
                _state.update { it.copy(busy = false) }
            } catch (error: Throwable) {
                _state.update { it.copy(busy = false, notice = error.friendly()) }
            }
        }
    }
}

@Composable
fun <T> LoadedContent(
    state: Loaded<T>,
    onRetry: () -> Unit,
    onConsumeNotice: () -> Unit,
    placeholder: @Composable () -> Unit = { LoadingBox() },
    content: @Composable (T) -> Unit,
) {
    NoticeEffect(state.notice, onConsumeNotice)
    val data = state.data
    when {
        data != null -> content(data)
        state.error != null -> ErrorState(message = state.error, onRetry = onRetry)
        else -> placeholder()
    }
}
