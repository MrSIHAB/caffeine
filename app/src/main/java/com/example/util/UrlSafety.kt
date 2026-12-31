package com.example.util

import java.net.URI
import java.util.Locale

sealed class UrlValidationResult {
  data class Valid(val normalizedUrl: String?) : UrlValidationResult()
  data class Invalid(val reason: String) : UrlValidationResult()
}

object UrlSafety {
  private val BLOCKED_DOMAINS =
    setOf(
      "pornhub.com",
      "xvideos.com",
      "xnxx.com",
      "xhamster.com",
      "redtube.com",
      "youporn.com",
      "onlyfans.com",
      "chaturbate.com",
      "stripchat.com",
      "bongacams.com",
      "cam4.com",
      "livejasmin.com",
      "fansly.com",
      "rule34.xxx",
      "nhentai.net",
      "hanime.tv",
      "hentaihaven.xxx",
      "spankbang.com",
      "eporner.com",
      "brazzers.com",
      "bet365.com",
      "stake.com",
      "1xbet.com",
      "draftkings.com",
      "fanduel.com",
      "pokerstars.com",
      "roobet.com",
      "bovada.lv",
      "liveleak.com",
      "bestgore.com",
      "theync.com",
      "4chan.org",
      "8kun.top",
      "grabify.link",
      "iplogger.org",
      "bit.do",
      "blasze.tk",
      "shorturl.at",
    )

  private val TRACKING_PARAMS =
    setOf(
      "fbclid",
      "gclid",
      "dclid",
      "msclkid",
      "igshid",
      "igsh",
      "si",
      "ref",
      "ref_src",
      "ref_url",
      "feature",
      "source",
      "s",
      "t",
    )

  private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
  private val PRIVATE_HOST_REGEX =
    Regex(
      "^(localhost|127\\..*|10\\..*|192\\.168\\..*|169\\.254\\..*|172\\.(1[6-9]|2\\d|3[0-1])\\..*|0\\.0\\.0\\.0|\\[::1]|\\[fc.*]|\\[fd.*]|\\[fe80:.*])$",
      RegexOption.IGNORE_CASE,
    )

  private val SUPPORTED_SOCIAL_HOSTS =
    setOf(
      "facebook.com",
      "fb.com",
      "twitter.com",
      "x.com",
      "instagram.com",
      "github.com",
      "threads.net",
      "threads.com",
      "linkedin.com",
      "fiverr.com",
      "upwork.com",
      "freelancer.com",
      "gitlab.com",
      "youtube.com",
      "reddit.com",
      "tiktok.com",
      "wechat.com",
      "weixin.qq.com",
      "pinterest.com",
      "discord.com",
      "discord.gg",
    )

  fun validateAndNormalize(raw: String, allowEmpty: Boolean = false): UrlValidationResult {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
      return if (allowEmpty) UrlValidationResult.Valid(null)
      else UrlValidationResult.Invalid("Redirect link is required.")
    }
    if (trimmed.length > 512) {
      return UrlValidationResult.Invalid("Link is too long (max 512 characters).")
    }

    val withScheme =
      if (trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
        trimmed
      } else {
        "https://$trimmed"
      }

    val uri =
      try {
        URI(withScheme)
      } catch (_: Exception) {
        return UrlValidationResult.Invalid("Enter a valid HTTPS link.")
      }

    if (!uri.scheme.equals("https", ignoreCase = true)) {
      return UrlValidationResult.Invalid("Only secure HTTPS links are allowed.")
    }
    if (!uri.userInfo.isNullOrEmpty()) {
      return UrlValidationResult.Invalid("Links with login credentials are not allowed.")
    }
    if (uri.port != -1 && uri.port != 443) {
      return UrlValidationResult.Invalid("Custom ports are not allowed.")
    }

    val rawHost = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: ""
    if (isBlockedHost(rawHost)) {
      return UrlValidationResult.Invalid("This website domain is blocked for safety.")
    }

    val cleanHost = rawHost.removePrefix("www.")
    val rawPath = uri.rawPath.orEmpty().ifEmpty { "/" }
    val cleanPath = if (rawPath.length > 1) rawPath.trimEnd('/').ifEmpty { "/" } else "/"

    val cleanQuery =
      uri.rawQuery
        ?.split("&")
        ?.filter { part ->
          val key = part.substringBefore("=").lowercase(Locale.US)
          key.isNotEmpty() && !key.startsWith("utm_") && key !in TRACKING_PARAMS
        }
        ?.sorted()
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString("&")

    val rebuilt =
      buildString {
        append("https://")
        append(cleanHost)
        append(cleanPath)
        if (cleanQuery != null) {
          append("?")
          append(cleanQuery)
        }
      }
    return UrlValidationResult.Valid(rebuilt)
  }

  fun isBlockedHost(host: String): Boolean {
    if (host.isBlank() || !host.contains('.')) return true
    if (PRIVATE_HOST_REGEX.matches(host) || IPV4_REGEX.matches(host)) return true
    if (host.endsWith(".local") || host.endsWith(".internal") || host.endsWith(".onion")) return true
    return BLOCKED_DOMAINS.any { blocked -> host == blocked || host.endsWith(".$blocked") }
  }

  fun isSupportedSocialUrl(url: String): Boolean {
    val normalized = (validateAndNormalize(url) as? UrlValidationResult.Valid)?.normalizedUrl ?: return false
    val host =
      try {
        URI(normalized).host?.lowercase(Locale.US)?.removePrefix("www.")?.removePrefix("m.") ?: ""
      } catch (_: Exception) {
        return false
      }
    return host in SUPPORTED_SOCIAL_HOSTS
  }

  fun sanitizeDisplayName(raw: String): String {
    return raw.replace(Regex("[\\u0000-\\u001F\\u007F]"), "").trim().take(40)
  }
}
