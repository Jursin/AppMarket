package top.app.market.domain.model.download

data class DownloadPatch(
    val url: String,
    val size: Long,
    val hash: String = "",
    val version: Int = 0,
    val oldApkHash: String = "0",
    /** 补丁格式，由来源选定（普通文件、SFPat21、OPPO OFbF 等） */
    val protocol: String = DownloadPatchProtocol.FILE,
    /** 请求头可能独立签名，与整包请求分开 */
    val requestHeaders: Map<String, String> = emptyMap(),
)

object DownloadPatchProtocol {
    const val FILE = "file"
    const val SFPATCH = "sfpatch"
    const val VCDIFF = "vcdiff"
}
