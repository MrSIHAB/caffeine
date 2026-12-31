package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AvatarLookupResult
import com.example.model.ContributorProfileSettings
import com.example.model.initialsForName
import com.example.ui.theme.NothingRed
import com.example.ui.util.NothingHaptics
import com.example.util.UrlSafety
import com.example.util.UrlValidationResult
import kotlinx.coroutines.delay

@Composable
fun ExternalLinkRedirectDialog(
  isM3: Boolean,
  heading: String,
  description: String,
  url: String,
  onDismiss: () -> Unit,
  onConfirmRedirect: () -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  var copied by remember(url) { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(2000L)
      copied = false
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor =
      if (isM3) MaterialTheme.colorScheme.surfaceContainerHigh
      else MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    shape = RoundedCornerShape(if (isM3) 28.dp else 24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(NothingRed.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            tint = NothingRed,
            modifier = Modifier.size(16.dp),
          )
        }
        Text(
          text = heading,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
          shape = RoundedCornerShape(if (isM3) 16.dp else 14.dp),
          color =
            if (isM3) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceVariant,
          border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (copied) stringResource(R.string.patreon_dialog_copied) else url,
              style = MaterialTheme.typography.labelSmall,
              color =
                if (copied) NothingRed
                else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).testTag("external_dialog_link_text"),
            )
            IconButton(
              onClick = {
                val clipboard =
                  context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Contributor link", url))
                NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                copied = true
              },
              modifier = Modifier.testTag("external_dialog_copy_button"),
            ) {
              Icon(
                imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.external_dialog_copy_cd),
                tint = if (copied) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          NothingHaptics.performHeatingToggle(view, turningOn = true)
          onConfirmRedirect()
        },
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NothingRed,
            contentColor = Color.White,
          ),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = Modifier.height(48.dp).testTag("external_dialog_open_button"),
      ) {
        Text(
          text =
            stringResource(
              if (isM3) R.string.patreon_dialog_continue_m3
              else R.string.patreon_dialog_continue_nothing
            ),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = Modifier.height(48.dp).testTag("external_dialog_close_button"),
      ) {
        Text(
          text =
            stringResource(
              if (isM3) R.string.patreon_dialog_close_m3
              else R.string.patreon_dialog_close_nothing
            ),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    },
  )
}

@Composable
fun ContributionThankYouDialog(
  isM3: Boolean,
  message: String,
  adsWatchedCount: Int,
  isAnonymous: Boolean,
  isBackendConfigured: Boolean,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor =
      if (isM3) MaterialTheme.colorScheme.surfaceContainerHigh
      else MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    shape = RoundedCornerShape(if (isM3) 28.dp else 24.dp),
    title = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(NothingRed.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.VolunteerActivism,
            contentDescription = stringResource(R.string.thank_you_dialog_icon_cd),
            tint = NothingRed,
            modifier = Modifier.size(26.dp),
          )
        }
        Text(
          text =
            stringResource(
              if (isM3) R.string.thank_you_dialog_title_m3
              else R.string.thank_you_dialog_title_nothing
            ),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = message,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("thank_you_dialog_message"),
        )
        Surface(
          shape = CircleShape,
          color =
            if (isM3) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceVariant,
          border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(
            text =
              if (isAnonymous || !isBackendConfigured) {
                "Local ads watched: $adsWatchedCount"
              } else {
                "Ads watched: $adsWatchedCount · Updating leaderboard"
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NothingRed,
            contentColor = Color.White,
          ),
        contentPadding = PaddingValues(horizontal = 24.dp),
        modifier = Modifier.height(48.dp).testTag("thank_you_dialog_close_button"),
      ) {
        Text(
          text =
            stringResource(
              if (isM3) R.string.patreon_dialog_close_m3
              else R.string.patreon_dialog_close_nothing
            ),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
  )
}

@Composable
fun ContributionSettingsDialog(
  isM3: Boolean,
  initialSettings: ContributorProfileSettings,
  isBackendConfigured: Boolean,
  proceedToAdOnSave: Boolean,
  onResolveAvatar: suspend (String) -> Result<AvatarLookupResult>,
  onDismiss: () -> Unit,
  onSave: (ContributorProfileSettings) -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val scrollState = rememberScrollState()

  var isAnonymous by remember(initialSettings) { mutableStateOf(initialSettings.isAnonymous) }
  var displayName by remember(initialSettings) { mutableStateOf(initialSettings.displayName) }
  var redirectUrl by remember(initialSettings) { mutableStateOf(initialSettings.redirectUrl) }
  var imageUrl by remember(initialSettings) { mutableStateOf(initialSettings.imageUrl) }

  var isFetchingAvatar by remember { mutableStateOf(false) }
  var avatarStatus by remember { mutableStateOf<String?>(null) }
  var lastAutoFetchedFor by remember { mutableStateOf("") }
  var userEditedImageManually by remember { mutableStateOf(initialSettings.imageUrl.isNotBlank()) }

  val redirectValidation =
    remember(redirectUrl) {
      if (redirectUrl.isBlank()) null else UrlSafety.validateAndNormalize(redirectUrl)
    }
  val imageValidation =
    remember(imageUrl) {
      if (imageUrl.isBlank()) null else UrlSafety.validateAndNormalize(imageUrl, allowEmpty = true)
    }

  val redirectError =
    if (!isAnonymous && redirectValidation is UrlValidationResult.Invalid) {
      redirectValidation.reason
    } else null

  val imageError =
    if (!isAnonymous && imageValidation is UrlValidationResult.Invalid) {
      imageValidation.reason
    } else null

  val sanitizedName = remember(displayName) { UrlSafety.sanitizeDisplayName(displayName) }

  // Debounced social avatar auto-fetch when user enters a supported social profile URL
  LaunchedEffect(isAnonymous, redirectUrl, isBackendConfigured) {
    if (isAnonymous || !isBackendConfigured) {
      isFetchingAvatar = false
      return@LaunchedEffect
    }
    val validNormalized =
      (UrlSafety.validateAndNormalize(redirectUrl) as? UrlValidationResult.Valid)?.normalizedUrl
        ?: return@LaunchedEffect

    if (!UrlSafety.isSupportedSocialUrl(validNormalized)) {
      return@LaunchedEffect
    }
    if (validNormalized == lastAutoFetchedFor) {
      return@LaunchedEffect
    }
    if (userEditedImageManually && imageUrl.isNotBlank()) {
      return@LaunchedEffect
    }

    delay(550L)
    isFetchingAvatar = true
    avatarStatus = "Looking up profile photo…"
    val result = onResolveAvatar(validNormalized)
    isFetchingAvatar = false
    lastAutoFetchedFor = validNormalized
    result.onSuccess { lookup ->
      val foundUrl = lookup.imageUrl
      if (!foundUrl.isNullOrBlank()) {
        imageUrl = foundUrl
        avatarStatus =
          if (lookup.platform != null) "Imported from ${lookup.platform.replaceFirstChar { it.uppercase() }}"
          else "Profile photo imported"
      } else {
        avatarStatus = lookup.message ?: "Could not auto-fetch photo. Paste an image URL manually."
      }
    }.onFailure {
      avatarStatus = "Auto-fetch unavailable right now. Paste an image URL manually."
    }
  }

  val canSave =
    if (isAnonymous) {
      true
    } else {
      sanitizedName.isNotBlank() &&
        redirectValidation is UrlValidationResult.Valid &&
        redirectValidation.normalizedUrl != null &&
        (imageUrl.isBlank() || imageValidation is UrlValidationResult.Valid)
    }

  val previewImageUrl =
    (imageValidation as? UrlValidationResult.Valid)?.normalizedUrl

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor =
      if (isM3) MaterialTheme.colorScheme.surfaceContainerHigh
      else MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    shape = RoundedCornerShape(if (isM3) 28.dp else 24.dp),
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text =
            stringResource(
              if (isM3) R.string.contrib_settings_title_m3
              else R.string.contrib_settings_title_nothing
            ),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            if (proceedToAdOnSave) {
              "Review your preferences before watching an ad"
            } else {
              "Control how your ad contributions appear"
            },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Anonymous Toggle Card
        Surface(
          shape = RoundedCornerShape(if (isM3) 18.dp else 16.dp),
          color =
            if (isM3) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceVariant,
          border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Shield,
                  contentDescription = null,
                  tint = if (isAnonymous) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.contrib_settings_anonymous_label),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text =
                  if (isAnonymous) {
                    "No profile is saved and no contributor API calls are made. You'll still see a thank-you popup."
                  } else {
                    "Your name, link, and photo will appear on the public top contributors leaderboard after verified ad watches."
                  },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = isAnonymous,
              onCheckedChange = {
                NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                isAnonymous = it
              },
              modifier = Modifier.testTag("contrib_settings_anonymous_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = NothingRed,
                ),
            )
          }
        }

        if (!isAnonymous) {
          OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it.take(40) },
            label = { Text(stringResource(R.string.contrib_settings_name_label)) },
            placeholder = { Text("e.g. Alex Chen") },
            singleLine = true,
            supportingText = {
              Text("${sanitizedName.length}/40 · Shown as tooltip on your profile")
            },
            keyboardOptions =
              KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("contrib_settings_name_input"),
          )

          OutlinedTextField(
            value = redirectUrl,
            onValueChange = {
              redirectUrl = it.take(512)
              if (it.isBlank()) {
                avatarStatus = null
              }
            },
            label = { Text(stringResource(R.string.contrib_settings_redirect_label)) },
            placeholder = { Text("https://github.com/username") },
            singleLine = true,
            isError = redirectError != null,
            supportingText = {
              Text(
                text =
                  redirectError
                    ?: "Unique ID on the server. Changing it creates a new entry; editing name or photo updates it on your next ad watch.",
                color =
                  if (redirectError != null) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("contrib_settings_redirect_input"),
          )

          // Image Link + small circular preview next to it
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = imageUrl,
              onValueChange = {
                imageUrl = it.take(512)
                userEditedImageManually = true
                avatarStatus = null
              },
              label = { Text(stringResource(R.string.contrib_settings_image_label)) },
              placeholder = { Text("Auto-filled or paste HTTPS URL") },
              singleLine = true,
              isError = imageError != null,
              supportingText = {
                val helper =
                  imageError
                    ?: avatarStatus
                    ?: "Supports 16 social platforms or any safe HTTPS image."
                Text(
                  text = helper,
                  color =
                    if (imageError != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f).testTag("contrib_settings_image_input"),
            )

            Box(
              modifier =
                Modifier
                  .padding(top = 8.dp)
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                  .testTag("contrib_settings_avatar_preview"),
              contentAlignment = Alignment.Center,
            ) {
              when {
                isFetchingAvatar -> {
                  CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = NothingRed,
                  )
                }

                previewImageUrl != null -> {
                  SubcomposeAsyncImage(
                    model =
                      ImageRequest.Builder(context)
                        .data(previewImageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.contrib_settings_preview_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    loading = {
                      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                          modifier = Modifier.size(16.dp),
                          strokeWidth = 2.dp,
                          color = NothingRed,
                        )
                      }
                    },
                    error = {
                      AvatarInitialsFallback(name = sanitizedName)
                    },
                  )
                }

                else -> {
                  AvatarInitialsFallback(name = sanitizedName)
                }
              }
            }
          }

          if (isBackendConfigured && UrlSafety.isSupportedSocialUrl(redirectUrl) && userEditedImageManually) {
            OutlinedButton(
              onClick = {
                userEditedImageManually = false
                lastAutoFetchedFor = ""
              },
              shape = CircleShape,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              contentPadding = PaddingValues(horizontal = 14.dp),
              modifier = Modifier.height(48.dp).testTag("contrib_settings_refetch_avatar_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = NothingRed,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Re-fetch social photo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          if (!isBackendConfigured) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = NothingRed.copy(alpha = 0.1f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Contributor server URL is not configured in this build yet. Your settings are saved locally and ready once connected.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }

        // Clear Privacy & Instructions Card
        Surface(
          shape = RoundedCornerShape(if (isM3) 16.dp else 14.dp),
          color =
            if (isM3) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = NothingRed,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "How privacy & verification work",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text =
                "• Anonymous mode stays 100% private: zero profile uploads or API calls.\n" +
                  "• Rewarded ads are provided by Google AdMob. Only when you opt out of anonymous mode, a temporary verification ID is attached to confirm ad completion on the server.\n" +
                  "• Sensitive domains and non-HTTPS links are blocked automatically.\n" +
                  "• Changing your redirect link starts a new leaderboard entry.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          NothingHaptics.performHeatingToggle(view, turningOn = true)
          val normalizedRedirect =
            if (isAnonymous) {
              redirectUrl.trim()
            } else {
              (redirectValidation as? UrlValidationResult.Valid)?.normalizedUrl.orEmpty()
            }
          val normalizedImage =
            if (isAnonymous) {
              imageUrl.trim()
            } else {
              (imageValidation as? UrlValidationResult.Valid)?.normalizedUrl.orEmpty()
            }
          onSave(
            ContributorProfileSettings(
              isAnonymous = isAnonymous,
              hasOpenedAdSettings = true,
              displayName = if (isAnonymous) displayName.trim().take(40) else sanitizedName,
              redirectUrl = normalizedRedirect,
              imageUrl = normalizedImage,
            ),
          )
        },
        enabled = canSave,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NothingRed,
            contentColor = Color.White,
          ),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = Modifier.height(48.dp).testTag("contrib_settings_save_button"),
      ) {
        Text(
          text =
            when {
              proceedToAdOnSave && isM3 -> "Save & watch ad"
              proceedToAdOnSave -> "SAVE & WATCH"
              isM3 -> "Save"
              else -> "SAVE"
            },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = Modifier.height(48.dp).testTag("contrib_settings_cancel_button"),
      ) {
        Text(
          text = if (isM3) "Cancel" else "CANCEL",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    },
  )
}

@Composable
private fun AvatarInitialsFallback(name: String) {
  if (name.isBlank()) {
    Icon(
      imageVector = Icons.Outlined.Person,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(20.dp),
    )
  } else {
    Text(
      text = initialsForName(name),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
