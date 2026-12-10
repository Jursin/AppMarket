package top.app.market.install

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.os.Bundle
import android.util.TypedValue
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import top.app.market.R
import top.app.market.data.install.HyperOsFocusCapability.FocusMode
import kotlin.math.roundToInt

// 超级岛载荷：param_v2 JSON 与 miui.focus.pics 图片表分开写入通知 extras
internal object MiIslandExtras {

    enum class Kind { DOWNLOADING, INSTALLING, SUCCESS, FAILED }

    data class Action(
        val title: String,
        val pendingIntent: PendingIntent,
        val intentUri: String,
    )

    fun pics(
        context: Context,
        kind: Kind,
        appIcon: Bitmap?,
        actions: List<Action>,
    ): Bundle {
        val store = storeBitmap(context)
        val app = appIcon ?: store
        val bundle = Bundle().apply {
            putParcelable("miui.focus.pic_app_icon", icon(context, app, 56f))
            putParcelable("miui.focus.pic_aod_icon", icon(context, store, 56f))
            putParcelable(PIC_BIG, icon(context, store, 22f))
            putParcelable(PIC_SMALL, icon(context, store, if (kind == Kind.INSTALLING) 22f else 14f))
        }
        if (kind == Kind.SUCCESS) {
            bundle.putParcelable(PIC_SUCCESS, successIcon(context, 48f))
            bundle.putParcelable(PIC_SUCCESS_SMALL, successIcon(context, 24f))
        }
        if (kind == Kind.DOWNLOADING) {
            bundle.putParcelable(PIC_DOWNLOADING, pauseIcon(context, dark = false))
            bundle.putParcelable("${PIC_DOWNLOADING}_dark", pauseIcon(context, dark = true))
        }
        val first = actions.firstOrNull()
        if (first != null) {
            val action = Notification.Action.Builder(
                Icon.createWithResource(context, R.drawable.ic_notification),
                first.title,
                first.pendingIntent,
            ).build()
            bundle.putBundle(
                "miui.focus.actions",
                Bundle().apply { putParcelable("miui.focus.action_pause_or_resume", action) },
            )
        }
        return bundle
    }

    fun param(
        mode: FocusMode,
        kind: Kind,
        status: String,
        title: String,
        content: String,
        percent: Int?,
        actions: List<Action>,
    ): String {
        val isOs3 = mode == FocusMode.OS3
        val progress = percent ?: 100
        val alert = kind == Kind.SUCCESS || kind == Kind.FAILED
        val layout = if (isOs3) {
            os3Layout(kind, status, progress)
        } else {
            os2Layout(status, progress)
        }
        val params = ParamsV2(
            islandFirstFloat = alert,
            enableFloat = alert,
            updatable = !alert,
            timeout = if (alert) 10 else 30,
            ticker = status,
            aodTitle = status,
            paramIsland = layout,
            chatInfo = ChatInfo(title = title, content = content),
            actions = islandActions(mode, kind, progress, actions),
        )
        return json.encodeToString(Params(params))
    }

    private fun os3Layout(kind: Kind, status: String, progress: Int): IslandLayout =
        when (kind) {
            Kind.SUCCESS -> IslandLayout(
                islandTimeout = 10,
                bigIslandArea = BigIslandArea(
                    imageTextInfoLeft = TextImageInfo(textInfo = TextInfo(status)),
                    picInfo = ImageInfo(pic = PIC_SUCCESS),
                ),
                smallIslandArea = SmallIslandArea(
                    CombinePicInfo(
                        picInfo = ImageInfo(pic = PIC_SMALL),
                        smallPicInfo = ImageInfo(type = 5, pic = PIC_SUCCESS_SMALL),
                    ),
                ),
            )

            Kind.FAILED -> IslandLayout(
                islandTimeout = 10,
                bigIslandArea = BigIslandArea(imageTextInfoLeft = TextImageInfo(textInfo = TextInfo(status))),
                smallIslandArea = SmallIslandArea(CombinePicInfo(ImageInfo(pic = PIC_SMALL))),
            )

            else -> IslandLayout(
                bigIslandArea = BigIslandArea(
                    imageTextInfoLeft = TextImageInfo(
                        picInfo = ImageInfo(pic = PIC_BIG),
                        textInfo = TextInfo(status),
                    ),
                    progressTextInfo = ProgressTextInfo(
                        progressInfo = ProgressInfo(progress),
                        picInfo = ImageInfo(type = 5, pic = PIC_BIG),
                    ),
                ),
                smallIslandArea = SmallIslandArea(
                    CombinePicInfo(
                        picInfo = ImageInfo(type = 5, pic = PIC_SMALL),
                        progressInfo = ProgressInfo(progress, colorUnReach = "#D9D9D9"),
                    ),
                ),
            )
        }

    private fun os2Layout(status: String, progress: Int): IslandLayout =
        IslandLayout(
            bigIslandArea = BigIslandArea(
                imageTextInfoLeft = TextImageInfo(
                    picInfo = ImageInfo(pic = PIC_BIG),
                    textInfo = TextInfo(status),
                ),
                textInfo = TextInfo(status),
            ),
            smallIslandArea = SmallIslandArea(
                CombinePicInfo(
                    picInfo = ImageInfo(type = 5, pic = PIC_SMALL),
                    progressInfo = ProgressInfo(progress, colorUnReach = "#D9D9D9"),
                ),
            ),
        )

    private fun islandActions(mode: FocusMode, kind: Kind, progress: Int, actions: List<Action>): List<IslandAction> {
        if (mode == FocusMode.OS2) {
            return listOf(
                IslandAction(
                    type = 0,
                    progressInfo = ActionProgressInfo(progress),
                    action = "miui.focus.action_pause_or_resume",
                ),
            )
        }
        if (kind != Kind.DOWNLOADING) {
            return actions.take(2).map { item ->
                IslandAction(
                    type = 2,
                    clickWithCollapse = true,
                    actionTitle = item.title,
                    actionTitleColor = "#FFFFFF",
                    actionTitleColorDark = "#FFFFFF",
                    actionBgColor = "#4788FF",
                    actionBgColorDark = "#4788FF",
                    actionIntentType = 2,
                    actionIntent = item.intentUri,
                )
            }
        }
        return actions.take(2).map { item ->
            IslandAction(
                type = 1,
                progressInfo = ActionProgressInfo(progress, actionBgColor = "#0000FF"),
                actionIcon = PIC_DOWNLOADING,
                actionIconDark = "${PIC_DOWNLOADING}_dark",
                actionTitle = "111",
                actionTitleColor = "#006EFF",
                actionTitleColorDark = "#006EFF",
                actionBgColor = "#0000FF",
                actionIntentType = 2,
                actionIntent = item.intentUri,
            )
        }
    }

    private fun storeBitmap(context: Context): Bitmap {
        val drawable = context.packageManager.getApplicationIcon(context.packageName)
        return if (drawable is BitmapDrawable && drawable.bitmap != null) {
            drawable.bitmap
        } else {
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
            bitmap
        }
    }

    private fun icon(context: Context, bitmap: Bitmap, dp: Float): Icon {
        val size = dp(context, dp)
        return Icon.createWithBitmap(bitmap.scale(size, size, true))
    }

    private fun successIcon(context: Context, dp: Float): Icon {
        val size = dp(context, dp)
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF35C759.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.color = 0xFFFFFFFF.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size / 11f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(
            Path().apply {
                moveTo(size * 0.26f, size * 0.52f)
                lineTo(size * 0.44f, size * 0.7f)
                lineTo(size * 0.76f, size * 0.32f)
            },
            paint,
        )
        return Icon.createWithBitmap(bitmap)
    }

    private fun pauseIcon(context: Context, dark: Boolean): Icon {
        val size = dp(context, 24f)
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0xFFFFFFFF.toInt() else 0xFF006EFF.toInt()
        }
        val canvas = Canvas(bitmap)
        val bar = size / 8f
        canvas.drawRoundRect(size * 0.32f, size * 0.25f, size * 0.32f + bar, size * 0.75f, bar / 2f, bar / 2f, paint)
        canvas.drawRoundRect(size * 0.68f - bar, size * 0.25f, size * 0.68f, size * 0.75f, bar / 2f, bar / 2f, paint)
        return Icon.createWithBitmap(bitmap)
    }

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).roundToInt()

    private const val PIC_BIG = "miui.focus.pic_app_icon_big_island"
    private const val PIC_SMALL = "miui.focus.pic_app_icon_small_island"
    private const val PIC_SUCCESS = "miui.focus.pic_install_success"
    private const val PIC_SUCCESS_SMALL = "miui.focus.pic_install_success_small_icon"
    private const val PIC_DOWNLOADING = "miui.focus.pic_action_downloading"

    private val json = Json { encodeDefaults = true; explicitNulls = false }
}

@Serializable
private data class Params(@SerialName("param_v2") val paramV2: ParamsV2)

@Serializable
private data class ParamsV2(
    val protocol: Int = 1,
    val islandFirstFloat: Boolean,
    val enableFloat: Boolean,
    val updatable: Boolean,
    val timeout: Int,
    val business: String = "app_download",
    val reopen: String = "reopen",
    val ticker: String,
    @SerialName("tickerPic") val tickerPic: String = "miui.focus.pic_aod_icon",
    @SerialName("tickerPicDark") val tickerPicDark: String = "miui.focus.pic_aod_icon",
    val aodTitle: String,
    val aodPic: String = "miui.focus.pic_aod_icon",
    @SerialName("param_island") val paramIsland: IslandLayout,
    val chatInfo: ChatInfo,
    val actions: List<IslandAction> = emptyList(),
)

@Serializable
private data class ChatInfo(
    val picProfile: String = "miui.focus.pic_app_icon",
    val title: String,
    val content: String,
    val colorTitle: String = "#000000",
    val colorTitleDark: String = "#FFFFFF",
    val colorContent: String = "#000000",
    val colorContentDark: String = "#FFFFFF",
)

@Serializable
private data class IslandLayout(
    val islandProperty: Int = 1,
    val islandTimeout: Int? = null,
    val bigIslandArea: BigIslandArea,
    val smallIslandArea: SmallIslandArea,
)

@Serializable
private data class BigIslandArea(
    val imageTextInfoLeft: TextImageInfo,
    val progressTextInfo: ProgressTextInfo? = null,
    val picInfo: ImageInfo? = null,
    val textInfo: TextInfo? = null,
)

@Serializable
private data class TextImageInfo(
    val type: Int = 1,
    val picInfo: ImageInfo? = null,
    val textInfo: TextInfo,
)

@Serializable
private data class TextInfo(val title: String)

@Serializable
private data class ImageInfo(
    val type: Int = 1,
    val pic: String,
)

@Serializable
private data class ProgressTextInfo(
    val progressInfo: ProgressInfo,
    val picInfo: ImageInfo? = null,
)

@Serializable
private data class ProgressInfo(
    val progress: Int,
    val colorReach: String = "#4788FF",
    val colorUnReach: String = "#66ffffff",
    val isCCW: Boolean = true,
)

@Serializable
private data class SmallIslandArea(val combinePicInfo: CombinePicInfo)

@Serializable
private data class CombinePicInfo(
    val picInfo: ImageInfo,
    val progressInfo: ProgressInfo? = null,
    val smallPicInfo: ImageInfo? = null,
)

@Serializable
private data class IslandAction(
    val type: Int,
    val clickWithCollapse: Boolean? = null,
    val progressInfo: ActionProgressInfo? = null,
    val actionIcon: String? = null,
    val actionIconDark: String? = null,
    val actionTitle: String? = null,
    val actionTitleColor: String? = null,
    val actionTitleColorDark: String? = null,
    val actionBgColor: String? = null,
    val actionBgColorDark: String? = null,
    val actionIntentType: Int? = null,
    val actionIntent: String? = null,
    val action: String? = null,
)

@Serializable
private data class ActionProgressInfo(
    val progress: Int,
    val colorProgress: String = "#3482FF",
    val colorProgressDark: String = "#4788FF",
    val colorProgressEnd: String = "#D9D9D9",
    val colorProgressEndDark: String = "#D9D9D9",
    val actionBgColor: String? = null,
    val isCCW: Boolean = true,
)
