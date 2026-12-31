package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.example.model.AdContributor
import com.example.model.AvatarLookupResult
import com.example.model.ContributorsPageResult
import com.example.model.PatreonContributor
import com.example.model.PatreonResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ContributorsApiClient(
  context: Context,
  private val baseUrl: String = BuildConfig.CONTRIBUTORS_API_BASE_URL.trimEnd('/'),
) {
  private val cachePrefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(8, TimeUnit.SECONDS)
      .writeTimeout(8, TimeUnit.SECONDS)
      .build()

  val isConfigured: Boolean
    get() = baseUrl.startsWith("https://") && baseUrl.length > 10

  suspend fun fetchContributorsPage(
    offset: Int = 0,
    limit: Int = 20,
    myRedirectUrl: String? = null,
  ): Result<ContributorsPageResult> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(IllegalStateException("Contributors server URL is not configured yet."))
      }
      val urlBuilder =
        "$baseUrl/api/contributors".toHttpUrlOrNull()?.newBuilder()
          ?: return@withContext Result.failure(IllegalStateException("Invalid server URL."))
      urlBuilder.addQueryParameter("offset", offset.coerceAtLeast(0).toString())
      urlBuilder.addQueryParameter("limit", limit.coerceIn(1, 20).toString())
      if (!myRedirectUrl.isNullOrBlank()) {
        urlBuilder.addQueryParameter("me", myRedirectUrl)
      }

      val request =
        Request.Builder()
          .url(urlBuilder.build())
          .get()
          .header("Accept", "application/json")
          .build()

      try {
        client.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val msg = parseErrorMessage(body) ?: "Could not load contributors (${response.code})."
            return@withContext Result.failure(IllegalStateException(msg))
          }
          val json = JSONObject(body)
          val arr = json.optJSONArray("contributors") ?: JSONArray()
          val list = parseAdContributors(arr)
          val total = json.optInt("total", list.size)
          val hasMore = json.optBoolean("hasMore", false)
          val meJson = json.optJSONObject("me")
          val myProfile = meJson?.let { parseSingleAdContributor(it, rankFallback = 0) }
          Result.success(
            ContributorsPageResult(
              contributors = list,
              total = total,
              hasMore = hasMore,
              myProfile = myProfile,
            ),
          )
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Network error while loading contributors."))
      }
    }

  suspend fun fetchPatreonContributors(): Result<PatreonResult> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(IllegalStateException("Contributors server URL is not configured yet."))
      }
      val url =
        "$baseUrl/api/patreon-contributors".toHttpUrlOrNull()
          ?: return@withContext Result.failure(IllegalStateException("Invalid server URL."))
      val request =
        Request.Builder()
          .url(url)
          .get()
          .header("Accept", "application/json")
          .build()

      try {
        client.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val msg = parseErrorMessage(body) ?: "Could not load Patreon supporters (${response.code})."
            return@withContext Result.failure(IllegalStateException(msg))
          }
          val json = JSONObject(body)
          val configured = json.optBoolean("configured", false)
          val updatedAt = json.optLong("updatedAt", System.currentTimeMillis())
          val arr = json.optJSONArray("contributors") ?: JSONArray()
          val list = parsePatreonContributors(arr)
          val result = PatreonResult(configured = configured, contributors = list, updatedAt = updatedAt)
          saveCachedPatreon(result)
          Result.success(result)
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Network error while loading Patreon supporters."))
      }
    }

  suspend fun createAdIntent(
    displayName: String,
    redirectUrl: String,
    imageUrl: String?,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(IllegalStateException("Contributors server URL is not configured yet."))
      }
      val payload =
        JSONObject()
          .put("displayName", displayName)
          .put("redirectUrl", redirectUrl)
          .apply {
            if (!imageUrl.isNullOrBlank()) {
              put("imageUrl", imageUrl)
            }
          }
      val request =
        Request.Builder()
          .url("$baseUrl/api/ad-intent")
          .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
          .header("Accept", "application/json")
          .build()

      try {
        client.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val msg = parseErrorMessage(body) ?: "Could not verify ad profile (${response.code})."
            return@withContext Result.failure(IllegalStateException(msg))
          }
          val intentId = JSONObject(body).optString("intentId", "")
          if (intentId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Server did not return a verification ID."))
          }
          Result.success(intentId)
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Network error preparing ad verification."))
      }
    }

  suspend fun resolveSocialAvatar(profileUrl: String): Result<AvatarLookupResult> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(IllegalStateException("Server not configured yet — paste an HTTPS image link manually."))
      }
      val urlBuilder =
        "$baseUrl/api/resolve-avatar".toHttpUrlOrNull()?.newBuilder()
          ?: return@withContext Result.failure(IllegalStateException("Invalid server URL."))
      urlBuilder.addQueryParameter("url", profileUrl)

      val request =
        Request.Builder()
          .url(urlBuilder.build())
          .get()
          .header("Accept", "application/json")
          .build()

      try {
        client.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val msg = parseErrorMessage(body) ?: "Could not fetch avatar (${response.code})."
            return@withContext Result.failure(IllegalStateException(msg))
          }
          val json = JSONObject(body)
          Result.success(
            AvatarLookupResult(
              imageUrl = json.optString("imageUrl", "").takeIf { it.isNotBlank() },
              platform = json.optString("platform", "").takeIf { it.isNotBlank() },
              source = json.optString("source", "none"),
              message = json.optString("message", "").takeIf { it.isNotBlank() },
            ),
          )
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException("Could not reach avatar service. You can paste an image URL manually."))
      }
    }

  fun readCachedAdContributors(maxAgeMs: Long = AD_LIST_CACHE_TTL_MS): List<AdContributor>? {
    val raw = cachePrefs.getString(KEY_AD_LIST_JSON, null) ?: return null
    val savedAt = cachePrefs.getLong(KEY_AD_LIST_SAVED_AT, 0L)
    if (System.currentTimeMillis() - savedAt > maxAgeMs) return null
    return try {
      parseAdContributors(JSONArray(raw))
    } catch (_: Exception) {
      null
    }
  }

  fun saveCachedAdContributors(list: List<AdContributor>) {
    val arr = JSONArray()
    list.take(100).forEach { item ->
      arr.put(
        JSONObject()
          .put("rank", item.rank)
          .put("redirectUrl", item.redirectUrl)
          .put("displayName", item.displayName)
          .put("imageUrl", item.imageUrl ?: JSONObject.NULL)
          .put("platform", item.platform ?: JSONObject.NULL)
          .put("adCount", item.adCount)
          .put("updatedAt", item.updatedAt),
      )
    }
    cachePrefs.edit()
      .putString(KEY_AD_LIST_JSON, arr.toString())
      .putLong(KEY_AD_LIST_SAVED_AT, System.currentTimeMillis())
      .apply()
  }

  fun readCachedPatreon(maxAgeMs: Long = PATREON_CACHE_TTL_MS): PatreonResult? {
    val raw = cachePrefs.getString(KEY_PATREON_JSON, null) ?: return null
    val savedAt = cachePrefs.getLong(KEY_PATREON_SAVED_AT, 0L)
    if (System.currentTimeMillis() - savedAt > maxAgeMs) return null
    return try {
      val json = JSONObject(raw)
      PatreonResult(
        configured = json.optBoolean("configured", false),
        contributors = parsePatreonContributors(json.optJSONArray("contributors") ?: JSONArray()),
        updatedAt = json.optLong("updatedAt", savedAt),
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun saveCachedPatreon(result: PatreonResult) {
    val arr = JSONArray()
    result.contributors.forEach { item ->
      arr.put(
        JSONObject()
          .put("id", item.id)
          .put("rank", item.rank)
          .put("displayName", item.displayName)
          .put("imageUrl", item.imageUrl ?: JSONObject.NULL)
          .put("redirectUrl", item.redirectUrl ?: JSONObject.NULL)
          .put("lifetimeCents", item.lifetimeCents),
      )
    }
    val payload =
      JSONObject()
        .put("configured", result.configured)
        .put("updatedAt", result.updatedAt)
        .put("contributors", arr)
    cachePrefs.edit()
      .putString(KEY_PATREON_JSON, payload.toString())
      .putLong(KEY_PATREON_SAVED_AT, System.currentTimeMillis())
      .apply()
  }

  private fun parseAdContributors(arr: JSONArray): List<AdContributor> {
    val list = ArrayList<AdContributor>(arr.length())
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      list.add(parseSingleAdContributor(obj, rankFallback = i + 1))
    }
    return list
  }

  private fun parseSingleAdContributor(obj: JSONObject, rankFallback: Int): AdContributor {
    return AdContributor(
      rank = obj.optInt("rank", rankFallback),
      redirectUrl = obj.optString("redirectUrl", ""),
      displayName = obj.optString("displayName", "Contributor"),
      imageUrl = obj.optString("imageUrl", "").takeIf { it.isNotBlank() && it != "null" },
      platform = obj.optString("platform", "").takeIf { it.isNotBlank() && it != "null" },
      adCount = obj.optInt("adCount", 0),
      updatedAt = obj.optLong("updatedAt", 0L),
    )
  }

  private fun parsePatreonContributors(arr: JSONArray): List<PatreonContributor> {
    val list = ArrayList<PatreonContributor>(arr.length())
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      list.add(
        PatreonContributor(
          id = obj.optString("id", "$i"),
          rank = obj.optInt("rank", i + 1),
          displayName = obj.optString("displayName", "Patreon Supporter"),
          imageUrl = obj.optString("imageUrl", "").takeIf { it.isNotBlank() && it != "null" },
          redirectUrl = obj.optString("redirectUrl", "").takeIf { it.isNotBlank() && it != "null" },
          lifetimeCents = obj.optLong("lifetimeCents", 0L),
        ),
      )
    }
    return list
  }

  private fun parseErrorMessage(body: String): String? {
    return try {
      JSONObject(body).optString("error", "").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
      null
    }
  }

  companion object {
    private const val CACHE_PREFS_NAME = "caffeine_contributors_cache"
    private const val KEY_AD_LIST_JSON = "ad_list_json"
    private const val KEY_AD_LIST_SAVED_AT = "ad_list_saved_at"
    private const val KEY_PATREON_JSON = "patreon_json"
    private const val KEY_PATREON_SAVED_AT = "patreon_saved_at"
    private const val AD_LIST_CACHE_TTL_MS = 5 * 60 * 1000L
    private const val PATREON_CACHE_TTL_MS = 10 * 60 * 1000L
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }
}
