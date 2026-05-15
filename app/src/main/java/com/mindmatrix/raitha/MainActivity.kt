package com.mindmatrix.raitha

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RaithaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val context = LocalContext.current.applicationContext
                    val viewModel = remember { RaithaViewModel(context) }
                    RaithaApp(viewModel)
                }
            }
        }
    }
}

data class FarmerProfile(
    val uid: String = "",
    val name: String = "",
    val language: String = "en",
    val cropType: String = "ragi",
    val soilType: String = "red",
    val village: String = "",
    val landSize: Double = 0.0
)

data class SoilRecord(
    val nitrogen: Double = 20.0,
    val phosphorus: Double = 30.0,
    val potassium: Double = 40.0,
    val ph: Double = 6.5,
    val moisture: Double = 45.0
)

data class FarmingLog(
    val activity: String = "",
    val crop: String = "",
    val date: String = "",
    val notes: String = "",
    val yieldEstimation: Double? = null
)

data class WeatherSnapshot(
    val temperature: Int = 28,
    val humidity: Int = 65,
    val rainChance: Int = 20,
    val heavyRainInDays: Int = 3
)

data class UiState(
    val loading: Boolean = true,
    val userId: String? = null,
    val profile: FarmerProfile? = null,
    val soil: SoilRecord = SoilRecord(),
    val logs: List<FarmingLog> = emptyList(),
    val weather: WeatherSnapshot = WeatherSnapshot(),
    val error: String? = null,
    val isGuest: Boolean = false
)

class RaithaViewModel(private val appContext: Context) : ViewModel() {
    private var auth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        _state.value = UiState(loading = false)
    }

    private fun backend(): Pair<FirebaseAuth, FirebaseFirestore>? {
        val existingAuth = auth
        val existingStore = firestore
        if (existingAuth != null && existingStore != null) return existingAuth to existingStore

        return runCatching {
            val initializedAuth = FirebaseAuth.getInstance()
            val initializedStore = FirebaseFirestore.getInstance()
            auth = initializedAuth
            firestore = initializedStore
            initializedAuth to initializedStore
        }.getOrElse {
            _state.value = _state.value.copy(
                loading = false,
                error = "Firebase setup failed: ${it.message ?: it.javaClass.simpleName}"
            )
            null
        }
    }

    fun signIn(email: String, password: String) {
        val (authRef, _) = backend() ?: return
        viewModelScope.launch {
            runCatching {
                _state.value = _state.value.copy(loading = true, error = null)
                val result = authRef.signInWithEmailAndPassword(email.trim(), password).await()
                loadUser(result.user!!.uid)
            }.onFailure { showError(it) }
        }
    }

    fun createAccount(email: String, password: String, name: String) {
        val (authRef, _) = backend() ?: return
        viewModelScope.launch {
            runCatching {
                _state.value = _state.value.copy(loading = true, error = null)
                val result = authRef.createUserWithEmailAndPassword(email.trim(), password).await()
                val uid = result.user!!.uid
                val profile = FarmerProfile(uid = uid, name = name.ifBlank { "Farmer" })
                saveProfileNow(profile)
                loadUser(uid)
            }.onFailure { showError(it) }
        }
    }

    fun continueAsGuest() {
        _state.value = UiState(
            loading = false,
            userId = "guest",
            profile = FarmerProfile(
                uid = "guest",
                name = "Guest Farmer",
                language = "en",
                cropType = "ragi",
                soilType = "red",
                village = "Demo Village",
                landSize = 2.0
            ),
            soil = SoilRecord(nitrogen = 35.0, phosphorus = 28.0, potassium = 42.0, ph = 6.6, moisture = 52.0),
            logs = listOf(
                FarmingLog(
                    activity = "Demo sowing check",
                    crop = "ragi",
                    date = "Today",
                    notes = "Guest mode data stays on this screen and is not saved to Firebase."
                )
            ),
            isGuest = true
        )
    }

    fun saveProfile(profile: FarmerProfile) {
        if (_state.value.isGuest) {
            _state.value = _state.value.copy(profile = profile.copy(uid = "guest"))
            return
        }
        viewModelScope.launch {
            runCatching {
                val clean = saveProfileNow(profile)
                val uid = clean.uid
                _state.value = _state.value.copy(profile = clean, userId = uid, loading = false)
            }.onFailure { showError(it) }
        }
    }

    private suspend fun saveProfileNow(profile: FarmerProfile): FarmerProfile {
        val (authRef, firestoreRef) = backend() ?: error("Firebase is not initialized.")
        val uid = authRef.currentUser?.uid ?: error("No signed-in user.")
        val clean = profile.copy(uid = uid)
        val payload = mapOf(
            "uid" to clean.uid,
            "name" to clean.name,
            "language" to clean.language,
            "cropType" to clean.cropType,
            "soilType" to clean.soilType,
            "village" to clean.village,
            "landSize" to clean.landSize,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestoreRef.collection("users").document(uid).set(payload).await()
        return clean
    }

    fun saveSoil(record: SoilRecord) {
        if (_state.value.isGuest) {
            val crop = _state.value.profile?.cropType.orEmpty()
            _state.value = _state.value.copy(
                soil = record,
                logs = listOf(
                    FarmingLog(
                        activity = "Soil health updated",
                        crop = crop,
                        date = "Now",
                        notes = "Guest mode soil entry"
                    )
                ) + _state.value.logs
            )
            return
        }
        val (authRef, firestoreRef) = backend() ?: return
        viewModelScope.launch {
            runCatching {
                val uid = authRef.currentUser?.uid ?: return@launch
                val payload = mapOf(
                    "userId" to uid,
                    "nitrogen" to record.nitrogen,
                    "phosphorus" to record.phosphorus,
                    "potassium" to record.potassium,
                    "ph" to record.ph,
                    "moisture" to record.moisture,
                    "recordedAt" to FieldValue.serverTimestamp()
                )
                firestoreRef.collection("users").document(uid)
                    .collection("soil_records")
                    .document("soil_${System.currentTimeMillis()}")
                    .set(payload)
                    .await()
                addLog("Soil health updated", _state.value.profile?.cropType.orEmpty(), "NPK and moisture values saved.")
                _state.value = _state.value.copy(soil = record)
            }.onFailure { showError(it) }
        }
    }

    fun addLog(activity: String, crop: String, notes: String, yieldEstimation: Double? = null) {
        if (_state.value.isGuest) {
            _state.value = _state.value.copy(
                logs = listOf(
                    FarmingLog(
                        activity = activity,
                        crop = crop,
                        date = "Now",
                        notes = notes,
                        yieldEstimation = yieldEstimation
                    )
                ) + _state.value.logs
            )
            return
        }
        val (authRef, firestoreRef) = backend() ?: return
        viewModelScope.launch {
            runCatching {
                val uid = authRef.currentUser?.uid ?: return@launch
                val id = "log_${System.currentTimeMillis()}"
                val payload = mapOf(
                    "userId" to uid,
                    "activity" to activity,
                    "crop" to crop,
                    "date" to FieldValue.serverTimestamp(),
                    "notes" to notes,
                    "yieldEstimation" to yieldEstimation
                )
                firestoreRef.collection("users").document(uid)
                    .collection("farming_logs")
                    .document(id)
                    .set(payload)
                    .await()
                loadLogs(uid)
            }.onFailure { showError(it) }
        }
    }

    fun signOut() {
        auth?.signOut()
        _state.value = UiState(loading = false)
    }

    private fun loadUser(uid: String) {
        val (_, firestoreRef) = backend() ?: return
        viewModelScope.launch {
            runCatching {
                _state.value = _state.value.copy(loading = true, userId = uid, error = null)
                val profileDoc = firestoreRef.collection("users").document(uid).get().await()
                val profile = if (profileDoc.exists()) {
                    FarmerProfile(
                        uid = uid,
                        name = profileDoc.getString("name").orEmpty(),
                        language = profileDoc.getString("language") ?: "en",
                        cropType = profileDoc.getString("cropType") ?: "ragi",
                        soilType = profileDoc.getString("soilType") ?: "red",
                        village = profileDoc.getString("village").orEmpty(),
                        landSize = profileDoc.getDouble("landSize") ?: 0.0
                    )
                } else {
                    null
                }
                val soil = loadLatestSoil(uid)
                val logs = loadLogsInternal(uid)
                _state.value = _state.value.copy(
                    loading = false,
                    userId = uid,
                    profile = profile,
                    soil = soil,
                    logs = logs
                )
            }.onFailure { showError(it) }
        }
    }

    private suspend fun loadLatestSoil(uid: String): SoilRecord {
        val (_, firestoreRef) = backend() ?: return SoilRecord()
        val snap = firestoreRef.collection("users").document(uid)
            .collection("soil_records")
            .orderBy("recordedAt", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .await()
        val doc = snap.documents.firstOrNull() ?: return SoilRecord()
        return SoilRecord(
            nitrogen = doc.getDouble("nitrogen") ?: 20.0,
            phosphorus = doc.getDouble("phosphorus") ?: 30.0,
            potassium = doc.getDouble("potassium") ?: 40.0,
            ph = doc.getDouble("ph") ?: 6.5,
            moisture = doc.getDouble("moisture") ?: 45.0
        )
    }

    private fun loadLogs(uid: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(logs = loadLogsInternal(uid))
        }
    }

    private suspend fun loadLogsInternal(uid: String): List<FarmingLog> {
        val (_, firestoreRef) = backend() ?: return emptyList()
        val snap = firestoreRef.collection("users").document(uid)
            .collection("farming_logs")
            .orderBy("date", Query.Direction.DESCENDING)
            .limit(20)
            .get()
            .await()
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return snap.documents.map { doc ->
            FarmingLog(
                activity = doc.getString("activity").orEmpty(),
                crop = doc.getString("crop").orEmpty(),
                date = doc.getTimestamp("date")?.toDate()?.let(fmt::format) ?: fmt.format(Date()),
                notes = doc.getString("notes").orEmpty(),
                yieldEstimation = doc.getDouble("yieldEstimation")
            )
        }
    }

    private fun showError(error: Throwable) {
        _state.value = _state.value.copy(
            loading = false,
            error = error.message ?: "Something went wrong."
        )
    }
}

@Composable
fun RaithaApp(viewModel: RaithaViewModel) {
    val state by viewModel.state.collectAsState()
    when {
        state.loading -> LoadingScreen()
        state.userId == null -> LoginScreen(state.error, viewModel::signIn, viewModel::createAccount, viewModel::continueAsGuest)
        state.profile == null -> OnboardingScreen(viewModel::saveProfile)
        else -> HomeScreen(state, viewModel)
    }
}

@Composable
fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF7FBF4)),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = Color(0xFF1B7A3A))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    error: String?,
    onSignIn: (String, String) -> Unit,
    onCreate: (String, String, String) -> Unit,
    onGuest: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var createMode by remember { mutableStateOf<Boolean?>(null) }

    Surface(color = Color(0xFFF7FBF4), modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Home, null, modifier = Modifier.size(72.dp), tint = Color(0xFF1B7A3A))
            Text("Raitha-Bharosa Hub", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Smart sowing assistant for Indian farmers", color = Color(0xFF52635A))
            Spacer(Modifier.height(28.dp))
            if (createMode == null) {
                Button(
                    onClick = { createMode = false },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A3A))
                ) {
                    Text("Sign in", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { createMode = true },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB7791F))
                ) {
                    Text("Create farmer account", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onGuest,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9F0EA), contentColor = Color(0xFF1C2B20))
                ) {
                    Text("Continue as guest", fontWeight = FontWeight.Bold)
                }
                return@Column
            }
            if (createMode == true) {
                OutlinedTextField(name, { name = it }, label = { Text("Farmer name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
            }
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                password,
                { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Color(0xFFC62828))
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (createMode == true) onCreate(email, password, name) else onSignIn(email, password)
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A3A))
            ) {
                Text(if (createMode == true) "Create account" else "Sign in", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { createMode = createMode != true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (createMode == true) "Already registered? Sign in" else "New farmer? Create account")
            }
            TextButton(onClick = { createMode = null }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Back")
            }
        }
    }
}

@Composable
fun OnboardingScreen(onSave: (FarmerProfile) -> Unit) {
    var name by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("en") }
    var crop by remember { mutableStateOf("ragi") }
    var soil by remember { mutableStateOf("red") }
    var village by remember { mutableStateOf("") }
    var land by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Set up your farm", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(village, { village = it }, label = { Text("Village") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(land, { land = it }, label = { Text("Land size in acres") }, modifier = Modifier.fillMaxWidth())
        Text("Language", fontWeight = FontWeight.Bold)
        ChoiceRow(listOf("en" to "English", "kn" to "Kannada"), language) { language = it }
        Text("Primary crop", fontWeight = FontWeight.Bold)
        ChoiceRow(cropChoices(), crop) { crop = it }
        Text("Soil type", fontWeight = FontWeight.Bold)
        ChoiceRow(soilChoices(), soil) { soil = it }
        Button(
            onClick = {
                onSave(
                    FarmerProfile(
                        name = name.ifBlank { "Farmer" },
                        language = language,
                        cropType = crop,
                        soilType = soil,
                        village = village,
                        landSize = land.toDoubleOrNull() ?: 0.0
                    )
                )
            },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(58.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A3A))
        ) {
            Text("Start farming", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun HomeScreen(state: UiState, viewModel: RaithaViewModel) {
    var tab by remember { mutableStateOf(AppTab.Dashboard) }
    val lang = state.profile!!.language
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                AppTab.entries.forEach {
                    NavigationBarItem(
                        selected = tab == it,
                        onClick = { tab = it },
                        icon = { Icon(it.icon, null) },
                        label = { Text(tabLabel(it, lang)) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFF7FBF4))
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Header(state.profile!!)
            Spacer(Modifier.height(16.dp))
            when (tab) {
                AppTab.Dashboard -> DashboardScreen(state)
                AppTab.Input -> InputScreen(state.soil, lang, viewModel::saveSoil)
                AppTab.Calendar -> CalendarScreen(state)
                AppTab.History -> HistoryScreen(state, viewModel::addLog)
                AppTab.Profile -> ProfileScreen(state.profile, viewModel::saveProfile, viewModel::signOut)
            }
        }
    }
}

@Composable
fun Header(profile: FarmerProfile) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.size(48.dp).background(Color(0xFFE0F2E7), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Home, null, tint = Color(0xFF1B7A3A))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("${t(profile.language, "greeting")}, ${profile.name}", fontWeight = FontWeight.Bold)
            Text("${cropLabel(profile.cropType, profile.language)} • ${soilLabel(profile.soilType, profile.language)}", color = Color(0xFF52635A))
        }
    }
}

@Composable
fun DashboardScreen(state: UiState) {
    val lang = state.profile!!.language
    val score = sowingIndex(state.soil, state.weather, state.profile!!.cropType)
    val go = score >= 70
    val status = if (go) t(lang, "goStatus") else t(lang, "waitStatus")
    val statusColor = if (go) Color(0xFF1B7A3A) else Color(0xFFC62828)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(t(lang, "sowingIndex"), color = Color(0xFF52635A), fontWeight = FontWeight.Bold)
                Gauge(score, statusColor)
                Text(status, color = statusColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(todayAdvice(score, state.weather, lang), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(t(lang, "temp"), "${state.weather.temperature}°C", Icons.Default.Info, Modifier.weight(1f))
            MetricCard(t(lang, "moisture"), "${state.soil.moisture.roundToInt()}%", Icons.Default.Check, Modifier.weight(1f))
        }
        MetricCard(t(lang, "cropVelocity"), cropVelocity(score, lang), Icons.Default.Check, Modifier.fillMaxWidth())
    }
}

@Composable
fun Gauge(score: Int, color: Color) {
    Box(modifier = Modifier.size(180.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(160.dp)) {
            drawArc(
                color = Color(0xFFE7ECE8),
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                style = Stroke(18.dp.toPx(), cap = StrokeCap.Round),
                size = Size(size.width, size.height),
                topLeft = Offset.Zero
            )
            drawArc(
                color = color,
                startAngle = 150f,
                sweepAngle = 240f * score / 100f,
                useCenter = false,
                style = Stroke(18.dp.toPx(), cap = StrokeCap.Round),
                size = Size(size.width, size.height),
                topLeft = Offset.Zero
            )
        }
        Text("$score%", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MetricCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Color(0xFF1B7A3A), modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = Color(0xFF52635A))
                Text(value, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun InputScreen(current: SoilRecord, lang: String, onSave: (SoilRecord) -> Unit) {
    var n by remember { mutableFloatStateOf(current.nitrogen.toFloat()) }
    var p by remember { mutableFloatStateOf(current.phosphorus.toFloat()) }
    var k by remember { mutableFloatStateOf(current.potassium.toFloat()) }
    var ph by remember { mutableFloatStateOf(current.ph.toFloat()) }
    var moisture by remember { mutableFloatStateOf(current.moisture.toFloat()) }
    LaunchedEffect(current) {
        n = current.nitrogen.toFloat()
        p = current.phosphorus.toFloat()
        k = current.potassium.toFloat()
        ph = current.ph.toFloat()
        moisture = current.moisture.toFloat()
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(t(lang, "inputCenter"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        SoilSlider(t(lang, "nitrogen"), n, 0f..100f) { n = it }
        SoilSlider(t(lang, "phosphorus"), p, 0f..100f) { p = it }
        SoilSlider(t(lang, "potassium"), k, 0f..100f) { k = it }
        SoilSlider(t(lang, "soilPh"), ph, 0f..14f) { ph = it }
        SoilSlider(t(lang, "fieldMoisture"), moisture, 0f..100f) { moisture = it }
        Button(
            onClick = { onSave(SoilRecord(n.toDouble(), p.toDouble(), k.toDouble(), ph.toDouble(), moisture.toDouble())) },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A3A))
        ) {
            Text(t(lang, "saveSoil"), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SoilSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, fontWeight = FontWeight.Bold)
                Text(if (label == "Soil pH") "%.1f".format(value) else value.roundToInt().toString())
            }
            Slider(value = value, onValueChange = onChange, valueRange = range)
        }
    }
}

@Composable
fun CalendarScreen(state: UiState) {
    val lang = state.profile!!.language
    val score = sowingIndex(state.soil, state.weather, state.profile!!.cropType)
    val items = listOf(
        t(lang, "today") to todayAdvice(score, state.weather, lang),
        t(lang, "tomorrow") to if (score >= 70) t(lang, "calTomorrowGo") else t(lang, "calTomorrowWait"),
        t(lang, "day3") to t(lang, "calDay3"),
        t(lang, "day4") to t(lang, "calDay4"),
        t(lang, "day5") to t(lang, "calDay5"),
        t(lang, "day6") to t(lang, "calDay6"),
        t(lang, "day7") to t(lang, "calDay7")
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(t(lang, "krishiCalendar"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        items.forEachIndexed { index, item ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, null, tint = if (index == 2) Color(0xFFC62828) else Color(0xFF1B7A3A))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(item.first, fontWeight = FontWeight.Bold)
                        Text(item.second, color = Color(0xFF52635A))
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(state: UiState, onAdd: (String, String, String, Double?) -> Unit) {
    val lang = state.profile!!.language
    var activity by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(t(lang, "seasonHistory"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(activity, { activity = it }, label = { Text(t(lang, "activity")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text(t(lang, "notes")) }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onAdd(activity, state.profile!!.cropType, notes, null)
                        activity = ""
                        notes = ""
                    },
                    enabled = activity.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A3A))
                ) {
                    Text(t(lang, "addHistory"))
                }
            }
        }
        state.logs.forEach {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(it.activity, fontWeight = FontWeight.Bold)
                    Text("${cropLabel(it.crop, lang)} • ${it.date}", color = Color(0xFF52635A))
                    if (it.notes.isNotBlank()) Text(it.notes)
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(profile: FarmerProfile, onSave: (FarmerProfile) -> Unit, onSignOut: () -> Unit) {
    var edited by remember(profile) { mutableStateOf(profile) }
    val lang = edited.language
    val isGuest = profile.uid == "guest"
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(Icons.Default.AccountCircle, null, tint = Color(0xFF1B7A3A), modifier = Modifier.align(Alignment.CenterHorizontally).size(80.dp))
        if (isGuest) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7E6)), shape = RoundedCornerShape(18.dp)) {
                Text(
                    t(lang, "guestWarning"),
                    modifier = Modifier.padding(16.dp),
                    color = Color(0xFF7A4B00),
                    fontWeight = FontWeight.Bold
                )
            }
        }
        OutlinedTextField(edited.name, { edited = edited.copy(name = it) }, label = { Text(t(lang, "name")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(edited.village, { edited = edited.copy(village = it) }, label = { Text(t(lang, "village")) }, modifier = Modifier.fillMaxWidth())
        Text(t(lang, "language"), fontWeight = FontWeight.Bold)
        ChoiceRow(listOf("en" to "English", "kn" to "ಕನ್ನಡ"), edited.language) { edited = edited.copy(language = it) }
        Text(t(lang, "crop"), fontWeight = FontWeight.Bold)
        ChoiceRow(cropChoices(lang), edited.cropType) { edited = edited.copy(cropType = it) }
        Text(t(lang, "soil"), fontWeight = FontWeight.Bold)
        ChoiceRow(soilChoices(lang), edited.soilType) { edited = edited.copy(soilType = it) }
        Button(
            onClick = { onSave(edited) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A3A))
        ) {
            Text(t(lang, "updateAccount"))
        }
        TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (isGuest) t(lang, "exitGuest") else t(lang, "signOut"), color = Color(0xFFC62828))
        }
    }
}

@Composable
fun ChoiceRow(items: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (key, label) ->
                    Button(
                        onClick = { onSelect(key) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected == key) Color(0xFF1B7A3A) else Color(0xFFE9F0EA),
                            contentColor = if (selected == key) Color.White else Color(0xFF1C2B20)
                        )
                    ) {
                        Text(label, textAlign = TextAlign.Center)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

enum class AppTab(val label: String, val icon: ImageVector) {
    Dashboard("Home", Icons.Default.Home),
    Input("Input", Icons.Default.Edit),
    Calendar("Plan", Icons.Default.DateRange),
    History("History", Icons.Default.List),
    Profile("Profile", Icons.Default.AccountCircle)
}

fun tabLabel(tab: AppTab, lang: String): String = when (tab) {
    AppTab.Dashboard -> t(lang, "home")
    AppTab.Input -> t(lang, "input")
    AppTab.Calendar -> t(lang, "plan")
    AppTab.History -> t(lang, "history")
    AppTab.Profile -> t(lang, "profile")
}

fun sowingIndex(soil: SoilRecord, weather: WeatherSnapshot, crop: String): Int {
    val idealMoisture = when (crop) {
        "paddy" -> 70.0
        "sugarcane" -> 62.0
        "ragi" -> 48.0
        else -> 52.0
    }
    val moistureScore = 100 - kotlin.math.abs(soil.moisture - idealMoisture) * 2
    val tempScore = 100 - kotlin.math.abs(weather.temperature - 28) * 4
    val phScore = 100 - kotlin.math.abs(soil.ph - 6.5) * 18
    val nutrientScore = ((soil.nitrogen + soil.phosphorus + soil.potassium) / 3.0).coerceAtMost(100.0)
    val rainPenalty = if (weather.rainChance > 70) 25 else 0
    return (moistureScore * 0.35 + tempScore * 0.25 + phScore * 0.20 + nutrientScore * 0.20 - rainPenalty)
        .roundToInt()
        .coerceIn(0, 100)
}

fun todayAdvice(score: Int, weather: WeatherSnapshot, lang: String = "en"): String {
    if (weather.rainChance > 70) return t(lang, "adviceRain")
    return when {
        score >= 80 -> t(lang, "adviceGreat")
        score >= 70 -> t(lang, "adviceGood")
        score >= 45 -> t(lang, "adviceImprove")
        else -> t(lang, "adviceWait")
    }
}

fun cropVelocity(score: Int, lang: String = "en"): String = when {
    score >= 80 -> t(lang, "velocityFast")
    score >= 60 -> t(lang, "velocityStable")
    else -> t(lang, "velocitySlow")
}

fun cropChoices(lang: String = "en") = listOf(
    "paddy" to t(lang, "cropPaddy"),
    "sugarcane" to t(lang, "cropSugarcane"),
    "ragi" to t(lang, "cropRagi"),
    "maize" to t(lang, "cropMaize"),
    "wheat" to t(lang, "cropWheat"),
    "tomato" to t(lang, "cropTomato")
)

fun soilChoices(lang: String = "en") = listOf(
    "clay" to t(lang, "soilClay"),
    "sandy" to t(lang, "soilSandy"),
    "loamy" to t(lang, "soilLoamy"),
    "black" to t(lang, "soilBlack"),
    "red" to t(lang, "soilRed")
)

fun cropLabel(value: String, lang: String = "en") = cropChoices(lang).firstOrNull { it.first == value }?.second ?: value
fun soilLabel(value: String, lang: String = "en") = soilChoices(lang).firstOrNull { it.first == value }?.second ?: value

fun t(lang: String, key: String): String {
    val kn = lang == "kn"
    return when (key) {
        "greeting" -> if (kn) "ನಮಸ್ಕಾರ" else "Namaskara"
        "home" -> if (kn) "ಮುಖಪುಟ" else "Home"
        "input" -> if (kn) "ಇನ್‌ಪುಟ್" else "Input"
        "plan" -> if (kn) "ಯೋಜನೆ" else "Plan"
        "history" -> if (kn) "ಇತಿಹಾಸ" else "History"
        "profile" -> if (kn) "ಪ್ರೊಫೈಲ್" else "Profile"
        "sowingIndex" -> if (kn) "ಬಿತ್ತನೆ ಸೂಚ್ಯಂಕ" else "Sowing Index"
        "goStatus" -> if (kn) "ಮುಂದುವರಿಸಿ: 48 ಗಂಟೆಗಳ ಉತ್ತಮ ಬಿತ್ತನೆ ಅವಧಿ" else "GO: optimal 48-hour sowing window"
        "waitStatus" -> if (kn) "ಕಾಯಿರಿ: ಪರಿಸ್ಥಿತಿಯನ್ನು ಸುಧಾರಿಸಿ" else "WAIT: conditions need attention"
        "temp" -> if (kn) "ತಾಪಮಾನ" else "Temp"
        "moisture" -> if (kn) "ತೇವಾಂಶ" else "Moisture"
        "cropVelocity" -> if (kn) "ಬೆಳೆ ಆರೋಗ್ಯ ವೇಗ" else "Crop Health Velocity"
        "inputCenter" -> if (kn) "ಇನ್‌ಪುಟ್ ಕೇಂದ್ರ" else "Input Center"
        "nitrogen" -> if (kn) "ನೈಟ್ರೋಜನ್" else "Nitrogen"
        "phosphorus" -> if (kn) "ಫಾಸ್ಫರಸ್" else "Phosphorus"
        "potassium" -> if (kn) "ಪೊಟಾಷಿಯಂ" else "Potassium"
        "soilPh" -> if (kn) "ಮಣ್ಣಿನ pH" else "Soil pH"
        "fieldMoisture" -> if (kn) "ಕ್ಷೇತ್ರದ ತೇವಾಂಶ" else "Field moisture"
        "saveSoil" -> if (kn) "ಮಣ್ಣಿನ ಫಲಿತಾಂಶ ಉಳಿಸಿ" else "Save soil result"
        "krishiCalendar" -> if (kn) "7 ದಿನಗಳ ಕೃಷಿ ಕ್ಯಾಲೆಂಡರ್" else "7-day Krishi Calendar"
        "today" -> if (kn) "ಇಂದು" else "Today"
        "tomorrow" -> if (kn) "ನಾಳೆ" else "Tomorrow"
        "day3" -> if (kn) "3ನೇ ದಿನ" else "Day 3"
        "day4" -> if (kn) "4ನೇ ದಿನ" else "Day 4"
        "day5" -> if (kn) "5ನೇ ದಿನ" else "Day 5"
        "day6" -> if (kn) "6ನೇ ದಿನ" else "Day 6"
        "day7" -> if (kn) "7ನೇ ದಿನ" else "Day 7"
        "calTomorrowGo" -> if (kn) "ಬೆಳಿಗ್ಗೆ ಬೇಗ ಬಿತ್ತನೆ ಮಾಡಿ ಮತ್ತು ತೇವಾಂಶ ಪರಿಶೀಲಿಸಿ." else "Sow early morning and monitor field moisture."
        "calTomorrowWait" -> if (kn) "ಬಿತ್ತನೆ ತಡಮಾಡಿ; ಮಣ್ಣಿನ ತೇವಾಂಶ ಮತ್ತೆ ಪರಿಶೀಲಿಸಿ." else "Delay sowing; recheck soil moisture."
        "calDay3" -> if (kn) "ಮಳೆ ಅಪಾಯ. ಗೊಬ್ಬರ ಹಾಕುವುದನ್ನು ಕನಿಷ್ಠ 24 ಗಂಟೆಗಳ ಮುಂಚೆ ಮುಗಿಸಿ." else "Storm risk. Finish fertilization at least 24 hours before rain."
        "calDay4" -> if (kn) "ನೀರು ನಿಲ್ಲುವುದು ಮತ್ತು ಬೀಜದ ಹಾಸಿಗೆ ಗಟ್ಟಿತನ ಪರಿಶೀಲಿಸಿ." else "Inspect waterlogging and seed-bed firmness."
        "calDay5" -> if (kn) "ಮೇಲ್ಮಣ್ಣು ಒಣಗಿದ್ದರೆ ಸಣ್ಣ ನೀರಾವರಿ ಮಾಡಿ." else "Apply light irrigation if top soil is dry."
        "calDay6" -> if (kn) "ಎಲೆಯ ಬಣ್ಣ ಮತ್ತು ಕೀಟ ಲಕ್ಷಣಗಳನ್ನು ಪರಿಶೀಲಿಸಿ." else "Check leaf color and pest signs."
        "calDay7" -> if (kn) "ಚಟುವಟಿಕೆ ಮತ್ತು ನಿರೀಕ್ಷಿತ ಇಳುವರಿ ಟಿಪ್ಪಣಿ ದಾಖಲಿಸಿ." else "Record activity and expected yield notes."
        "seasonHistory" -> if (kn) "ಋತು ಇತಿಹಾಸ" else "Season History"
        "activity" -> if (kn) "ಚಟುವಟಿಕೆ" else "Activity"
        "notes" -> if (kn) "ಟಿಪ್ಪಣಿ ಅಥವಾ ಇಳುವರಿ ಹೋಲಿಕೆ" else "Notes or yield comparison"
        "addHistory" -> if (kn) "ಇತಿಹಾಸ ಸೇರಿಸಿ" else "Add history"
        "guestWarning" -> if (kn) "ಅತಿಥಿ ಮೋಡ್: ಬದಲಾವಣೆಗಳು ಈ ಸೆಷನ್‌ಗೆ ಮಾತ್ರ ಉಳಿಯುತ್ತವೆ." else "Guest mode: changes are stored only for this session."
        "name" -> if (kn) "ಹೆಸರು" else "Name"
        "village" -> if (kn) "ಗ್ರಾಮ" else "Village"
        "language" -> if (kn) "ಭಾಷೆ" else "Language"
        "crop" -> if (kn) "ಬೆಳೆ" else "Crop"
        "soil" -> if (kn) "ಮಣ್ಣು" else "Soil"
        "updateAccount" -> if (kn) "ಖಾತೆ ನವೀಕರಿಸಿ" else "Update account"
        "exitGuest" -> if (kn) "ಅತಿಥಿ ಮೋಡ್‌ನಿಂದ ಹೊರಬನ್ನಿ" else "Exit guest mode"
        "signOut" -> if (kn) "ಸೈನ್ ಔಟ್" else "Sign out"
        "adviceRain" -> if (kn) "ಭಾರಿ ಮಳೆ ಅಪಾಯ. ಕಾಯಿರಿ ಮತ್ತು ಬೀಜಗಳನ್ನು ತೊಳೆಯದಂತೆ ರಕ್ಷಿಸಿ." else "Heavy rain risk. Wait and protect seeds from wash-off."
        "adviceGreat" -> if (kn) "ಮುಂದಿನ 48 ಗಂಟೆಗಳೊಳಗೆ ಬಿತ್ತನೆ ಮಾಡಿ. ಪರಿಸ್ಥಿತಿ ತುಂಬಾ ಅನುಕೂಲಕರವಾಗಿದೆ." else "Sow within the next 48 hours. Conditions are highly favorable."
        "adviceGood" -> if (kn) "ಉತ್ತಮ ಬಿತ್ತನೆ ಅವಧಿ. ಇಂದು ಬೀಜ ತಯಾರಿ ಮುಗಿಸಿ." else "Good sowing window. Finish seed preparation today."
        "adviceImprove" -> if (kn) "ಬಿತ್ತನೆಗೂ ಮೊದಲು ತೇವಾಂಶ ಅಥವಾ ಪೋಷಕಾಂಶ ಸುಧಾರಿಸಿ." else "Improve moisture or nutrients before sowing."
        "adviceWait" -> if (kn) "ಕಾಯಿರಿ. ಪ್ರಸ್ತುತ ಮಣ್ಣು ಮತ್ತು ಹವಾಮಾನ ಪರಿಸ್ಥಿತಿ ಅಪಾಯಕಾರಿ." else "Wait. Current soil and weather conditions are risky."
        "velocityFast" -> if (kn) "ವೇಗವಾಗಿ: ಮೊಳಕೆ ಸಾಧ್ಯತೆ ಉತ್ತಮ" else "Fast: strong germination potential"
        "velocityStable" -> if (kn) "ಸ್ಥಿರ: ಮಳೆ ಮತ್ತು ತೇವಾಂಶ ಗಮನಿಸಿ" else "Stable: watch rainfall and moisture"
        "velocitySlow" -> if (kn) "ನಿಧಾನ: ಮೊದಲು ಕ್ಷೇತ್ರದ ಪರಿಸ್ಥಿತಿ ಸುಧಾರಿಸಿ" else "Slow: improve field conditions first"
        "cropPaddy" -> if (kn) "ಭತ್ತ" else "Paddy"
        "cropSugarcane" -> if (kn) "ಕಬ್ಬು" else "Sugarcane"
        "cropRagi" -> if (kn) "ರಾಗಿ" else "Ragi"
        "cropMaize" -> if (kn) "ಮೆಕ್ಕೆಜೋಳ" else "Maize"
        "cropWheat" -> if (kn) "ಗೋಧಿ" else "Wheat"
        "cropTomato" -> if (kn) "ಟೊಮ್ಯಾಟೊ" else "Tomato"
        "soilClay" -> if (kn) "ಜಿಗುಟು ಮಣ್ಣು" else "Clay"
        "soilSandy" -> if (kn) "ಮರಳು ಮಣ್ಣು" else "Sandy"
        "soilLoamy" -> if (kn) "ಗೋಡು ಮಣ್ಣು" else "Loamy"
        "soilBlack" -> if (kn) "ಕಪ್ಪು ಮಣ್ಣು" else "Black"
        "soilRed" -> if (kn) "ಕೆಂಪು ಮಣ್ಣು" else "Red"
        else -> key
    }
}

@Composable
fun RaithaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = androidx.compose.material3.lightColorScheme(
            primary = Color(0xFF1B7A3A),
            onPrimary = Color.White,
            secondary = Color(0xFFB7791F),
            onSecondary = Color.White,
            background = Color(0xFFF7FBF4),
            onBackground = Color(0xFF1C2B20),
            surface = Color.White,
            onSurface = Color(0xFF1C2B20),
            error = Color(0xFFC62828),
            onError = Color.White
        ),
        content = content
    )
}
