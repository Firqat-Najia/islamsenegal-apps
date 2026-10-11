package com.islamsenegal.ui.components.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.download
import com.islamsenegal.shared.download_error
import com.islamsenegal.shared.downloaded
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
                    imageVector = Icons.Default.Download,
                    contentDescription = stringResource(Res.string.download),
                    tint = extended.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        is DownloadState.Downloading -> {
            Box(modifier = modifier.size(40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { downloadState.progress },
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        is DownloadState.Completed -> {
            IconButton(onClick = onDeleteClick, modifier = modifier) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(Res.string.downloaded),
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
