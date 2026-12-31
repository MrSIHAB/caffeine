package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.NothingRed
import com.example.ui.util.NothingHaptics
import kotlinx.coroutines.delay

@Composable
fun PatreonRedirectDialog(
  isM3: Boolean,
  url: String,
  onDismiss: () -> Unit,
  onConfirmRedirect: () -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  var copied by remember { mutableStateOf(false) }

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
            painter = painterResource(id = R.drawable.ic_patreon),
            contentDescription = null,
            tint = NothingRed,
            modifier = Modifier.size(16.dp),
          )
        }
        Text(
          text =
            stringResource(
              if (isM3) R.string.patreon_dialog_title_m3
              else R.string.patreon_dialog_title_nothing
            ),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.patreon_dialog_description),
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
              modifier = Modifier.weight(1f).testTag("patreon_dialog_link_text"),
            )
            IconButton(
              onClick = {
                val clipboard =
                  context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Patreon link", url))
                NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                copied = true
              },
              modifier = Modifier.testTag("patreon_dialog_copy_button"),
            ) {
              Icon(
                imageVector =
                  if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.patreon_dialog_copy_cd),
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
        modifier = Modifier.height(48.dp).testTag("patreon_dialog_open_button"),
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
        modifier = Modifier.height(48.dp).testTag("patreon_dialog_close_button"),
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
