package top.app.market.domain.model.installer

import top.app.market.domain.model.install.InstallFailureCode

sealed interface InstallerFallbackTarget {
    data object Standard : InstallerFallbackTarget
    data class ThirdParty(val packageName: String) : InstallerFallbackTarget
}

object InstallerFallbackResolver {
    private fun isEligibleFailure(primaryMode: InstallerMode, failureCode: InstallFailureCode): Boolean = when (primaryMode) {
        InstallerMode.SHIZUKU ->
            failureCode == InstallFailureCode.SHIZUKU_UNAVAILABLE ||
                failureCode == InstallFailureCode.SHIZUKU_PERMISSION_DENIED

        InstallerMode.DHIZUKU ->
            failureCode == InstallFailureCode.DHIZUKU_UNAVAILABLE ||
                failureCode == InstallFailureCode.DHIZUKU_PERMISSION_DENIED

        InstallerMode.ROOT -> failureCode == InstallFailureCode.ROOT_UNAVAILABLE
        InstallerMode.STANDARD, InstallerMode.THIRD_PARTY -> false
    }

    fun resolve(
        primaryMode: InstallerMode,
        failureCode: InstallFailureCode,
        fallbackMode: InstallerFallbackMode,
        fallbackThirdPartyPackage: String,
        isThirdPartyAvailable: (String) -> Boolean,
    ): InstallerFallbackTarget? {
        if (!isEligibleFailure(primaryMode, failureCode)) return null
        return when (fallbackMode) {
            InstallerFallbackMode.NONE -> null
            InstallerFallbackMode.STANDARD -> InstallerFallbackTarget.Standard
            InstallerFallbackMode.THIRD_PARTY -> {
                val targetPackage = fallbackThirdPartyPackage.trim()
                if (targetPackage.isNotBlank() && isThirdPartyAvailable(targetPackage)) {
                    InstallerFallbackTarget.ThirdParty(targetPackage)
                } else {
                    InstallerFallbackTarget.Standard
                }
            }
        }
    }
}
