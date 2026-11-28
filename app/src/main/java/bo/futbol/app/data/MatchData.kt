package bo.futbol.app.data

import android.content.Context

enum class MatchScope { BOLIVIA, CONMEBOL, CHAMPIONS }
enum class Timeframe { TODAY, WEEK, LAST_WEEK }

data class ClubStyle(
    val primaryHex: Long,
    val textHex: Long,
    val code: String,
    val aliases: List<String> = emptyList()
)

data class MatchItem(
    val id: String,
    val timeframe: Timeframe,
    val scope: MatchScope,
    val tabColorHex: Long,
    val tournament: String,
    val round: String,
    val dateLabel: String,
    val time: String,
    val score: String?,
    val home: String,
    val away: String,
    val stadium: String,
    val channel: String,
    val note: String,
    val isTomorrow: Boolean = false,
    val isLive: Boolean = false,
    val liveMinute: String? = null
)

data class StandingRow(
    val pos: Int,
    val team: String,
    val pj: Int,
    val pts: Int,
    val zone: String
)

object MatchRepository {
    private const val PREFS_NAME = "futbol_bolivia_prefs"
    private const val KEY_FAV_TEAM = "fav_team"
    private const val KEY_API_FOOTBALL = "api_football_key"

    val bolivianClubs = listOf(
        "ABB", "Always Ready", "Aurora", "Blooming", "Bolívar",
        "GV San José", "Guabirá", "Independiente Petrolero", "Nacional Potosí",
        "Oriente Petrolero", "Real Oruro", "Real Potosí", "Real Tomayapo",
        "San Antonio", "The Strongest", "Universitario de Vinto"
    )

    val clubStyles = mapOf(
        "Bolívar" to ClubStyle(0xFF38BDF8, 0xFF0C4A6E, "BOL", listOf("bolivar", "club bolivar")),
        "The Strongest" to ClubStyle(0xFFFACC15, 0xFF111111, "TIG", listOf("the strongest")),
        "Always Ready" to ClubStyle(0xFFFFFFFF, 0xFFDC2626, "CAR", listOf("always ready")),
        "Blooming" to ClubStyle(0xFF0EA5E9, 0xFFFFFFFF, "BLO", listOf("blooming")),
        "Oriente Petrolero" to ClubStyle(0xFF16A34A, 0xFFFFFFFF, "ORI", listOf("oriente petrolero")),
        "Aurora" to ClubStyle(0xFF38BDF8, 0xFFFFFFFF, "AUR", listOf("aurora", "club aurora")),
        "Real Potosí" to ClubStyle(0xFF7E22CE, 0xFFFFFFFF, "RPO", listOf("real potosi")),
        "Nacional Potosí" to ClubStyle(0xFFFFFFFF, 0xFFDC2626, "NPO", listOf("nacional potosi")),
        "GV San José" to ClubStyle(0xFF2563EB, 0xFFFFFFFF, "GVS", listOf("gv san jose", "gualberto villarroel")),
        "Guabirá" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "GUA", listOf("guabira")),
        "Universitario de Vinto" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "UVI", listOf("universitario de vinto", "fc universitario")),
        "Independiente Petrolero" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "IND", listOf("independiente petrolero")),
        "Real Tomayapo" to ClubStyle(0xFF16A34A, 0xFFFFFFFF, "TOM", listOf("real tomayapo")),
        "ABB" to ClubStyle(0xFFFACC15, 0xFF1E3A8A, "ABB", listOf("abb")),
        "Real Oruro" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "ROR", listOf("real oruro")),
        "San Antonio" to ClubStyle(0xFF0284C7, 0xFFFFFFFF, "SAN", listOf("san antonio", "san antonio bulo bulo")),
        "Palmeiras" to ClubStyle(0xFF15803D, 0xFFFFFFFF, "PAL", listOf("palmeiras")),
        "Estudiantes de La Plata" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "EDLP", listOf("estudiantes")),
        "Boca Juniors" to ClubStyle(0xFF1D4ED8, 0xFFFACC15, "BOC", listOf("boca juniors")),
        "Atlético Mineiro" to ClubStyle(0xFF111111, 0xFFFFFFFF, "CAM", listOf("atletico mineiro")),
        "Real Madrid" to ClubStyle(0xFFFFFFFF, 0xFF1E3A8A, "RMA", listOf("real madrid")),
        "PSV Eindhoven" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "PSV", listOf("psv")),
        "Manchester City" to ClubStyle(0xFF7DD3FC, 0xFF0C4A6E, "MCI", listOf("manchester city")),
        "Napoli" to ClubStyle(0xFF0284C7, 0xFFFFFFFF, "NAP", listOf("napoli")),
        "Arsenal" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "ARS", listOf("arsenal")),
        "Borussia Dortmund" to ClubStyle(0xFFFACC15, 0xFF111111, "BVB", listOf("borussia dortmund")),
        "Barcelona" to ClubStyle(0xFF1D4ED8, 0xFFFACC15, "FCB", listOf("barcelona")),
        "Liverpool" to ClubStyle(0xFFDC2626, 0xFFFFFFFF, "LIV", listOf("liverpool")),
        "Inter" to ClubStyle(0xFF1D4ED8, 0xFFFFFFFF, "INT", listOf("inter")),
        "Porto" to ClubStyle(0xFF1D4ED8, 0xFFFFFFFF, "POR", listOf("porto")),
        "Aston Villa" to ClubStyle(0xFF7F1D1D, 0xFFFFFFFF, "AVL", listOf("aston villa")),
        "PSG" to ClubStyle(0xFF1E3A8A, 0xFFFFFFFF, "PSG", listOf("psg", "paris saint-germain")),
        "Sabah" to ClubStyle(0xFF0F172A, 0xFFFFFFFF, "SAB", listOf("sabah")),
        "Club Brugge" to ClubStyle(0xFF1D4ED8, 0xFFFFFFFF, "BRU", listOf("club brugge"))
    )

    val standings = listOf(
        StandingRow(1, "Bolívar", 21, 48, "lib"),
        StandingRow(2, "Always Ready", 21, 48, "lib"),
        StandingRow(3, "The Strongest", 21, 42, "lib"),
        StandingRow(4, "Real Potosí", 21, 35, "sud"),
        StandingRow(5, "Oriente Petrolero", 21, 33, "sud"),
        StandingRow(6, "Aurora", 21, 31, "sud"),
        StandingRow(15, "Real Tomayapo", 21, 17, "rel"),
        StandingRow(16, "GV San José", 21, 17, "rel")
    )

    val matches = listOf(
        // HOY BOLIVIA (Sábado 28 Nov)
        MatchItem("hoy-1", Timeframe.TODAY, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 27", "Fecha 27 • Todos contra Todos", "Hoy • Sáb 28 Nov", "15:00", null, "GV San José", "Real Potosí", "Jesús Bermúdez, Oruro", "Entel Gol / Fútbol Canal", "Duelo clave por la permanencia"),
        MatchItem("hoy-2", Timeframe.TODAY, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 27", "Fecha 27 • Todos contra Todos", "Hoy • Sáb 28 Nov", "17:15", null, "Guabirá", "Universitario de Vinto", "Gilberto Parada, Montero", "Entel Gol / Fútbol Canal", "Jornada sabatina en Montero"),
        MatchItem("hoy-3", Timeframe.TODAY, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 27", "Fecha 27 • Todos contra Todos", "Hoy • Sáb 28 Nov", "19:30", null, "Nacional Potosí", "Oriente Petrolero", "Víctor Agustín Ugarte, Potosí", "Entel Gol / Fútbol Canal", "Cierre de la jornada de hoy"),

        // SEMANA BOLIVIA (Mañana Dom 29 Nov + Fecha 28)
        MatchItem("sem-dom-1", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 27", "Fecha 27 • Todos contra Todos", "Mañana • Dom 29 Nov", "15:00", null, "Aurora", "The Strongest", "Félix Capriles, Cochabamba", "Entel Gol / Fútbol Canal", "Partidazo en el valle", isTomorrow = true),
        MatchItem("sem-dom-2", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 27", "Fecha 27 • Todos contra Todos", "Mañana • Dom 29 Nov", "17:15", null, "Bolívar", "Always Ready", "Hernando Siles, La Paz", "Entel Gol / Fútbol Canal", "Duelo directo por el liderato", isTomorrow = true),
        MatchItem("sem-dom-3", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 27", "Fecha 27 • Todos contra Todos", "Mañana • Dom 29 Nov", "19:30", null, "Blooming", "San Antonio", "Tahuichi Aguilera, Santa Cruz", "Entel Gol / Fútbol Canal", "Cierre de la Fecha 27", isTomorrow = true),
        MatchItem("sem-f28-1", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Mar 1 Dic", "15:00", null, "Real Oruro", "ABB", "Jesús Bermúdez, Oruro", "Entel Gol / Fútbol Canal", "Apertura de la Fecha 28"),
        MatchItem("sem-f28-2", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Mar 1 Dic", "17:15", null, "Real Tomayapo", "Guabirá", "IV Centenario, Tarija", "Entel Gol / Fútbol Canal", "Fecha 28 en Tarija"),
        MatchItem("sem-f28-3", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Mar 1 Dic", "19:30", null, "Real Potosí", "Universitario de Vinto", "Víctor Agustín Ugarte, Potosí", "Entel Gol / Fútbol Canal", "Fecha 28 en la Villa Imperial"),
        MatchItem("sem-f28-4", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Mié 2 Dic", "15:00", null, "Always Ready", "Blooming", "Villa Ingenio, El Alto", "Entel Gol / Fútbol Canal", "Fecha 28 en El Alto"),
        MatchItem("sem-f28-5", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Mié 2 Dic", "18:30", null, "The Strongest", "Nacional Potosí", "Hernando Siles, La Paz", "Entel Gol / Fútbol Canal", "Fecha 28 en La Paz"),
        MatchItem("sem-f28-6", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Mié 2 Dic", "20:30", null, "Oriente Petrolero", "Bolívar", "Tahuichi Aguilera, Santa Cruz", "Entel Gol / Fútbol Canal", "Clásico interdepartamental"),
        MatchItem("sem-f28-7", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Jue 3 Dic", "15:00", null, "San Antonio", "GV San José", "Carlos Villegas, Entre Ríos", "Entel Gol / Fútbol Canal", "Fecha 28 en el trópico"),
        MatchItem("sem-f28-8", Timeframe.WEEK, MatchScope.BOLIVIA, 0xFF38BDF8, "Copa Oficial • Fecha 28", "Fecha 28 • Todos contra Todos", "Jue 3 Dic", "20:00", null, "Aurora", "Independiente Petrolero", "Félix Capriles, Cochabamba", "Entel Gol / Fútbol Canal", "Cierre de la Fecha 28"),

        // RESULTADOS BOLIVIA
        MatchItem("lw-bol-1", Timeframe.LAST_WEEK, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 27", "Fecha 27 • Viernes", "Vie 27 Nov", "Final", "4 - 1", "Independiente Petrolero", "Real Oruro", "Olímpico Patria, Sucre", "Entel Gol / Fútbol Canal", "Goleada en Sucre"),
        MatchItem("lw-bol-2", Timeframe.LAST_WEEK, MatchScope.BOLIVIA, 0xFFFACC15, "Copa Paceña • Final Vuelta", "Gran Final 2026", "Mié 25 Nov", "Final", "0 - 0", "Real Potosí", "Always Ready", "Víctor Agustín Ugarte, Potosí", "Entel Gol / YouTube FBF", "Always Ready Campeón (Global 3-1)"),
        MatchItem("lw-bol-3", Timeframe.LAST_WEEK, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 26", "Fecha 26", "Dom 22 Nov", "Final", "3 - 1", "The Strongest", "Blooming", "Hernando Siles, La Paz", "Entel Gol / Fútbol Canal", "El Tigre aseguró torneo internacional"),
        MatchItem("lw-bol-4", Timeframe.LAST_WEEK, MatchScope.BOLIVIA, 0xFF22C55E, "Copa Oficial • Fecha 26", "Fecha 26", "Dom 22 Nov", "Final", "2 - 1", "Real Potosí", "Bolívar", "Víctor Agustín Ugarte, Potosí", "Entel Gol / Fútbol Canal", "Triunfo lila en Potosí"),

        // CONMEBOL
        MatchItem("con-lib-1", Timeframe.TODAY, MatchScope.CONMEBOL, 0xFFFB7185, "Copa Libertadores • Final", "Final Única 2026", "Hoy • Sáb 28 Nov", "16:00", null, "Palmeiras", "Estudiantes de La Plata", "Estadio Centenario, Montevideo", "ESPN / Disney+", "17:00 hora local (16:00 hora Bolivia)"),
        MatchItem("con-sud-1", Timeframe.LAST_WEEK, MatchScope.CONMEBOL, 0xFFA78BFA, "Copa Sudamericana • Final", "Final Única 2026", "Sáb 21 Nov", "Final", "0 - 2", "Atlético Mineiro", "Boca Juniors", "Metropolitano, Barranquilla", "ESPN / DSports", "Boca Juniors Campeón 2026"),

        // CHAMPIONS LEAGUE
        MatchItem("ucl-f6-1", Timeframe.WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 6", "Fase de Liga • Próxima", "Mar 8 Dic", "15:00", null, "Arsenal", "Real Madrid", "Emirates Stadium, Londres", "ESPN / Disney+", "Partidazo de la Fecha 6"),
        MatchItem("ucl-f6-2", Timeframe.WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 6", "Fase de Liga • Próxima", "Mié 9 Dic", "15:00", null, "Barcelona", "Manchester City", "Camp Nou, Barcelona", "ESPN / Disney+", "Choque estelar en Barcelona"),
        MatchItem("ucl-f6-3", Timeframe.WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 6", "Fase de Liga • Próxima", "Mar 8 Dic", "15:00", null, "Borussia Dortmund", "Inter", "Signal Iduna Park, Dortmund", "ESPN / Disney+", "Fecha 6 Fase de Liga"),
        MatchItem("ucl-f6-4", Timeframe.WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 6", "Fase de Liga • Próxima", "Mar 8 Dic", "15:00", null, "Liverpool", "Porto", "Anfield, Liverpool", "ESPN / Disney+", "Fecha 6 Fase de Liga"),
        MatchItem("ucl-f6-5", Timeframe.WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 6", "Fase de Liga • Próxima", "Mié 9 Dic", "15:00", null, "Aston Villa", "PSG", "Villa Park, Birmingham", "ESPN / Disney+", "Fecha 6 Fase de Liga"),
        MatchItem("ucl-f5-1", Timeframe.LAST_WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 5", "Fase de Liga", "Mar 24 Nov", "Final", "5 - 1", "Real Madrid", "PSV Eindhoven", "Santiago Bernabéu, Madrid", "ESPN / Disney+", "Goleada merengue"),
        MatchItem("ucl-f5-2", Timeframe.LAST_WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 5", "Fase de Liga", "Mar 24 Nov", "Final", "2 - 2", "Manchester City", "Napoli", "Etihad Stadium, Mánchester", "ESPN / Disney+", "Empate en Inglaterra"),
        MatchItem("ucl-f5-3", Timeframe.LAST_WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 5", "Fase de Liga", "Mar 24 Nov", "Final", "1 - 1", "Arsenal", "Borussia Dortmund", "Emirates Stadium, Londres", "ESPN / Disney+", "Reparto de puntos"),
        MatchItem("ucl-f5-4", Timeframe.LAST_WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 5", "Fase de Liga", "Mié 25 Nov", "Final", "1 - 4", "Sabah", "Barcelona", "Tofiq Bahramov, Bakú", "ESPN / Disney+", "Victoria visitante culé"),
        MatchItem("ucl-f5-5", Timeframe.LAST_WEEK, MatchScope.CHAMPIONS, 0xFF60A5FA, "Champions League • Fecha 5", "Fase de Liga", "Mié 25 Nov", "Final", "0 - 3", "Club Brugge", "Liverpool", "Jan Breydel, Brujas", "ESPN / Disney+", "Triunfo de Liverpool")
    )

    fun getFavoriteTeam(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FAV_TEAM, "") ?: ""
    }

    fun setFavoriteTeam(context: Context, team: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FAV_TEAM, team)
            .apply()
    }

    fun getApiFootballKey(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_API_FOOTBALL, "") ?: ""
    }

    fun setApiFootballKey(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_API_FOOTBALL, key.trim())
            .apply()
    }

    fun isFavoriteMatch(match: MatchItem, favTeam: String): Boolean {
        return favTeam.isNotBlank() && (match.home == favTeam || match.away == favTeam)
    }

    fun getTodayTopThreeForWidget(context: Context): List<MatchItem> {
        val fav = getFavoriteTeam(context)
        val today = matches.filter { it.scope == MatchScope.BOLIVIA && it.timeframe == Timeframe.TODAY }
        return sortWithFavoriteFirst(today, fav).take(3)
    }

    fun sortWithFavoriteFirst(list: List<MatchItem>, favTeam: String): List<MatchItem> {
        if (favTeam.isBlank()) return list
        val fav = list.filter { isFavoriteMatch(it, favTeam) }
        val rest = list.filterNot { isFavoriteMatch(it, favTeam) }
        return fav + rest
    }
}
