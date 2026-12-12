package top.app.market.ui.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import top.app.market.R
import top.app.market.platform.AppStrings
import kotlin.math.round
import kotlin.time.Clock
import kotlin.time.Instant

/** 大小标签：不足 1000MB 显示 "12.3MB"，否则 "1.5GB"；非正数返回空串。 */
fun formatSize(size: Long): String {
    if (size <= 0) return ""
    val mb = size / 1024.0 / 1024.0
    val scaledMb = round(mb * 10).toLong()
    if (scaledMb < 10_000) return "${scaledMb / 10}.${scaledMb % 10}MB"
    val scaledGb = round(mb / 1024 * 10).toLong()
    return "${scaledGb / 10}.${scaledGb % 10}GB"
}

fun formatSpeed(bytesPerSecond: Long): String = if (bytesPerSecond <= 0L) "" else "${formatSize(bytesPerSecond)}/s"

private val wanScale: Long get() = AppStrings.get(R.string.count_wan_scale).toLong()
private val yiScale: Long get() = AppStrings.get(R.string.count_yi_scale).toLong()

/** 人类可读的计数：按当前语言的缩写单位缩放（中文万/亿，英文 K/M）。非正数返回空串。 */
fun formatCount(count: Long): String = when {
    count <= 0 -> ""
    count < wanScale -> count.toString()
    count < yiScale -> oneDecimal(count, wanScale) + AppStrings.get(R.string.count_wan_suffix)
    else -> oneDecimal(count, yiScale) + AppStrings.get(R.string.count_yi_suffix)
}

/** 以 [unit] 为单位缩放并保留一位小数，整数时省略小数部分（5.0 -> "5"）。 */
private fun oneDecimal(value: Long, unit: Long): String {
    val scaled = round(value.toDouble() / unit * 10).toLong()
    return if (scaled % 10 == 0L) "${scaled / 10}" else "${scaled / 10}.${scaled % 10}"
}

fun localDateOf(epochMillis: Long): LocalDate =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date

fun currentLocalDate(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** "HH:mm" 时刻标签（系统时区）。 */
fun formatTimeHm(epochMillis: Long): String {
    val time = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault()).time
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}
