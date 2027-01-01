package com.islamsenegal.ui.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.touchlab.kermit.Logger
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.downloads
import com.islamsenegal.shared.retry_text
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.util.errorMessageRes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ErrorView(
    error: Throwable? = null,
    message: StringResource = errorMessageRes(error),
    onRetry: (() -> Unit)? = null,
    icon: ImageVector = Icons.Outlined.WifiOff,
    hint: String? = null,
    modifier: Modifier = Modifier,
    onDownloadsClick: (() -> Unit)? = null,
) {
    val extended = AppTheme.extendedColors
    LaunchedEffect(error) {
        error?.let { Logger.e(it) { "Unable to load screen content" } }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = extended.iconMuted.copy(alpha = 0.6f),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = extended.textSecondary,
        )
        if (hint != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = extended.textSecondary,
            )
        }
        if (onRetry != null) {
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(24.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
            ) {
                Text(
                    text = stringResource(Res.string.retry_text),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        if (onDownloadsClick != null) {
            TextButton(onClick = onDownloadsClick) {
                Text(stringResource(Res.string.downloads))
            }
        }
    }
}
