package de.dabo.sparschwein

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.Image
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import de.dabo.sparschwein.R
import de.dabo.sparschwein.ui.theme.SparschweinTheme


data class Einzahlung(
    val name: String,
    val betrag: Double,
    val datum: String
)

data class Abzeichen(
    val title: String,
    val emoji: String,
    val beschreibung: String,
    val erreicht: Boolean
)

fun berechneAbzeichen(gesamt: Double, sparziel: Double): List<Abzeichen> {
    return listOf(
        Abzeichen(
            title = "Erste 100 €",
            emoji = "🏆",
            beschreibung = "Sparziel komplett erreicht",
            erreicht = gesamt >= sparziel
        )
    )
}


private val Context.dataStore by preferencesDataStore(name = "sparschwein")
private val EINZAHLUNGEN_KEY = stringPreferencesKey("einzahlungen")
private val gson = Gson()

suspend fun loadEinzahlungen(context: Context): MutableList<Einzahlung> {
    return try {
        val prefs = context.dataStore.data.first()
        val json = prefs[EINZAHLUNGEN_KEY] ?: return mutableListOf()
        if (json.isBlank()) return mutableListOf()
        val listType = object : TypeToken<MutableList<Einzahlung>>() {}.type
        gson.fromJson(json, listType) ?: mutableListOf()
    } catch (e: Exception) {
        mutableListOf()   // bei Fehler: leere Liste statt Absturz
    }
}


suspend fun saveEinzahlungen(context: Context, einzahlungen: List<Einzahlung>) {
    context.dataStore.edit { prefs ->
        prefs[EINZAHLUNGEN_KEY] = gson.toJson(einzahlungen)
    }
}

fun summeFuerPerson(einzahlungen: List<Einzahlung>, name: String): Double {
    return einzahlungen.filter { it.name == name }.sumOf { it.betrag }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SparschweinTheme {
                SparschweinApp()
            }
        }
    }
}

@Composable
fun StartScreen(
    einzahlungen: List<Einzahlung>,
    onEinzahlen: (String, Double) -> Unit
) {
    val sparziel = 2000.0
    val steffi = summeFuerPerson(einzahlungen, "Steffi")
    val dani = summeFuerPerson(einzahlungen, "Dani")
    val gesamt = steffi + dani
    val prozent = if (sparziel > 0) (gesamt / sparziel).toFloat() else 0f
    val fehlt = sparziel - gesamt

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        //Karte 1: Logo, Person & Gesamt
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            //Logo links
            Image(
                painter = painterResource(R.drawable.piggytrip_logo),
                contentDescription = "PiggyTrip Logo",
                modifier = Modifier
                    .weight(0.4f)
                    .height(160.dp)
            )

            //Personenkarte
            Card(
                modifier = Modifier.weight(0.6f),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    PersonRow(label = "Steffi", betrag = steffi)
                    Spacer(modifier = Modifier.height(8.dp))
                    PersonRow(label = "Dani", betrag = dani)

                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                    Text("Gesamt", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${gesamt.toInt()} €",
                        style = MaterialTheme.typography.headlineLarge
                    )
                }
            }
        }

        //Karte 2: Fortschritt
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Sparziel: ${sparziel.toInt()} €")
                Text("Fortschritt: ${(prozent * 100).toInt()} %")
                Text("Noch betnötigt: ${fehlt.toInt()} €")

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { prozent.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                )
            }
        }
        //Karte 3: Einzahl-Buttons
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onEinzahlen("Steffi", 10.0) },
                        modifier = Modifier.weight(1f)
                    ) { Text ("Steffi + 10 €")}

                    Button(
                        onClick = { onEinzahlen("Dani", 10.0) },
                        modifier = Modifier.weight(1f)
                    ) { Text ("Dani + 10 €")}
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onEinzahlen("Steffi", 20.0) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Steffi + 20 €") }

                    Button(
                        onClick = { onEinzahlen("Dani", 20.0) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Dani + 20 €") }
                }
            }
        }
    }
}

@Composable
fun HistorieScreen(
    einzahlungen: List<Einzahlung>,
    onLoeschen: (Int) -> Unit
) {
    var zuLoeschen by remember { mutableStateOf<Int?>(null) }

    if (einzahlungen.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Noch keine Einzahlungen",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
}
//Original-Index merken, Anzeige neuste zuerst
    val eintraegeMitIndex = einzahlungen
        .mapIndexed { index, e -> index to e}
        .reversed()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(eintraegeMitIndex) { _, (originalIndex, e) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${e.name} +${e.betrag.toInt()} €",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = e.datum,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { zuLoeschen = originalIndex }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Löschen",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
    zuLoeschen?.let { index ->
        AlertDialog(
            onDismissRequest = { zuLoeschen = null },
            title = { Text("Eintrag löschen?") },
            text = { Text("Dieser Eintrag wird dauerhaft entfernt.") },
            confirmButton = {
                TextButton(onClick = {
                    onLoeschen(index)
                    zuLoeschen = null
                }) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { zuLoeschen = null}) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
fun PersonRow(label: String, betrag: Double) {
    Text(label, style = MaterialTheme.typography.labelMedium)
    Text(
        text = "${betrag.toInt()} €",
        style = MaterialTheme.typography.headlineSmall
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SparschweinApp() {
    val context = LocalContext.current
    var einzahlungen by remember { mutableStateOf(mutableListOf<Einzahlung>()) }
    var loaded by remember { mutableStateOf(false) }
    val navController = rememberNavController()
    var menuOffen by remember { mutableStateOf(false) }
    var leerenDialog by remember { mutableStateOf(false) }


    //Laden beim Starten
    LaunchedEffect(Unit) {
        einzahlungen = loadEinzahlungen(context)
        loaded = true
    }

    //Speichern bei Änderung
    LaunchedEffect(einzahlungen) {
        if (loaded) {
            saveEinzahlungen(context, einzahlungen)
        }
    }

    //Aktueller Tab für Titel + Hervorhebung
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentRoute != "start") {
                            Image(
                                painter = painterResource(R.drawable.piggytrip_logo),
                                contentDescription = "Piggytrip Logo",
                                modifier = Modifier.height(40.dp)
                            )
                        }

                        Text(
                            when (currentRoute) {
                                "historie" -> "Historie"
                                else -> "PiggyTrip"
                            }
                        )
                    }
                },
                //Block für actions
                actions = {
                    IconButton(onClick = { menuOffen = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Menü"
                        )
                    }
                    DropdownMenu(
                        expanded = menuOffen,
                        onDismissRequest = { menuOffen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sparschwein leeren") },
                            onClick = {
                                menuOffen = false
                                leerenDialog = true
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentRoute == "start",
                    onClick = {
                        navController.navigate("start") {
                            popUpTo("start") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Start") },
                    label = { Text("Start") }
                )
                NavigationBarItem(
                    selected = currentRoute == "historie",
                    onClick = {
                        navController.navigate("historie") {
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.List, contentDescription = "historie") },
                    label = { Text("Historie") }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "start",
            modifier = Modifier.padding(padding)
        ) {
            composable("start") {
                StartScreen(
                    einzahlungen = einzahlungen,
                    onEinzahlen = { name, betrag ->
                        val heute = LocalDate.now().toString()
                        einzahlungen =
                            (einzahlungen + Einzahlung(name, betrag, heute)).toMutableList()
                    }
                )
            }
            composable("historie") {
                HistorieScreen(
                    einzahlungen = einzahlungen,
                    onLoeschen = { index ->
                        einzahlungen = einzahlungen.toMutableList().apply {
                            removeAt(index)
                        }
                    }
                )
            }
        }
    }

    if (leerenDialog) {
        AlertDialog(
            onDismissRequest = { leerenDialog = false },
            title = { Text("Sparschwein leeren?") },
            text = {
                Text(
                    "Alle Einzahlungen werden gelöscht. " +
                    "Steffi, Dani und die Historie starten bei 0 €." +
                    "Einen tollen Piggy-Trip!"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    einzahlungen = mutableListOf()
                    leerenDialog = false
                }) {
                    Text("Leeren", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { leerenDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}
