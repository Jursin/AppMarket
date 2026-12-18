package top.app.market.domain.repository

import top.app.market.domain.model.installer.SavedPackage

interface SavedPackageRepository {
    suspend fun list(): List<SavedPackage>
    suspend fun install(id: String)
    suspend fun delete(id: String)
}
