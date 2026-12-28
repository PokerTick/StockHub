package com.example.mimeproductivity.core.state

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SaveState { IDLE, SAVING, SAVED, FAILED, LIMIT_REACHED }

// One write at a time, so a double tap on a slow network cannot save twice.
class SaveAction(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(SaveState.IDLE)
    val state = _state.asStateFlow()

    // Why the last write failed, when the server said so. Kept after reset, which screens call first.
    var errorMessage: String? = null
        private set

    fun run(write: suspend () -> Unit) {
        if (_state.value == SaveState.SAVING) return
        _state.value = SaveState.SAVING
        errorMessage = null
        scope.launch {
            _state.value = try {
                write()
                SaveState.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (e: DailyLimitException) {
                SaveState.LIMIT_REACHED
            } catch (e: ServerMessageException) {
                errorMessage = e.message
                SaveState.FAILED
            } catch (e: Exception) {
                SaveState.FAILED
            }
        }
    }

    fun reset() {
        if (_state.value != SaveState.SAVING) _state.value = SaveState.IDLE
    }
}
