package top.app.market.data.install.backend

import android.content.Context
import android.content.pm.PackageManager
import com.rosan.dhizuku.api.Dhizuku
import com.rosan.dhizuku.api.DhizukuRequestPermissionListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import top.app.market.data.install.InstallPipelineException
import top.app.market.domain.model.install.InstallFailureCode
import top.app.market.domain.model.installer.InstallerMode
import kotlin.time.Duration.Companion.milliseconds

internal class DhizukuInstallerBackend(
    private val context: Context,
    private val factory: PrivilegedPackageInstallerFactory,
) : InstallerBackend {
    override val mode: InstallerMode = InstallerMode.DHIZUKU

    override suspend fun open(callerPackageName: String): PackageInstallerAccess {
        requestAuthorization()
        val dhizukuCallerPackage = try {
            Dhizuku.getOwnerPackageName()
        } catch (error: Throwable) {
            throw InstallPipelineException(
                InstallFailureCode.DHIZUKU_UNAVAILABLE,
                "Unable to resolve Dhizuku owner package",
                error,
            )
        }
        if (dhizukuCallerPackage.isNullOrBlank()) {
            throw InstallPipelineException(
                InstallFailureCode.DHIZUKU_UNAVAILABLE,
                "Dhizuku owner package is unavailable",
            )
        }
        return try {
            factory.create(
                wrapBinder = { binder -> Dhizuku.binderWrapper(binder) },
                callerPackageName = dhizukuCallerPackage,
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: InstallPipelineException) {
            throw error
        } catch (error: Throwable) {
            throw InstallPipelineException(
                InstallFailureCode.DHIZUKU_UNAVAILABLE,
                error.message ?: "Dhizuku installer is unavailable",
                error,
            )
        }
    }

    override suspend fun requestAuthorization() = withContext(Dispatchers.IO) {
        val available = call(InstallFailureCode.DHIZUKU_UNAVAILABLE, "Dhizuku service is unavailable") {
            Dhizuku.init(context)
        }
        if (!available) {
            throw InstallPipelineException(
                InstallFailureCode.DHIZUKU_UNAVAILABLE,
                "Dhizuku service is not installed or not running",
            )
        }
        val granted = call(InstallFailureCode.DHIZUKU_UNAVAILABLE, "Unable to check Dhizuku permission") {
            Dhizuku.isPermissionGranted()
        }
        if (!granted) {
            val result = CompletableDeferred<Int>()
            call(InstallFailureCode.DHIZUKU_PERMISSION_DENIED, "Unable to request Dhizuku permission") {
                Dhizuku.requestPermission(object : DhizukuRequestPermissionListener() {
                    override fun onRequestPermission(grantResult: Int) {
                        result.complete(grantResult)
                    }
                })
            }
            val grantResult = try {
                withTimeout(60_000L.milliseconds) { result.await() }
            } catch (error: TimeoutCancellationException) {
                throw InstallPipelineException(
                    InstallFailureCode.DHIZUKU_PERMISSION_DENIED,
                    "Dhizuku permission request timed out",
                    error,
                )
            }
            if (grantResult != PackageManager.PERMISSION_GRANTED) {
                throw InstallPipelineException(
                    InstallFailureCode.DHIZUKU_PERMISSION_DENIED,
                    "Dhizuku permission was denied",
                )
            }
        }
    }

    private inline fun <T> call(code: InstallFailureCode, message: String, block: () -> T): T =
        try {
            block()
        } catch (error: Throwable) {
            throw InstallPipelineException(code, message, error)
        }
}
