package com.example.model

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

data class ContributorProfileSettings(
  val isAnonymous: Boolean = true,
  val hasOpenedAdSettings: Boolean = false,
  val displayName: String = "",
  val redirectUrl: String = "",
  val imageUrl: String = "",
)

data class AdContributor(
  val rank: Int,
  val redirectUrl: String,
  val displayName: String,
  val imageUrl: String? = null,
  val platform: String? = null,
  val adCount: Int = 0,
  val updatedAt: Long = 0L,
)

data class PatreonContributor(
  val id: String,
  val rank: Int,
  val displayName: String,
  val imageUrl: String? = null,
  val redirectUrl: String? = null,
  val lifetimeCents: Long = 0L,
)

data class AvatarLookupResult(
  val imageUrl: String?,
  val platform: String?,
  val source: String,
  val message: String? = null,
)

data class ContributorsPageResult(
  val contributors: List<AdContributor>,
  val total: Int,
  val hasMore: Boolean,
  val myProfile: AdContributor?,
)

data class PatreonResult(
  val configured: Boolean,
  val contributors: List<PatreonContributor>,
  val updatedAt: Long,
)

data class ContributorsUiState(
  val isBackendConfigured: Boolean = false,
  val isLoadingPatreon: Boolean = false,
  val patreonConfigured: Boolean = false,
  val patreonContributors: List<PatreonContributor> = emptyList(),
  val isLoadingAdContributors: Boolean = false,
  val isLoadingMore: Boolean = false,
  val adContributors: List<AdContributor> = emptyList(),
  val hasMoreAdContributors: Boolean = false,
  val myAdProfile: AdContributor? = null,
  val errorMessage: String? = null,
)

fun formatCompactCount(value: Long): String {
  val safe = value.coerceAtLeast(0L)
  return when {
    safe >= 1_000_000_000L -> formatScaled(safe / 1_000_000_000.0, "b")
    safe >= 1_000_000L -> formatScaled(safe / 1_000_000.0, "m")
    safe >= 1_000L -> formatScaled(safe / 1_000.0, "k")
    else -> safe.toString()
  }
}

fun formatCompactUsdFromCents(cents: Long): String {
  val dollars = cents.coerceAtLeast(0L) / 100.0
  return when {
    dollars >= 1_000_000_000.0 -> formatScaled(dollars / 1_000_000_000.0, "b")
    dollars >= 1_000_000.0 -> formatScaled(dollars / 1_000_000.0, "m")
    dollars >= 1_000.0 -> formatScaled(dollars / 1_000.0, "k")
    dollars == dollars.toLong().toDouble() -> dollars.toLong().toString()
    dollars < 10.0 -> String.format(Locale.US, "%.2f", dollars).trimEnd('0').trimEnd('.')
    else -> String.format(Locale.US, "%.0f", dollars)
  }
}

private fun formatScaled(number: Double, suffix: String): String {
  val rounded = if (number >= 100.0) number.toLong().toString() else {
    val oneDec = String.format(Locale.US, "%.1f", number)
    if (oneDec.endsWith(".0")) oneDec.dropLast(2) else oneDec
  }
  return "$rounded$suffix"
}

fun formatExactCount(value: Int): String {
  return NumberFormat.getIntegerInstance(Locale.US).format(value.coerceAtLeast(0))
}

fun initialsForName(name: String): String {
  val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
  return when {
    words.isEmpty() -> "?"
    words.size == 1 -> words[0].take(2).uppercase(Locale.US)
    else -> "${words[0].first()}${words[1].first()}".uppercase(Locale.US)
  }
}

val CONTRIBUTION_THANK_YOU_MESSAGES: List<String> = listOf(
  "Freshly brewed gratitude! Thanks for keeping Caffeine awake.",
  "You just topped up our coffee pot. Huge thanks for contributing!",
  "Another ad watched, another bug squashed. We appreciate you!",
  "Zero pressure, 100% awesome. Thank you for lending a hand!",
  "Screen awake, heart full—thank you for supporting open-source work.",
  "That quick watch really helps keep Caffeine free for everyone!",
  "Espresso shot received! Thanks for backing indie development.",
  "You're the reason Caffeine stays clean, fast, and community-driven.",
  "Big cheers from the developer! Every single watch makes a difference.",
  "Small pause for you, massive boost for Caffeine. Thank you!",
  "Keeping displays awake and development energized—you rock!",
  "Kindness brewed to perfection. Thanks for spending a moment with us!",
  "Thanks for being part of the Caffeine crew. You truly help keep it going!",
  "One more step toward our next update—thank you so much!",
  "No subscriptions, just good vibes. We really appreciate your support!",
  "Caffeine runs on focus and folks like you. Thank you!",
  "That was genuinely kind of you. Enjoy your wide-awake screen!",
  "Roasted with care, powered by your support. Thanks a million!",
)

fun pickRandomThankYouMessage(previousIndex: Int? = null): Pair<Int, String> {
  val total = CONTRIBUTION_THANK_YOU_MESSAGES.size
  var nextIndex = (System.nanoTime().let { abs(it) } % total).toInt()
  if (previousIndex != null && total > 1 && nextIndex == previousIndex) {
    nextIndex = (nextIndex + 1) % total
  }
  return nextIndex to CONTRIBUTION_THANK_YOU_MESSAGES[nextIndex]
}
