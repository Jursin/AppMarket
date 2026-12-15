package top.app.market.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.domain.model.update.UpdateHistoryEntry
import top.app.market.viewmodel.UpdateHistoryViewModel

@Composable
fun UpdateHistoryScreen(
    viewModel: UpdateHistoryViewModel,
    onOpenDetail: (UpdateHistoryEntry) -> Unit,
    onBack: () -> Unit,
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    HistoryRecordScreen(
        entries = entries,
        title = stringResource(R.string.update_history),
        emptyText = stringResource(R.string.no_update_history),
        clearLabel = stringResource(R.string.update_history_clear),
        clearConfirmText = stringResource(R.string.update_history_clear_confirm),
        onOpenDetail = onOpenDetail,
        onClear = viewModel::clear,
        onBack = onBack,
    )
}
