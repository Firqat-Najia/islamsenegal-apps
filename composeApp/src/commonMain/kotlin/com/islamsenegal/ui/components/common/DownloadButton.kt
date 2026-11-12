package com.islamsenegal.ui.components.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.available_offline
import com.islamsenegal.shared.download
import com.islamsenegal.shared.download_error
import com.islamsenegal.shared.remove_download
import com.islamsenegal.ui.app.AppTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun DownloadButton(
    downloadState: DownloadState,
    onDownloadClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = AppTheme.extendedColors

    when (downloadState) {
        is DownloadState.Idle -> {
            IconButton(onClick = onDownloadClick, modifier = modifier) {
                Icon(
                    imageVector = Icons.Outlined.DownloadForOffline,
                    contentDescription = stringResource(Res.string.download),
                    tint = extended.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        is DownloadState.Downloading -> {
            Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { downloadState.progress },
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        is DownloadState.Completed -> {
            val removeDownload = stringResource(Res.string.remove_download)
            IconButton(
                onClick = onDeleteClick,
                modifier = modifier.semantics { onClick(label = removeDownload, action = null) },
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = stringResource(Res.string.available_offline),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        is DownloadState.Failed -> {
            IconButton(onClick = onDownloadClick, modifier = modifier) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = stringResource(Res.string.download_error),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
