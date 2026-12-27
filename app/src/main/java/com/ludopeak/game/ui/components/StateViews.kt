package com.ludopeak.game.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ludopeak.game.ui.theme.LudoBlue
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.LudoRed
import com.ludopeak.game.ui.theme.LudoYellow

/**
 * Reusable sealed UI load state used across local storage initialization
 * and future Stage 2 network requests.
 */
sealed interface UiLoadState {
    data object Loading : UiLoadState
    data object Ready : UiLoadState
    data class Error(val message: String) : UiLoadState
}

@Composable
fun RoyalLoadingView(
    message: String = "Preparing the Royal Board...",
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "royal_loader")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "dot_phase",
    )
    val dotColors = listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue)

    RoyalBackdrop(useVelvetImage = true) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier.fillMaxSize().padding(24.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                dotColors.forEachIndexed { idx, color ->
                    val dist = kotlin.math.abs(phase - idx)
                    val active = (1f - dist.coerceAtMost(1f))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .scale(0.82f + active * 0.42f)
                            .alpha(0.45f + active * 0.55f)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun RoyalErrorView(
    title: String = "Something Went Wrong",
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoyalBackdrop(useVelvetImage = true) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize().padding(24.dp),
        ) {
            RoyalCard(
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    RoyalGlossButton(
                        text = "Try Again",
                        icon = Icons.Rounded.Refresh,
                        onClick = onRetry,
                        modifier = Modifier.width(180.dp),
                    )
                }
            }
        }
    }
}
