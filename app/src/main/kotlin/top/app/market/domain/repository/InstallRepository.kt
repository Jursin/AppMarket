package top.app.market.domain.repository

import kotlinx.coroutines.flow.Flow
import top.app.market.domain.model.install.InstallEvent
import top.app.market.domain.model.install.InstallRequest
import top.app.market.domain.model.installer.InstallerMode

interface InstallRepository {
    fun install(request: InstallRequest): Flow<InstallEvent>
    suspend fun cancel(id: String)
    suspend fun requestAuthorization(mode: InstallerMode)

    suspend fun reclaimSessions(retainedSessionIds: Set<Int>) = Unit
}
