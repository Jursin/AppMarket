package top.app.market.install

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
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

    enum class Kind { DOWNLOADING, PAUSED, INSTALLING, SUCCESS, FAILED }

    data class Action(
        val title: String,
        val intentUri: String,
        val type: Int,
        val intentType: Int = 2,
    )

    fun pics(
        context: Context,
        kind: Kind,
        appIcon: Bitmap?,
    ): Bundle {
        val store = storeBitmap(context)
        val avatar = appIcon ?: store
        val pics = Bundle().apply {
            putParcelable("miui.focus.pic_app_icon", icon(context, avatar, 56f))
            putParcelable("miui.focus.pic_aod_icon", icon(context, store, 56f))
            putParcelable(PIC_BIG, icon(context, store, 22f))
            putParcelable(PIC_SMALL, icon(context, store, if (kind == Kind.INSTALLING || kind == Kind.SUCCESS) 22f else 14f))
            if (kind == Kind.SUCCESS) {
                putParcelable(PIC_SUCCESS, Icon.createWithResource(context, R.drawable.install_success_icon))
                putParcelable(PIC_SUCCESS_SMALL, Icon.createWithResource(context, R.drawable.install_success_small_icon))
            }
            if (kind != Kind.FAILED) {
                val paused = kind == Kind.PAUSED
                putParcelable(actionIconKey(kind), Icon.createWithResource(context, if (paused) R.drawable.action_island_resume else R.drawable.action_island_pause))
                putParcelable(actionIconDarkKey(kind), Icon.createWithResource(context, if (paused) R.drawable.action_island_resume_dark else R.drawable.action_island_pause_dark))
            }
        }
        return Bundle().apply { putBundle("miui.focus.pics", pics) }
    }

    // 岛浮起开关：JSON 之外系统还会读这三个 extras，缺失时更新可能被当成首次浮起
    fun islandExtras(alert: Boolean): Bundle = Bundle().apply {
        putBoolean("miui.island.firstFloat", alert)
        putBoolean("miui.enableFloat", alert)
        putBoolean("miui.island.updateNoFloat", !alert)
    }

    fun param(
        mode: FocusMode,
        kind: Kind,
        status: String,
        chatTitle: String,
        chatContent: String,
        percent: Int?,
        actions: List<Action>,
    ): String {
        val progress = percent ?: 0
        val alert = kind == Kind.SUCCESS || kind == Kind.FAILED
        val layout = when {
            kind == Kind.SUCCESS -> successLayout(status)
            mode == FocusMode.OS3 -> os3Layout(kind, status, progress)
            else -> os2Layout(kind, status, progress)
        }
        val params = ParamsV2(
            islandFirstFloat = alert,
            enableFloat = alert,
            updatable = !alert,
            timeout = if (kind == Kind.SUCCESS) 1 else if (alert || kind == Kind.PAUSED) 10 else 30,
            ticker = status,
            aodTitle = status,
            reopen = if (alert) null else "close",
            paramIsland = layout,
            chatInfo = ChatInfo(title = chatTitle, content = chatContent),
            actions = islandActions(mode, kind, progress, actions),
        )
        return json.encodeToString(Params(params))
    }

    private fun successLayout(status: String): IslandLayout =
        IslandLayout(
            islandTimeout = 10,
            bigIslandArea = BigIslandArea(
                imageTextInfoLeft = TextImageInfo(
                    picInfo = ImageInfo(pic = PIC_BIG),
                    textInfo = TextInfo(status),
                ),
                picInfo = ImageInfo(pic = PIC_SUCCESS),
            ),
            smallIslandArea = SmallIslandArea(
                CombinePicInfo(
                    picInfo = ImageInfo(pic = PIC_SMALL),
                    smallPicInfo = ImageInfo(type = 5, pic = PIC_SUCCESS_SMALL),
                ),
            ),
        )

    private fun os3Layout(kind: Kind, status: String, progress: Int): IslandLayout =
        when (kind) {
            Kind.FAILED -> IslandLayout(
                islandTimeout = 10,
                bigIslandArea = BigIslandArea(imageTextInfoLeft = TextImageInfo(textInfo = TextInfo(status))),
                smallIslandArea = SmallIslandArea(CombinePicInfo(ImageInfo(pic = PIC_SMALL))),
            )

            Kind.INSTALLING -> IslandLayout(
                bigIslandArea = BigIslandArea(
                    imageTextInfoLeft = TextImageInfo(
                        picInfo = ImageInfo(pic = PIC_BIG),
                        textInfo = TextInfo(status),
                    ),
                ),
                smallIslandArea = SmallIslandArea(CombinePicInfo(ImageInfo(type = 5, pic = PIC_SMALL))),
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

    private fun os2Layout(kind: Kind, status: String, progress: Int): IslandLayout =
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
                    progressInfo = if (kind == Kind.INSTALLING) null else ProgressInfo(progress, colorUnReach = "#D9D9D9"),
                ),
            ),
        )

    private fun islandActions(mode: FocusMode, kind: Kind, progress: Int, actions: List<Action>): List<IslandAction> {
        val os3 = mode == FocusMode.OS3
        val paused = kind == Kind.PAUSED
        return actions.map { item ->
            when (item.type) {
                TYPE_PROGRESS if os3 -> IslandAction(
                    type = TYPE_PROGRESS,
                    clickWithCollapse = false,
                    progressInfo = ActionProgressInfo(progress, actionBgColor = if (paused) "#D9D9D9" else "#0000FF"),
                    actionIcon = actionIconKey(kind),
                    actionIconDark = actionIconDarkKey(kind),
                    actionTitle = item.title,
                    actionTitleColor = "#006EFF",
                    actionTitleColorDark = "#006EFF",
                    actionBgColor = "#0000FF",
                    actionBgColorDark = "#0000FF",
                    actionIntentType = 2,
                    actionIntent = item.intentUri,
                )
                TYPE_TEXT -> IslandAction(
                    type = TYPE_TEXT,
                    clickWithCollapse = true,
                    actionTitle = item.title,
                    actionTitleColor = "#FFFFFF",
                    actionTitleColorDark = "#FFFFFF",
                    actionBgColor = "#3482FF",
                    actionBgColorDark = "#3482FF",
                    actionIntentType = item.intentType,
                    actionIntent = item.intentUri,
                )
                else -> IslandAction(
                    type = TYPE_NORMAL,
                    clickWithCollapse = item.type != TYPE_PROGRESS,
                    actionIcon = if (item.type == TYPE_PROGRESS) actionIconKey(kind) else null,
                    actionIconDark = if (item.type == TYPE_PROGRESS) actionIconDarkKey(kind) else null,
                    actionTitle = item.title,
                    actionTitleColor = "#FFFFFF",
                    actionTitleColorDark = "#FFFFFF",
                    actionBgColor = "#4788FF",
                    actionBgColorDark = "#4788FF",
                    actionIntentType = item.intentType,
                    actionIntent = item.intentUri,
                )
            }
        }
    }

    private fun actionIconKey(kind: Kind): String =
        if (kind == Kind.PAUSED) "miui.focus.pic_action_paused" else "miui.focus.pic_action_downloading"

    private fun actionIconDarkKey(kind: Kind): String =
        if (kind == Kind.PAUSED) "miui.focus.pic_action_paused_dark" else "miui.focus.pic_action_downloading_dark"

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

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).roundToInt()

    const val TYPE_NORMAL = 0
    const val TYPE_PROGRESS = 1
    const val TYPE_TEXT = 2

    private const val PIC_BIG = "miui.focus.pic_app_icon_big_island"
    private const val PIC_SMALL = "miui.focus.pic_app_icon_small_island"
    private const val PIC_SUCCESS = "miui.focus.pic_install_success"
    private const val PIC_SUCCESS_SMALL = "miui.focus.pic_install_success_small_icon"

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
    val reopen: String? = null,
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
    @SerialName("actionIconDark") val actionIconDark: String? = null,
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
