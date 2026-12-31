package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AdContributor
import com.example.model.PatreonContributor
import com.example.model.formatCompactCount
import com.example.model.formatCompactUsdFromCents
import com.example.model.formatExactCount
import com.example.model.initialsForName
import com.example.ui.theme.NothingRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatreonContributorsSection(
  isM3: Boolean,
  isBackendConfigured: Boolean,
  isLoading: Boolean,
  patreonConfigured: Boolean,
  contributors: List<PatreonContributor>,
  onContributorClick: (PatreonContributor) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().testTag("patreon_contributors_section"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = if (isM3) "Top Patreon contributors" else "TOP PATREON CONTRIBUTORS",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Top 10",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    when {
      isLoading && contributors.isEmpty() -> {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = NothingRed,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Loading Patreon supporters…",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      !isBackendConfigured || !patreonConfigured || contributors.isEmpty() -> {
        Text(
          text =
            when {
              !isBackendConfigured -> "Top supporters will appear once the contributor server is connected."
              !patreonConfigured -> "Patreon supporter sync is not enabled on the server yet."
              else -> "No public Patreon contributors yet. Be the first!"
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 4.dp),
        )
      }

      else -> {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          contributors.take(10).forEach { supporter ->
            val hasMoney = supporter.lifetimeCents > 0L
            val badgeText =
              if (hasMoney) formatCompactUsdFromCents(supporter.lifetimeCents)
              else "#${supporter.rank}"
            ContributorAvatarChip(
              isM3 = isM3,
              displayName = supporter.displayName,
              imageUrl = supporter.imageUrl,
              badgeIcon = if (hasMoney) Icons.Outlined.AttachMoney else null,
              badgeText = badgeText,
              clickable = !supporter.redirectUrl.isNullOrBlank(),
              accentColor = NothingRed,
              testTag = "patreon_contributor_${supporter.rank}",
              onClick = { onContributorClick(supporter) },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdContributorsSection(
  isM3: Boolean,
  isBackendConfigured: Boolean,
  isLoading: Boolean,
  isLoadingMore: Boolean,
  contributors: List<AdContributor>,
  hasMore: Boolean,
  errorMessage: String?,
  onLoadMore: () -> Unit,
  onContributorClick: (AdContributor) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().testTag("ad_contributors_section"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = if (isM3) "Top ad contributors" else "TOP AD CONTRIBUTORS",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (contributors.isNotEmpty()) {
        Text(
          text = "Showing ${contributors.size}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    when {
      isLoading && contributors.isEmpty() -> {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = NothingRed,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Loading top contributors…",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      !isBackendConfigured -> {
        Text(
          text = "Connect your Cloudflare contributor server to display the top 100 ad contributors.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 4.dp),
        )
      }

      contributors.isEmpty() -> {
        Text(
          text =
            errorMessage?.let { "Could not load leaderboard: $it" }
              ?: "No public ad contributors yet. Opt in via settings and watch an ad to appear here.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 4.dp),
        )
      }

      else -> {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          contributors.forEach { contributor ->
            ContributorAvatarChip(
              isM3 = isM3,
              displayName = contributor.displayName,
              imageUrl = contributor.imageUrl,
              badgeIcon = Icons.Outlined.PlayCircle,
              badgeText = formatCompactCount(contributor.adCount.toLong()),
              clickable = contributor.redirectUrl.isNotBlank(),
              accentColor =
                if (isM3) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
              testTag = "ad_contributor_${contributor.rank}",
              onClick = { onContributorClick(contributor) },
            )
          }
        }

        if (hasMore && contributors.size < 100) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            contentAlignment = Alignment.Center,
          ) {
            OutlinedButton(
              onClick = onLoadMore,
              enabled = !isLoadingMore,
              shape = CircleShape,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              contentPadding = PaddingValues(horizontal = 18.dp),
              modifier = Modifier.height(48.dp).testTag("contributors_show_more_button"),
            ) {
              if (isLoadingMore) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = NothingRed,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isM3) "Loading…" else "LOADING…",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              } else {
                Text(
                  text =
                    stringResource(
                      if (isM3) R.string.contributors_show_more_m3
                      else R.string.contributors_show_more_nothing
                    ),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Outlined.ExpandMore,
                  contentDescription = null,
                  tint = NothingRed,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun MyAdCountRow(
  isM3: Boolean,
  profile: AdContributor,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  Surface(
    shape = RoundedCornerShape(if (isM3) 18.dp else 14.dp),
    color =
      if (isM3) MaterialTheme.colorScheme.surfaceContainerHigh
      else MaterialTheme.colorScheme.surfaceVariant,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(enabled = profile.redirectUrl.isNotBlank(), onClick = onClick)
        .testTag("my_ad_count_row"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, NothingRed.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        ContributorCircleImage(
          context = context,
          imageUrl = profile.imageUrl,
          displayName = profile.displayName,
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.your_ad_count_label),
          style = MaterialTheme.typography.labelSmall,
          color = NothingRed,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = profile.displayName,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.PlayCircle,
          contentDescription = null,
          tint = NothingRed,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = formatExactCount(profile.adCount),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("my_ad_count_exact_value"),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContributorAvatarChip(
  isM3: Boolean,
  displayName: String,
  imageUrl: String?,
  badgeIcon: ImageVector?,
  badgeText: String,
  clickable: Boolean,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  val tooltipState = rememberTooltipState()

  TooltipBox(
    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
    tooltip = {
      PlainTooltip(
        containerColor =
          if (isM3) MaterialTheme.colorScheme.inverseSurface
          else MaterialTheme.colorScheme.onBackground,
        contentColor =
          if (isM3) MaterialTheme.colorScheme.inverseOnSurface
          else MaterialTheme.colorScheme.background,
      ) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    state = tooltipState,
  ) {
    Box(
      modifier =
        Modifier
          .size(56.dp)
          .clip(CircleShape)
          .clickable(enabled = clickable, onClick = onClick)
          .testTag(testTag),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
              if (isM3) MaterialTheme.colorScheme.surfaceContainerHighest
              else MaterialTheme.colorScheme.surfaceVariant,
            )
            .border(1.5.dp, accentColor.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        ContributorCircleImage(
          context = context,
          imageUrl = imageUrl,
          displayName = displayName,
        )
      }

      // Top-right badge pill
      Surface(
        shape = CircleShape,
        color = NothingRed,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface),
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .offset(x = 2.dp, y = (-2).dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
          if (badgeIcon != null) {
            Icon(
              imageVector = badgeIcon,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(9.dp),
            )
          }
          Text(
            text = badgeText,
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
              ),
            color = Color.White,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun ContributorCircleImage(
  context: android.content.Context,
  imageUrl: String?,
  displayName: String,
) {
  if (!imageUrl.isNullOrBlank()) {
    SubcomposeAsyncImage(
      model =
        ImageRequest.Builder(context)
          .data(imageUrl)
          .crossfade(true)
          .build(),
      contentDescription = displayName,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize().clip(CircleShape),
      loading = {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = initialsForName(displayName),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      error = {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = initialsForName(displayName),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      },
    )
  } else {
    Text(
      text = initialsForName(displayName),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
