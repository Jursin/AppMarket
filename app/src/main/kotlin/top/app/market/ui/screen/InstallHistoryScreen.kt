package top.app.market.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.domain.model.update.UpdateHistoryEntry
import top.app.market.viewmodel.InstallHistoryViewModel

@Composable
fun InstallHistoryScreen(
    viewModel: InstallHistoryViewModel,
    onOpenDetail: (UpdateHistoryEntry) -> Unit,
    onBack: () -> Unit,
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    // 同一应用只保留最新一条记录（列表本身按时间倒序）
    val latestEntries = remember(entries) { entries.distinctBy { it.packageName } }
    HistoryRecordScreen(
        entries = latestEntries,
        title = stringResource(R.string.install_history),
        emptyText = stringResource(R.string.no_install_history),
        clearLabel = stringResource(R.string.install_history_clear),
        clearConfirmText = stringResource(R.string.install_history_clear_confirm),
        showPreviousVersion = false,
        onOpenDetail = onOpenDetail,
        onClear = viewModel::clear,
        onBack = onBack,
    )
}
