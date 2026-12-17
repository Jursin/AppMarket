package top.app.market.domain.model.market

data class AppComment(
    val userName: String,
    val content: String,
    val score: Double,
    val avatar: String = "",
    val date: String = "",
    val likeCount: Long = 0L,
    val versionName: String = "",
)

data class AppComments(
    val items: List<AppComment>,
    val totalCount: Long,
    val nextCursor: String? = null,
    val hasMore: Boolean? = null,
)
