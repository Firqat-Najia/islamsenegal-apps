package com.islamsenegal.ui.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.onboarding_get_started
import com.islamsenegal.shared.onboarding_subtitle
import com.islamsenegal.shared.onboarding_title
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.GreenDark
import com.islamsenegal.ui.app.GreenPrimary
import com.islamsenegal.ui.components.common.contentWidth
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun degreesToRadians(degrees: Double): Double = degrees * PI / 180.0

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .contentWidth()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))

        // Title
        Text(
            text = stringResource(Res.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            lineHeight = 36.sp,
        )

        Spacer(Modifier.height(12.dp))

        // Subtitle
        Text(
            text = stringResource(Res.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = AppTheme.extendedColors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(40.dp))

        // Green card with Islamic pattern
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(GreenPrimary),
            contentAlignment = Alignment.Center,
        ) {
            // Decorative Islamic geometric pattern
            Canvas(
                modifier = Modifier.fillMaxSize(),
            ) {
                val w = size.width
                val h = size.height

                // Background gradient overlay
                drawRect(
                    color = GreenDark.copy(alpha = 0.3f),
                    topLeft = Offset(0f, h * 0.6f),
                    size =
                        androidx.compose.ui.geometry
                            .Size(w, h * 0.4f),
                )

                // Decorative star pattern (simplified 8-pointed star)
                val centerX = w / 2
                val centerY = h / 2 - 20f
                val radius = w * 0.22f

                // Draw an 8-pointed star
                val starPath =
                    Path().apply {
                        for (i in 0 until 8) {
                            val angle = degreesToRadians((i * 45.0) - 90.0)
                            val outerX = centerX + (radius * cos(angle)).toFloat()
                            val outerY = centerY + (radius * sin(angle)).toFloat()
                            val innerAngle = degreesToRadians((i * 45.0 + 22.5) - 90.0)
                            val innerRadius = radius * 0.55f
                            val innerX = centerX + (innerRadius * cos(innerAngle)).toFloat()
                            val innerY = centerY + (innerRadius * sin(innerAngle)).toFloat()
                            if (i == 0) {
                                moveTo(outerX, outerY)
                            } else {
                                lineTo(outerX, outerY)
                            }
                            lineTo(innerX, innerY)
                        }
                        close()
                    }
                drawPath(starPath, Color.White.copy(alpha = 0.12f), style = Fill)

                // Second smaller star
                val smallRadius = radius * 0.65f
                val smallStarPath =
                    Path().apply {
                        for (i in 0 until 8) {
                            val angle = degreesToRadians((i * 45.0 + 22.5) - 90.0)
                            val outerX = centerX + (smallRadius * cos(angle)).toFloat()
                            val outerY = centerY + (smallRadius * sin(angle)).toFloat()
                            val innerAngle = degreesToRadians((i * 45.0 + 45.0) - 90.0)
                            val innerRadius2 = smallRadius * 0.55f
                            val innerX = centerX + (innerRadius2 * cos(innerAngle)).toFloat()
                            val innerY = centerY + (innerRadius2 * sin(innerAngle)).toFloat()
                            if (i == 0) {
                                moveTo(outerX, outerY)
                            } else {
                                lineTo(outerX, outerY)
                            }
                            lineTo(innerX, innerY)
                        }
                        close()
                    }
                drawPath(smallStarPath, Color.White.copy(alpha = 0.1f), style = Fill)

                // Center circle
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = radius * 0.3f,
                    center = Offset(centerX, centerY),
                )

                // Decorative corner arcs
                val arcRadius = w * 0.15f
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = arcRadius,
                    center = Offset(0f, 0f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = arcRadius,
                    center = Offset(w, 0f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = arcRadius,
                    center = Offset(0f, h),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = arcRadius,
                    center = Offset(w, h),
                )
            }

            // Quran symbol / Bismillah text
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "\uFDFD", // Bismillah Unicode
                    fontSize = 48.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Islam S\u00e9n\u00e9gal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        // Get Started button
        Button(
            onClick = onGetStarted,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
            elevation =
                ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 8.dp,
                ),
        ) {
            Text(
                text = stringResource(Res.string.onboarding_get_started),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}
