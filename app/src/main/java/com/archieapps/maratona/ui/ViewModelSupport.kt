package com.archieapps.maratona.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.archieapps.maratona.AppContainer
import com.archieapps.maratona.MaratonaApplication
import com.archieapps.maratona.core.data.DataChanges
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

interface RefreshesOnDataChange {
    fun onDataChanged()
}

private const val SETTLE_MS = 300L
private const val TRACKER_KEY = "maratona.dataChangeTracker"

class DataChangeTracker(var seenVersion: Long) : AutoCloseable {
    override fun close() = Unit
}

fun trackDataChanges(viewModel: ViewModel, changes: DataChanges) {
    if (viewModel is RefreshesOnDataChange) {
        viewModel.addCloseable(TRACKER_KEY, DataChangeTracker(changes.version.value))
    }
}

@Composable
fun DataChangeEffect(viewModel: ViewModel, changes: DataChanges) {
    if (viewModel !is RefreshesOnDataChange) return
    val tracker = viewModel.getCloseable<DataChangeTracker>(TRACKER_KEY) ?: return
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            changes.version.collectLatest { version ->
                if (version > tracker.seenVersion) {
                    delay(SETTLE_MS)
                    if (version > tracker.seenVersion) {
                        tracker.seenVersion = version
                        viewModel.onDataChanged()
                    }
                }
            }
        }
    }
}

@Composable
fun container(): AppContainer = (LocalContext.current.applicationContext as MaratonaApplication).container

@Composable
inline fun <reified VM : ViewModel> maratonaViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM,
): VM {
    val app = container()
    val viewModel = viewModel<VM>(
        key = key,
        factory = viewModelFactory {
            initializer { create(app).also { trackDataChanges(it, app.dataChanges) } }
        },
    )
    DataChangeEffect(viewModel, app.dataChanges)
    return viewModel
}
