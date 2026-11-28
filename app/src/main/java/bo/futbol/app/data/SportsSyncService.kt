package bo.futbol.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object SportsSyncService {

    private fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed.replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "").trim()
    }

    private fun fetchJson(urlStr: String): JSONObject? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            if (conn.responseCode == 200) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(text)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchOfficialCrests(): Map<String, String> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, String>()
        val boliviaJson = fetchJson(
            "https://www.thesportsdb.com/api/v1/json/3/search_all_teams.php?l=Bolivian%20Primera%20Divisi%C3%B3n"
        )
        val teams = boliviaJson?.optJSONArray("teams")
        if (teams != null) {
            for (i in 0 until teams.length()) {
                val obj = teams.optJSONObject(i) ?: continue
                val apiName = normalize(obj.optString("strTeam"))
                val badge = obj.optString("strBadge")
                if (badge.isBlank()) continue
                MatchRepository.clubStyles.forEach { (clubName, style) ->
                    val aliases = if (style.aliases.isNotEmpty()) style.aliases else listOf(normalize(clubName))
                    if (aliases.any { apiName.contains(it) || it.contains(apiName) }) {
                        result[clubName] = "$badge/tiny"
                    }
                }
            }
        }
        result
    }

    suspend fun syncLiveScores(baseMatches: List<MatchItem>): List<MatchItem> = withContext(Dispatchers.IO) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val dayJson = fetchJson("https://www.thesportsdb.com/api/v1/json/3/eventsday.php?d=$todayStr&s=Soccer")
        val events = dayJson?.optJSONArray("events")

        val apiMap = mutableMapOf<String, Triple<String?, String?, Boolean>>()
        if (events != null) {
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                val h = normalize(ev.optString("strHomeTeam"))
                val a = normalize(ev.optString("strAwayTeam"))
                val hs = ev.optString("intHomeScore", "")
                val asScore = ev.optString("intAwayScore", "")
                val status = ev.optString("strStatus", "")
                val scoreStr = if (hs.isNotBlank() && asScore.isNotBlank() && hs != "null" && asScore != "null") {
                    "$hs - $asScore"
                } else null
                val isLive = status.contains("1H") || status.contains("2H") || status.contains("HT") || status.contains("Live", ignoreCase = true)
                val minute = if (isLive && status.isNotBlank()) status else null
                apiMap["$h|$a"] = Triple(scoreStr, minute, isLive)
            }
        }

        val now = Calendar.getInstance()
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        baseMatches.map { m ->
            if (m.timeframe != Timeframe.TODAY) return@map m

            // 1. Check live API match
            val matched = apiMap.entries.firstOrNull { (key, _) ->
                val parts = key.split("|")
                val hKey = parts.getOrNull(0) ?: ""
                val aKey = parts.getOrNull(1) ?: ""
                hKey.contains(normalize(m.home).take(5)) && aKey.contains(normalize(m.away).take(5))
            }?.value

            if (matched != null) {
                return@map m.copy(
                    score = matched.first ?: if (matched.third) "0 - 0" else m.score,
                    isLive = matched.third,
                    liveMinute = matched.second
                )
            }

            // 2. Fallback: compute elapsed minute locally if match already kicked off today
            val timeParts = m.time.split(":")
            if (timeParts.size == 2) {
                val startH = timeParts[0].toIntOrNull()
                val startM = timeParts[1].toIntOrNull()
                if (startH != null && startM != null) {
                    val startTotal = startH * 60 + startM
                    val diff = nowMinutes - startTotal
                    if (diff in 0..115) {
                        val minLabel = when {
                            diff <= 45 -> "${diff.coerceAtLeast(1)}'"
                            diff <= 60 -> "ET"
                            diff <= 105 -> "${diff - 15}'"
                            else -> "90+'"
                        }
                        return@map m.copy(
                            isLive = true,
                            liveMinute = minLabel,
                            score = m.score ?: "0 - 0"
                        )
                    }
                }
            }
            m
        }
    }
}
