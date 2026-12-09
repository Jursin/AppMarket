package top.app.market.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import top.app.market.R
import top.app.market.domain.model.market.AppSource

@Composable
fun appSourceLabel(source: AppSource): String = when (source) {
    AppSource.XIAOMI -> stringResource(R.string.source_xiaomi)
    AppSource.VIVO -> stringResource(R.string.source_vivo)
    AppSource.WANDOUJIA -> stringResource(R.string.source_wandoujia)
    AppSource.OPPO -> stringResource(R.string.source_oppo)
    AppSource.SAMSUNG -> stringResource(R.string.source_samsung)
    AppSource.HONOR -> stringResource(R.string.source_honor)
    AppSource.HUAWEI -> stringResource(R.string.source_huawei)
    AppSource.TAPTAP -> stringResource(R.string.source_taptap)
    AppSource.BOX7723 -> stringResource(R.string.source_box7723)
    AppSource.FDROID -> stringResource(R.string.source_fdroid)
    AppSource.GOOGLE_PLAY -> stringResource(R.string.source_google_play)
    AppSource.TENCENT -> stringResource(R.string.source_tencent)
    AppSource.COOLAPK -> stringResource(R.string.source_coolapk)
}
