package bo.futbol.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import bo.futbol.app.data.ClubStyle
import bo.futbol.app.data.MatchItem
import bo.futbol.app.data.MatchRepository
import bo.futbol.app.data.MatchScope
import bo.futbol.app.data.SportsSyncService
import bo.futbol.app.data.Timeframe
import bo.futbol.app.notifications.DailyMatchNotificationWorker
import bo.futbol.app.widget.MatchesWidgetProvider
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BgCream = Color(0xFFFAF8F5)
private val InkBlack = Color(0xFF111111)
private val NeoGreen = Color(0xFF22C55E)
private val NeoYellow = Color(0xFFFACC15)
private val NeoSoftYellow = Color(0xFFFEF08A)
private val NeoPink = Color(0xFFFB7185)
private val NeoPurple = Color(0xFF8B5CF6)
private val NeoRed = Color(0xFFEF4444)

class MainActivity : ComponentActivity() {

    private val requestNotifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        DailyMatchNotificationWorker.scheduleDaily1Pm(this)
        MatchesWidgetProvider.refreshAll(this)

        setContent {
            MaterialTheme {
                FutbolBoliviaApp()
            }
        }
    }
}

@Composable
fun FutbolBoliviaApp() {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var isInternational by remember { mutableStateOf(false) }
    var intlScope by remember { mutableStateOf(MatchScope.CONMEBOL) }
    var timeframe by remember { mutableStateOf(Timeframe.TODAY) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var favoriteTeam by remember { mutableStateOf(MatchRepository.getFavoriteTeam(context)) }
    var selectedMatch by remember { mutableStateOf<MatchItem?>(null) }
    var showStandings by remember { mutableStateOf(false) }
    var favDropdownExpanded by remember { mutableStateOf(false) }

    var crestUrls by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var liveMatches by remember { mutableStateOf(MatchRepository.matches) }

    LaunchedEffect(Unit) {
        crestUrls = SportsSyncService.fetchOfficialCrests()
        while (true) {
            liveMatches = SportsSyncService.syncLiveScores(MatchRepository.matches)
            delay(60_000L)
        }
    }

    val activeScope = if (!isInternational) MatchScope.BOLIVIA else intlScope

    val filteredMatches = remember(liveMatches, activeScope, timeframe, searchQuery, favoriteTeam) {
        val base = liveMatches.filter { m ->
            m.scope == activeScope && m.timeframe == timeframe && (
                searchQuery.isBlank() ||
                    m.home.contains(searchQuery, ignoreCase = true) ||
                    m.away.contains(searchQuery, ignoreCase = true) ||
                    m.stadium.contains(searchQuery, ignoreCase = true)
                )
        }
        if (timeframe == Timeframe.TODAY) {
            MatchRepository.sortWithFavoriteFirst(base, favoriteTeam)
        } else {
            base
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = BgCream,
                modifier = Modifier.width(310.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Menú", fontWeight = FontWeight.Black, fontSize = 18.sp, color = InkBlack)
                        NeoIconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = InkBlack)
                        }
                    }

                    // Tabla
                    NeoCard(backgroundColor = Color.White) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showStandings = !showStandings }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("📊 Tabla", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = InkBlack)
                                Text(if (showStandings) "▲" else "▼", fontWeight = FontWeight.Black, fontSize = 12.sp, color = InkBlack)
                            }
                            if (showStandings) {
                                HorizontalDivider(thickness = 2.dp, color = InkBlack)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(BgCream)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MatchRepository.standings.forEach { row ->
                                        val dotColor = when (row.zone) {
                                            "lib" -> NeoGreen
                                            "sud" -> Color(0xFF0EA5E9)
                                            else -> NeoPink
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White)
                                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                                Text("${row.pos}", fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color.Gray)
                                                Text(row.team, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = InkBlack)
                                            }
                                            Text("${row.pj} · ${row.pts} pts", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = InkBlack)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Equipo favorito
                    NeoCard(backgroundColor = Color.White) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("⭐ Equipo favorito", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = InkBlack)
                            Box {
                                OutlinedButton(
                                    onClick = { favDropdownExpanded = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(2.dp, InkBlack),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = BgCream)
                                ) {
                                    Text(
                                        text = favoriteTeam.ifBlank { "Ninguno (solo por horario)" },
                                        color = InkBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                DropdownMenu(
                                    expanded = favDropdownExpanded,
                                    onDismissRequest = { favDropdownExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Ninguno (solo por horario)") },
                                        onClick = {
                                            favoriteTeam = ""
                                            MatchRepository.setFavoriteTeam(context, "")
                                            MatchesWidgetProvider.refreshAll(context)
                                            favDropdownExpanded = false
                                        }
                                    )
                                    MatchRepository.bolivianClubs.forEach { club ->
                                        DropdownMenuItem(
                                            text = { Text(club) },
                                            onClick = {
                                                favoriteTeam = club
                                                MatchRepository.setFavoriteTeam(context, club)
                                                MatchesWidgetProvider.refreshAll(context)
                                                favDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Text(
                                "Si juega hoy, aparece primero en el widget y en la lista.",
                                fontSize = 11.sp,
                                color = Color.DarkGray
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = BgCream,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoIconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menú", tint = InkBlack)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoIconButton(onClick = {
                            scope.launch {
                                liveMatches = SportsSyncService.syncLiveScores(MatchRepository.matches)
                            }
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualizar en vivo", tint = InkBlack)
                        }
                        NeoPillButton(
                            text = "🌎 Copas",
                            background = if (isInternational) NeoPurple else Color.White,
                            textColor = if (isInternational) Color.White else InkBlack,
                            onClick = { isInternational = !isInternational }
                        )
                        NeoIconButton(onClick = { showSearch = !showSearch }) {
                            Icon(Icons.Default.Search, contentDescription = "Buscar", tint = InkBlack)
                        }
                    }
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .border(width = 2.dp, color = InkBlack)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BottomTabButton(
                            label = "⚽ Hoy",
                            selected = timeframe == Timeframe.TODAY,
                            modifier = Modifier.weight(1f),
                            onClick = { timeframe = Timeframe.TODAY }
                        )
                        BottomTabButton(
                            label = "📆 Semana",
                            selected = timeframe == Timeframe.WEEK,
                            modifier = Modifier.weight(1f),
                            onClick = { timeframe = Timeframe.WEEK }
                        )
                        BottomTabButton(
                            label = "📋 Resultados",
                            selected = timeframe == Timeframe.LAST_WEEK,
                            modifier = Modifier.weight(1f),
                            onClick = { timeframe = Timeframe.LAST_WEEK }
                        )
                    }
                }
            }
        ) { innerPadding ->
            val heroTitle = when {
                !isInternational && timeframe == Timeframe.TODAY -> "Hoy en Bolivia.\nDivisión Profesional."
                !isInternational && timeframe == Timeframe.WEEK -> "Esta semana.\nCalendario."
                !isInternational -> "Última semana.\nResultados."
                activeScope == MatchScope.CHAMPIONS -> "Champions\nLeague."
                else -> "Libertadores y\nSudamericana."
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                item {
                    Text(
                        text = heroTitle,
                        fontSize = 27.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Black,
                        color = InkBlack
                    )
                }

                if (showSearch) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar equipo o estadio...", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = InkBlack,
                                unfocusedBorderColor = InkBlack
                            )
                        )
                    }
                }

                if (isInternational) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeoPillButton(
                                text = "Libertadores & Sudamericana",
                                background = if (intlScope == MatchScope.CONMEBOL) NeoPink else Color.White,
                                textColor = InkBlack,
                                onClick = { intlScope = MatchScope.CONMEBOL }
                            )
                            NeoPillButton(
                                text = "Champions",
                                background = if (intlScope == MatchScope.CHAMPIONS) NeoPink else Color.White,
                                textColor = InkBlack,
                                onClick = { intlScope = MatchScope.CHAMPIONS }
                            )
                        }
                    }
                }

                if (timeframe == Timeframe.WEEK) {
                    val tomorrowList = filteredMatches.filter { it.isTomorrow }
                    val restList = filteredMatches.filterNot { it.isTomorrow }

                    if (tomorrowList.isNotEmpty()) {
                        item {
                            TomorrowSpecialBox(
                                matches = tomorrowList,
                                crestUrls = crestUrls,
                                onSelect = { selectedMatch = it }
                            )
                        }
                    }
                    if (restList.isNotEmpty() && tomorrowList.isNotEmpty()) {
                        item {
                            Text(
                                "RESTO DE LA SEMANA",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.DarkGray
                            )
                        }
                    }
                    items(restList, key = { it.id }) { match ->
                        MatchFolderCard(
                            match = match,
                            isFavorite = MatchRepository.isFavoriteMatch(match, favoriteTeam),
                            crestUrls = crestUrls,
                            onClick = { selectedMatch = match }
                        )
                    }
                } else if (filteredMatches.isEmpty()) {
                    item {
                        NeoCard(backgroundColor = Color.White) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No hay partidos aquí", fontWeight = FontWeight.ExtraBold, color = InkBlack)
                                Spacer(Modifier.height(4.dp))
                                Text("Prueba cambiando entre Hoy, Semana o Resultados.", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                } else {
                    items(filteredMatches, key = { it.id }) { match ->
                        MatchFolderCard(
                            match = match,
                            isFavorite = MatchRepository.isFavoriteMatch(match, favoriteTeam),
                            crestUrls = crestUrls,
                            onClick = { selectedMatch = match }
                        )
                    }
                }
            }
        }
    }

    selectedMatch?.let { match ->
        MatchDetailDialog(match = match, crestUrls = crestUrls, onDismiss = { selectedMatch = null })
    }
}

@Composable
fun TomorrowSpecialBox(
    matches: List<MatchItem>,
    crestUrls: Map<String, String>,
    onSelect: (MatchItem) -> Unit
) {
    NeoCard(backgroundColor = NeoSoftYellow) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MAÑANA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = NeoYellow,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(InkBlack)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    Text("Domingo 29 Nov", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = InkBlack)
                }
                Text("${matches.size} partidos", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkBlack)
            }

            matches.forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(2.dp, InkBlack, RoundedCornerShape(12.dp))
                        .clickable { onSelect(m) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(m.home, modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp))
                    ClubBadge(m.home, size = 26, crestUrl = crestUrls[m.home])
                    Text(
                        text = m.time,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BgCream)
                            .border(2.dp, InkBlack, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                    ClubBadge(m.away, size = 26, crestUrl = crestUrls[m.away])
                    Spacer(Modifier.width(6.dp))
                    Text(m.away, modifier = Modifier.weight(1f), textAlign = TextAlign.Start, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun MatchFolderCard(
    match: MatchItem,
    isFavorite: Boolean,
    crestUrls: Map<String, String>,
    onClick: () -> Unit
) {
    val tabColor = if (isFavorite) NeoYellow else if (match.isLive) NeoRed else Color(match.tabColorHex)
    Column {
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .width(104.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(tabColor)
                .border(2.dp, InkBlack, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
        )
        NeoCard(backgroundColor = Color.White, modifier = Modifier.clickable(onClick = onClick)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(match.tournament.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (match.isLive && match.liveMinute != null) {
                        Text(
                            text = "● EN VIVO ${match.liveMinute} • Inicio ${match.time}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeoRed)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    } else {
                        Text(match.dateLabel, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = InkBlack)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(match.home, modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(8.dp))
                    ClubBadge(match.home, size = 32, crestUrl = crestUrls[match.home])
                    Text(
                        text = match.score ?: match.time,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = if (match.isLive) Color.White else InkBlack,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (match.isLive) NeoRed else if (match.score != null) NeoYellow else BgCream)
                            .border(2.dp, InkBlack, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    ClubBadge(match.away, size = 32, crestUrl = crestUrls[match.away])
                    Spacer(Modifier.width(8.dp))
                    Text(match.away, modifier = Modifier.weight(1f), textAlign = TextAlign.Start, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HorizontalDivider(color = Color(0xFFF1F5F9))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🏟️ ${match.stadium}", fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Ver →", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkBlack)
                }
            }
        }
    }
}

@Composable
fun MatchDetailDialog(
    match: MatchItem,
    crestUrls: Map<String, String>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        NeoCard(backgroundColor = BgCream) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        match.tournament.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeoYellow)
                            .border(2.dp, InkBlack, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    NeoIconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = InkBlack)
                    }
                }
                NeoCard(backgroundColor = Color.White) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (match.isLive && match.liveMinute != null) {
                            Text(
                                "● EN VIVO • ${match.liveMinute} (Inicio ${match.time})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = NeoRed
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                ClubBadge(match.home, size = 40, crestUrl = crestUrls[match.home])
                                Spacer(Modifier.height(4.dp))
                                Text(match.home, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            }
                            Text(
                                match.score ?: match.time,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = if (match.isLive) Color.White else InkBlack,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (match.isLive) NeoRed else BgCream)
                                    .border(2.dp, InkBlack, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                ClubBadge(match.away, size = 40, crestUrl = crestUrls[match.away])
                                Spacer(Modifier.height(4.dp))
                                Text(match.away, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(match.note, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857), textAlign = TextAlign.Center)
                    }
                }
                DetailRow("Fase:", match.round)
                DetailRow("Inicio / Fecha:", "${match.dateLabel} • ${match.time}")
                DetailRow("Estadio:", match.stadium)
                DetailRow("Canal / Señal:", match.channel, highlight = true)
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
        Text(value, fontSize = 12.sp, color = if (highlight) Color(0xFF047857) else InkBlack, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.End)
    }
}

@Composable
fun ClubBadge(teamName: String, size: Int, crestUrl: String? = null) {
    val style = MatchRepository.clubStyles[teamName]
        ?: ClubStyle(0xFFE2E8F0, 0xFF111111, teamName.take(3).uppercase())

    if (!crestUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
            model = crestUrl,
            contentDescription = teamName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size.dp),
            loading = { FallbackBadgeBox(style, size) },
            error = { FallbackBadgeBox(style, size) }
        )
    } else {
        FallbackBadgeBox(style, size)
    }
}

@Composable
fun FallbackBadgeBox(style: ClubStyle, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color(style.primaryHex))
            .border(2.dp, InkBlack, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = style.code,
            color = Color(style.textHex),
            fontSize = (size * 0.30f).sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun NeoCard(
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(InkBlack)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(backgroundColor)
                .border(2.dp, InkBlack, RoundedCornerShape(16.dp))
        ) {
            content()
        }
    }
}

@Composable
fun NeoIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(2.dp, InkBlack, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun NeoPillButton(text: String, background: Color, textColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .border(2.dp, InkBlack, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun BottomTabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NeoGreen else Color.White)
            .border(2.dp, InkBlack, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = InkBlack)
    }
}
