package top.app.market.domain.repository

import top.app.market.domain.model.update.AppReleaseInfo

interface AppUpdateRepository {
    suspend fun checkForUpdate(currentVersionName: String): AppReleaseInfo?
}
