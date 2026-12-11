package top.app.market.platform

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object UpdateCheckSignals {
    private val _foregroundEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val foregroundEvents: SharedFlow<Unit> = _foregroundEvents.asSharedFlow()
    private val _backgroundEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val backgroundEvents: SharedFlow<Unit> = _backgroundEvents.asSharedFlow()

    private val _updatesFound = MutableSharedFlow<UpdatesFound>(extraBufferCapacity = 1)
    val updatesFound: SharedFlow<UpdatesFound> = _updatesFound.asSharedFlow()

    data class UpdatesFound(val count: Int, val names: List<String>)

    fun notifyForeground() {
        _foregroundEvents.tryEmit(Unit)
    }

    fun notifyBackground() {
        _backgroundEvents.tryEmit(Unit)
    }

    fun notifyUpdatesFound(count: Int, names: List<String>) {
        _updatesFound.tryEmit(UpdatesFound(count, names))
    }
}
