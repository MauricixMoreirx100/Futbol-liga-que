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

    private fun fetchJson(urlStr: String, apiKey: String? = null): JSONObject? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                if (!apiKey.isNullOrBlank()) {
                    setRequestProperty("x-apisports-key", apiKey)
                }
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

    suspend fun fetchOfficialCrests(apiFootballKey: String = ""): Map<String, String> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, String>()

        // 1. If user provided free API-Football key (100 req/day), load all Bolivian league teams with official logos
        if (apiFootballKey.isNotBlank()) {
            val apiJson = fetchJson(
                "https://v3.football.api-sports.io/teams?league=344&season=2026",
                apiKey = apiFootballKey
            )
            val resp = apiJson?.optJSONArray("response")
            if (resp != null) {
                for (i in 0 until resp.length()) {
                    val item = resp.optJSONObject(i) ?: continue
                    val teamObj = item.optJSONObject("team") ?: continue
                    val apiName = normalize(teamObj.optString("name"))
                    val logo = teamObj.optString("logo")
                    if (logo.isBlank()) continue
                    MatchRepository.clubStyles.forEach { (clubName, style) ->
                        val aliases = if (style.aliases.isNotEmpty()) style.aliases else listOf(normalize(clubName))
                        if (aliases.any { apiName.contains(it) || it.contains(apiName) }) {
                            result[clubName] = logo
                        }
                    }
                }
            }
        }

        // 2. Always fill/supplement from TheSportsDB free API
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
                    if (!result.containsKey(clubName)) {
                        val aliases = if (style.aliases.isNotEmpty()) style.aliases else listOf(normalize(clubName))
                        if (aliases.any { apiName.contains(it) || it.contains(apiName) }) {
                            result[clubName] = "$badge/tiny"
                        }
                    }
                }
            }
        }
        result
    }

    suspend fun syncLiveScores(
        baseMatches: List<MatchItem>,
        apiFootballKey: String = ""
    ): List<MatchItem> = withContext(Dispatchers.IO) {
        val apiMap = mutableMapOf<String, Triple<String?, String?, Boolean>>()

        // 1. Optional API-Football live fixtures
        if (apiFootballKey.isNotBlank()) {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val apiJson = fetchJson(
                "https://v3.football.api-sports.io/fixtures?date=$todayStr&league=344&season=2026",
                apiKey = apiFootballKey
            )
            val resp = apiJson?.optJSONArray("response")
            if (resp != null) {
                for (i in 0 until resp.length()) {
                    val item = resp.optJSONObject(i) ?: continue
                    val fixture = item.optJSONObject("fixture") ?: continue
                    val status = fixture.optJSONObject("status") ?: continue
                    val teams = item.optJSONObject("teams") ?: continue
                    val goals = item.optJSONObject("goals") ?: continue
                    val h = normalize(teams.optJSONObject("home")?.optString("name") ?: "")
                    val a = normalize(teams.optJSONObject("away")?.optString("name") ?: "")
                    val short = status.optString("short", "")
                    val elapsed = status.optInt("elapsed", 0)
                    val gh = if (!goals.isNull("home")) goals.optInt("home").toString() else null
                    val ga = if (!goals.isNull("away")) goals.optInt("away").toString() else null
                    val scoreStr = if (gh != null && ga != null) "$gh - $ga" else null
                    val isLive = short in listOf("1H", "HT", "2H", "ET", "P", "LIVE")
                    val minStr = if (isLive && elapsed > 0) "${elapsed}'" else if (isLive) short else null
                    apiMap["$h|$a"] = Triple(scoreStr, minStr, isLive)
                }
            }
        }

        // 2. Fallback to TheSportsDB day events
        if (apiMap.isEmpty()) {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val dayJson = fetchJson("https://www.thesportsdb.com/api/v1/json/3/eventsday.php?d=$todayStr&s=Soccer")
            val events = dayJson?.optJSONArray("events")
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
        }

        val now = Calendar.getInstance()
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        baseMatches.map { m ->
            if (m.timeframe != Timeframe.TODAY) return@map m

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
