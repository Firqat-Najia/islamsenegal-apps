package com.islamsenegal.ui.components.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.rate_later
import com.islamsenegal.shared.rate_submit
import com.islamsenegal.shared.rate_subtitle
import com.islamsenegal.shared.rate_title
import com.islamsenegal.shared.rating_stars
import com.islamsenegal.ui.app.GoldAccent
import com.islamsenegal.ui.util.localizedNumber
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

class RatingController(
    private val appPreferences: AppPreferences,
) {
    private val _showRatingDialog = mutableStateOf(false)
    val showRatingDialog: State<Boolean> = _showRatingDialog

    private val hasRated: Boolean
        get() = appPreferences.getBoolean(PrefsKeys.HAS_RATED, false)

    fun onFavoriteAdded() {
        if (hasRated) return
        val count = appPreferences.getInt(PrefsKeys.FAVORITE_COUNT, 0) + 1
        appPreferences.putInt(PrefsKeys.FAVORITE_COUNT, count)
        if (count >= 3) {
            _showRatingDialog.value = true
        }
    }

    fun onRatingSubmitted(rating: Int) {
        appPreferences.putBoolean(PrefsKeys.HAS_RATED, true)
        _showRatingDialog.value = false
    }

    fun onRatingDismissed() {
        _showRatingDialog.value = false
    }
}

val LocalRatingController =
    staticCompositionLocalOf<RatingController> {
        error("No RatingController provided")
    }

@Composable
fun RatingDialog(
    onSubmit: (rating: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedRating by remember { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(Res.string.rate_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = stringResource(Res.string.rate_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(24.dp))

                // Star rating row
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    for (i in 1..5) {
                        Icon(
                            imageVector = if (i <= selectedRating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = pluralStringResource(Res.plurals.rating_stars, i, localizedNumber(i)),
                            modifier =
                                Modifier
                                    .size(44.dp)
                                    .clickable { selectedRating = i }
                                    .padding(4.dp),
                            tint = if (i <= selectedRating) GoldAccent else MaterialTheme.colorScheme.outline,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Submit button
                Button(
                    onClick = { onSubmit(selectedRating) },
                    enabled = selectedRating > 0,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                ) {
                    Text(
                        text = stringResource(Res.string.rate_submit),
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Later button
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(Res.string.rate_later),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
