package com.ludopeak.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.ludopeak.game.cloud.onGoogleSignInClicked
import com.ludopeak.game.cloud.signOutFromGoogle
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.SuccessEmerald

/**
 * Optional Firebase Cloud Backup & Google Sign-In card powered by Jetpack Credential Manager.
 * Keeps offline guest play effortless while giving players one-tap cloud sync across devices.
 */
@Composable
fun CloudSyncCard(
    signedInEmail: String?,
    isOnline: Boolean,
    isSyncing: Boolean,
    syncStatusMessage: String?,
    onAuthChanged: () -> Unit,
    onSyncNow: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (_: Throwable) {
            null
        }
    }
    var isSigningIn by remember { mutableStateOf(false) }
    val isSignedIn = !signedInEmail.isNullOrBlank()

    RoyalCard(
        borderColor = if (isSignedIn) SuccessEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSignedIn) SuccessEmerald.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (isSignedIn) SuccessEmerald.copy(alpha = 0.65f) else RoyalGoldBright.copy(alpha = 0.5f),
                            shape = CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = when {
                            !isOnline -> Icons.Rounded.WifiOff
                            isSignedIn -> Icons.Rounded.CloudDone
                            else -> Icons.Rounded.CloudUpload
                        },
                        contentDescription = if (isSignedIn) "Cloud Sync Active" else "Cloud Backup",
                        tint = when {
                            !isOnline -> MaterialTheme.colorScheme.onSurfaceVariant
                            isSignedIn -> SuccessEmerald
                            else -> RoyalGoldBright
                        },
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSignedIn) "Cloud Sync Connected" else "Optional Cloud Backup",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = when {
                            isSignedIn -> signedInEmail
                            !isOnline -> "Playing offline • Connect to sign in and back up progress"
                            else -> "Sign in with Google to save coins, stats & match history"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!syncStatusMessage.isNullOrBlank()) {
                Text(
                    text = syncStatusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (syncStatusMessage.contains("failed", ignoreCase = true) ||
                        syncStatusMessage.contains("error", ignoreCase = true)
                    ) {
                        MaterialTheme.colorScheme.error
                    } else {
                        SuccessEmerald
                    },
                )
            }

            if (!isSignedIn) {
                RoyalGlossButton(
                    text = if (isSigningIn) "Signing in..." else "Sign in with Google",
                    icon = Icons.Rounded.AccountCircle,
                    enabled = isOnline && !isSigningIn && credentialManager != null,
                    onClick = {
                        val cm = credentialManager ?: return@RoyalGlossButton
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = cm,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningIn = false
                                onAuthChanged()
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                onAuthError(msg)
                            },
                            onAuthCancelled = {
                                isSigningIn = false
                            },
                        )
                    },
                    height = 48.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "google_sign_in_button",
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RoyalGlossButton(
                        text = if (isSyncing) "Syncing..." else "Sync Now",
                        icon = Icons.Rounded.CloudSync,
                        enabled = isOnline && !isSyncing,
                        onClick = onSyncNow,
                        height = 48.dp,
                        modifier = Modifier.weight(1.2f),
                        testTag = "cloud_sync_now_button",
                    )
                    OutlinedButton(
                        onClick = {
                            val cm = credentialManager ?: return@OutlinedButton
                            signOutFromGoogle(
                                credentialManager = cm,
                                scope = scope,
                                onSignOutComplete = onAuthChanged,
                            )
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("google_sign_out_button"),
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = "Sign Out",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
