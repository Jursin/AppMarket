package top.app.market.domain.repository

fun interface AccountRepository {
    fun cookie(): String

    fun security(): String = ""
}
