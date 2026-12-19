package com.playereden.gridmates.crossroads

import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.playereden.crossroads.core.*
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Forest = Color(0xFF48684D)
private val Cream = Color(0xFFF7F0DE)
private val Bark = Color(0xFF80664B)
private val PlayerColors = listOf(Color(0xFFC75C49), Color(0xFF3D729F), Color(0xFF729B60), Color(0xFFB48A36))
private enum class BoardCameraMode { FOLLOW, MANUAL }
private enum class LanRole { OFFLINE, HOST, GUEST }
private enum class LabRoll { STEADY, PUSH }

private data class CrossroadsStartupSettings(
    val boardLook: CrossroadsBoardLook,
    val topDownBoardPreview: Boolean,
    val fairFinishOptIn: Boolean,
    val showBoardGestureHint: Boolean,
    val speed: PresentationSpeed,
    val sfxVolume: Float,
    val musicVolume: Float,
    val touchFeedback: Boolean,
    val trailStyle: CrossroadsTrailStyle,
    val woodlandPieces: Boolean,
    val paintedMarkers: Boolean
) {
    companion object {
        fun load(prefs: SharedPreferences) = CrossroadsStartupSettings(
            boardLook = CrossroadsBoardLook.fromStored(prefs.getString("board_look_v1", null)),
            topDownBoardPreview = BuildConfig.DEBUG && prefs.getBoolean("qa_overhead_board_v2", true),
            fairFinishOptIn = prefs.getBoolean("lab_v5_equal_round_opt_in_v1", false),
            showBoardGestureHint = !prefs.getBoolean("board_gesture_hint_seen_v1", false),
            speed = runCatching { PresentationSpeed.valueOf(prefs.getString("match_pace_v1", "COZY") ?: "COZY") }.getOrDefault(PresentationSpeed.COZY),
            sfxVolume = prefs.getFloat("audio_sfx_v1", .7f).coerceIn(0f, 1f),
            musicVolume = prefs.getFloat("audio_music_v1", .35f).coerceIn(0f, 1f),
            touchFeedback = prefs.getBoolean("feel_touch_feedback_v1", true),
            trailStyle = runCatching { CrossroadsTrailStyle.valueOf(prefs.getString("qa_trail_style_v2", "ARTWORK") ?: "ARTWORK") }.getOrDefault(CrossroadsTrailStyle.ARTWORK),
            woodlandPieces = prefs.getBoolean("qa_woodland_pieces_v1", true),
            paintedMarkers = prefs.getBoolean("qa_painted_markers_v1", true)
        )
    }
}

private data class CrossroadsStartupData(
    val classic: BoardDefinition,
    val quick: BoardDefinition,
    val long: BoardDefinition,
    val catalogue: EventCatalogue,
    val regional: BoardDefinition?,
    val convergence: BoardDefinition?,
    val knownBoards: Map<String, BoardDefinition>,
    val prefs: SharedPreferences,
    val recoveryStore: MatchRecoveryStore,
    val initialRecovery: MatchRecoveryStore.LoadResult,
    val completed: Int,
    val wins: Int,
    val settings: CrossroadsStartupSettings
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars = true
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Forest, onPrimary = Color.White,
                    primaryContainer = Color(0xFFE2EAD9), onPrimaryContainer = Forest,
                    secondary = Bark, onSecondary = Color.White,
                    secondaryContainer = Color(0xFFECE3CE), onSecondaryContainer = Bark,
                    tertiary = Color(0xFFAD8946), onTertiary = Color.White,
                    background = Cream, onBackground = Color(0xFF302E28),
                    surface = Cream, onSurface = Color(0xFF302E28),
                    surfaceVariant = Color(0xFFECE3CE), onSurfaceVariant = Bark,
                    outline = Color(0xFF978B76), outlineVariant = Color(0xFFD8CCB3)
                )
            ) {
                StartupBranding(showInitially = savedInstanceState == null, lifecycle = lifecycle) { brandingFinished ->
                    val initialization by produceState<Result<CrossroadsStartupData>?>(null) {
                        value = withContext(Dispatchers.IO) {
                            runCatching {
                                val classicBoard = GameData.board(assets.open("boards/woodland_woven_trail.json").bufferedReader().use { it.readText() })
                                val quickBoard = GameData.board(assets.open("boards/woodland_brookside_quick.json").bufferedReader().use { it.readText() })
                                val longBoard = GameData.board(assets.open("boards/woodland_cedarwood_long.json").bufferedReader().use { it.readText() })
                                val regionalBoard = if (BuildConfig.DEBUG) GameData.board(assets.open("woodland_woven_regional_v05.json").bufferedReader().use { it.readText() }) else null
                                val convergenceBoard = if (BuildConfig.DEBUG) GameData.board(assets.open("woodland_woven_convergence_v02.json").bufferedReader().use { it.readText() }) else null
                                val catalogue = GameData.events(assets.open("events/woven_events_v02.json").bufferedReader().use { it.readText() })
                                require(listOf(classicBoard.id, quickBoard.id, longBoard.id).distinct().size == 3)
                                val knownBoards = run {
                                val original = listOfNotNull(classicBoard, quickBoard, longBoard, regionalBoard)
                                (if (!BuildConfig.DEBUG) original else original + original.map(DecisionLab::variant) +
                                    original.map(DecisionLab::variantV2) +
                                    original.map(DecisionLab::variantV3) +
                                    original.map(DecisionLab::variantV4) +
                                    original.map(DecisionLab::variantV5) + listOfNotNull(convergenceBoard, convergenceBoard?.let(DecisionLab::variantV5))).associateBy { it.id }
                                }
                                val prefs = getSharedPreferences("crossroads_qa_profile_v1", 0)
                                val recoveryStore = MatchRecoveryStore(prefs, classicBoard, catalogue, knownBoards)
                                val initialRecovery = recoveryStore.load()
                                CrossroadsStartupData(classicBoard, quickBoard, longBoard, catalogue, regionalBoard,
                                    convergenceBoard, knownBoards, prefs, recoveryStore, initialRecovery,
                                    prefs.getInt("completed", 0), prefs.getInt("wins", 0),
                                    CrossroadsStartupSettings.load(prefs))
                            }
                        }
                    }
                    val result = initialization
                    val data = result?.getOrNull()
                    when {
                        data != null -> {
                            var rootReady by remember(data) { mutableStateOf(false) }
                            Box(Modifier.fillMaxSize().onSizeChanged { size ->
                                rootReady = size.width > 0 && size.height > 0
                            }) {
                                CrossroadsApp(data.classic, data.quick, data.long, data.catalogue,
                                    data.regional, data.convergence, brandingFinished && rootReady, data)
                            }
                        }
                        else -> Box(Modifier.fillMaxSize().background(Cream).padding(24.dp),
                            contentAlignment = Alignment.Center) {
                            if (brandingFinished) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (result == null) {
                                        CircularProgressIndicator()
                                        Text("Preparing your journey…")
                                    } else {
                                        Text("Crossroads couldn't prepare your journey.", style = MaterialTheme.typography.titleMedium)
                                        Text("Your saved progress has not been changed. Close and reopen the game to try again.")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CrossroadsApp(
    classicBoard: BoardDefinition,
    quickBoard: BoardDefinition,
    longBoard: BoardDefinition,
    catalogue: EventCatalogue,
    regionalBoard: BoardDefinition? = null,
    convergenceBoard: BoardDefinition? = null,
    startupInteractive: Boolean,
    startup: CrossroadsStartupData
) {
    val knownBoards = startup.knownBoards
    val context = LocalContext.current
    // Crossroads runs inside its own ComponentActivity. Explicitly observe the
    // Activity lifecycle so no AI move happens while the app is paused.
    val lifecycle = (context as ComponentActivity).lifecycle
    var lifecycleResumed by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> lifecycleResumed = true
                Lifecycle.Event.ON_PAUSE -> lifecycleResumed = false
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        lifecycleResumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        onDispose { lifecycle.removeObserver(observer) }
    }
    // No autonomous turn or audio activation beneath branding or before layout.
    val appInForeground = lifecycleResumed && startupInteractive
    // Preserve this long-standing preference filename for QA install-over updates.
    // Changing it would strand existing local wins and match checkpoints.
    val prefs = startup.prefs
    // Stored separately from checkpoint state. Changing a board's appearance
    // must never modify its route graph, seed, replay or old save compatibility.
    var boardLook by remember {
        mutableStateOf(
            startup.settings.boardLook
        )
    }
    // VISUAL-84: QA-only A/B art perspective. An overhead board should be
    // judged next to the existing storybook landscapes before any replacement.
    // This is a local appearance preference, never a save or LAN rule.
    var topDownBoardPreview by remember {
        mutableStateOf(startup.settings.topDownBoardPreview)
    }
    val recoveryStore = startup.recoveryStore
    // A restarted Activity gets its entire authoritative match from the saved
    // seed + accepted actions; incompatible/corrupt saves never half-restore.
    val initialRecovery = startup.initialRecovery
    var matches by remember { mutableIntStateOf(startup.completed) }
    var wins by remember { mutableIntStateOf(startup.wins) }
    var session by remember { mutableStateOf(initialRecovery.match?.game) }
    // The course is player-selected for a new offline race, but an existing
    // checkpoint always determines its own original board.
    var selectedCourseId by remember {
        mutableStateOf(
            DecisionLab.baseId(initialRecovery.match?.game?.board?.id ?: classicBoard.id)
        )
    }
    var playtestRules by remember {
        mutableStateOf(BuildConfig.DEBUG && (initialRecovery.match?.game?.playtestRules ?: false))
    }
    // Only users who explicitly choose Fair Finish start Lab v5.
    // Existing saved Lab v4/v5 games always restore their own version.
    var fairFinishExperiment by remember {
        mutableStateOf(
            BuildConfig.DEBUG && (initialRecovery.match?.game?.board?.id?.endsWith(DecisionLab.V5_SUFFIX) == true ||
                startup.settings.fairFinishOptIn)
        )
    }
    var activeMatchId by remember { mutableStateOf(initialRecovery.match?.matchId ?: "") }
    var matchStartedAtEpochMillis by remember {
        mutableLongStateOf(initialRecovery.match?.startedAtEpochMillis ?: 0L)
    }
    var startedFromCheckpoint by remember {
        mutableStateOf(initialRecovery.match != null)
    }
    var recoveryWarning by remember {
        mutableStateOf(
            if (initialRecovery.invalidSavedMatch)
                "The previous journey couldn't be restored. Starting a new one will replace that save."
            else null
        )
    }
    var transferMessage by remember { mutableStateOf<String?>(null) }
    var importPending by remember { mutableStateOf<VerifiedCrossroadsProgress?>(null) }
    val transferScope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            transferScope.launch {
                val outcome = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = recoveryStore.exportProgress()
                        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
                            it.write(payload)
                        } ?: error("Could not write to the chosen document")
                    }
                }
                transferMessage = if (outcome.isSuccess) {
                    "Backup exported. Keep the JSON file somewhere private until you restore it."
                } else {
                    "Backup could not be exported: ${outcome.exceptionOrNull()?.message ?: "Storage error"}"
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            transferScope.launch {
                val outcome = withContext(Dispatchers.IO) {
                    runCatching {
                        // Never let a hostile or accidental huge file exhaust app memory.
                        val bytes = context.contentResolver.openInputStream(uri)?.use { source ->
                            val output = ByteArrayOutputStream()
                            val chunk = ByteArray(8192)
                            while (true) {
                                val read = source.read(chunk)
                                if (read < 0) break
                                if (read == 0) continue
                                require(output.size() + read <= CrossroadsProgressCodec.MAX_DOCUMENT_BYTES) {
                                    "This backup file is too large"
                                }
                                output.write(chunk, 0, read)
                            }
                            output.toByteArray()
                        } ?: error("Could not read the chosen document")
                        recoveryStore.previewImport(String(bytes, Charsets.UTF_8))
                    }
                }
                outcome.onSuccess { importPending = it }
                    .onFailure {
                        transferMessage = "No data imported: ${it.message ?: "Invalid or incompatible backup"}"
                    }
            }
        }
    }
    var revision by remember { mutableIntStateOf(0) }
    // Nearby is independent from offline local saves. Only the host changes
    // the LAN GameSession; guests reconstruct the host's verified checkpoint.
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var lanRole by remember { mutableStateOf(LanRole.OFFLINE) }
    var lanScreen by remember { mutableStateOf(LanScreen.NONE) }
    var lanHost by remember { mutableStateOf<CrossroadsLanHost?>(null) }
    var lanGuest by remember { mutableStateOf<CrossroadsLanGuest?>(null) }
    var lanConnected by remember { mutableStateOf(false) }
    var lanSeats by remember { mutableIntStateOf(2) }
    var lanBusy by remember { mutableStateOf(false) }
    var lanMessage by remember { mutableStateOf<String?>(null) }
    var lanRooms by remember { mutableStateOf<List<NearbyCrossroads>>(emptyList()) }
    var lanPendingAction by remember { mutableStateOf(false) }
    var lanLastHost by remember { mutableStateOf("") }
    var lanLastPort by remember { mutableIntStateOf(0) }
    var lanLastCode by remember { mutableStateOf("") }
    val nearby = remember(context) {
        if (BuildConfig.DEBUG) CrossroadsNearby(context) { error ->
            mainHandler.post { lanMessage = error }
        } else null
    }
    LaunchedEffect(lanScreen, lanHost, lanRole) {
        if (!BuildConfig.DEBUG) return@LaunchedEffect
        when {
            lanRole == LanRole.HOST && lanHost != null -> lanHost?.let {
                // Keep the room advertised while the game is active so the
                // same guest can discover it again after a Wi-Fi interruption.
                nearby?.advertise(it.port, it.code.isNotEmpty())
            }
            lanScreen == LanScreen.JOIN -> nearby?.discover { lanRooms = it }
            else -> nearby?.stop()
        }
    }
    DisposableEffect(nearby) {
        onDispose {
            lanHost?.close()
            lanGuest?.close()
            nearby?.close()
        }
    }
    val game = session
    val board = game?.board ?: knownBoards.getValue(selectedCourseId)
    val state = remember(game, revision) { game?.snapshot() }
    // QA wall-clock timer intentionally continues while away from the app.
    // The start timestamp is persisted, unlike elapsedRealtime().
    var showJournal by remember(game) { mutableStateOf(false) }
    var showMatchOptions by remember(game) { mutableStateOf(false) }
    var inspectedSeat by remember(game) { mutableStateOf<Int?>(null) }
    var showGuide by remember(game) { mutableStateOf(false) }
    var showResults by remember(game) { mutableStateOf(false) }
    var resultsPresented by remember(game) { mutableStateOf(false) }
    var finishedElapsedSeconds by remember(game) { mutableLongStateOf(0L) }
    var confirmExit by remember(game) { mutableStateOf(false) }
    var inspectBoard by remember(game) { mutableStateOf(false) }
    var showBoardGestureHint by remember { mutableStateOf(startup.settings.showBoardGestureHint) }
    var rollingDie by remember(game) { mutableStateOf(false) }
    var queuedLabRoll by remember(game) { mutableStateOf<LabRoll?>(null) }
    var speed by remember {
        mutableStateOf(
            startup.settings.speed
        )
    }
    val audio = remember(context) { CrossroadsAudio(context.applicationContext) }
    var sfxVolume by remember { mutableFloatStateOf(startup.settings.sfxVolume) }
    var showAudioSettings by remember { mutableStateOf(false) }
    DisposableEffect(audio) { onDispose { audio.close() } }
    // Preparation may happen beneath branding; neither music nor effects may
    // acquire focus or become audible until presentation has finished.
    DisposableEffect(audio, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) audio.setForeground(false)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var musicVolume by remember { mutableFloatStateOf(startup.settings.musicVolume) }
    LaunchedEffect(audio, sfxVolume, musicVolume, appInForeground) {
        // Apply restored gain before the first opportunity to acquire focus.
        audio.setVolumes(sfxVolume, musicVolume)
        audio.setForeground(appInForeground)
    }
    val haptics = LocalHapticFeedback.current
    var touchFeedback by remember {
        mutableStateOf(startup.settings.touchFeedback)
    }
    if (showAudioSettings) {
        val musicState = audio.musicState
        var showTracks by remember { mutableStateOf(false) }
        var showPlaybackModes by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAudioSettings = false },
            containerColor = Cream,
            titleContentColor = Forest,
            textContentColor = Bark,
            title = { Text("Music Corner", color = Forest, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFFEAE1CA),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBCA36B)),
                        shadowElevation = 3.dp,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(musicState.track.title, color = Forest,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium)
                            Text("Tabletop Strategy · " + musicState.status,
                                color = Forest, style = MaterialTheme.typography.bodySmall)
                            TabletopPrimaryActionButton(
                                text = if (musicState.userPaused) "Resume" else "Pause",
                                onClick = { audio.setMusicPaused(!musicState.userPaused) },
                                enabled = musicState.status != "Unavailable",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TabletopUtilityButton("Previous", { audio.previousTrack() },
                                    Modifier.weight(1f))
                                TabletopUtilityButton("Next", { audio.nextTrack() },
                                    Modifier.weight(1f))
                            }
                        }
                    }
                    TabletopUtilityButton(
                        text = if (showTracks) "Hide soundtrack" else "Choose track (${TabletopSoundtrack.tracks.size})",
                        onClick = { showTracks = !showTracks }, modifier = Modifier.fillMaxWidth()
                    )
                    if (showTracks) {
                        Column(Modifier.selectableGroup()) {
                            TabletopSoundtrack.tracks.forEach { track ->
                                val selected = track.id == musicState.track.id
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .selectable(selected = selected, role = Role.RadioButton,
                                            onClick = { if (!selected) audio.selectTrack(track.id) })
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RadioButton(selected = selected, onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = Forest, unselectedColor = Bark))
                                    Text(track.title, modifier = Modifier.weight(1f), color = Forest)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Playback mode", color = Forest,
                                style = MaterialTheme.typography.labelMedium)
                            Text(musicState.mode.label, color = Bark,
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { showPlaybackModes = !showPlaybackModes },
                            modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (showPlaybackModes) "Hide" else "Change", color = Forest)
                        }
                    }
                    if (showPlaybackModes) {
                    Column(Modifier.selectableGroup()) {
                        SoundtrackMode.values().forEach { mode ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(selected = mode == musicState.mode,
                                        role = Role.RadioButton,
                                        onClick = { audio.setRotationMode(mode) })
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(selected = mode == musicState.mode, onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = Forest, unselectedColor = Bark))
                                Text(mode.label, color = Forest)
                            }
                        }
                    }
                    }
                    HorizontalDivider()
                    Text("Volume & feedback", color = Forest, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge)
                    Text("Music · ${(musicVolume * 100).toInt()}%")
                    Slider(value = musicVolume,
                        modifier = Modifier.semantics { contentDescription = "Music volume" },
                        colors = SliderDefaults.colors(thumbColor = Forest, activeTrackColor = Forest,
                            inactiveTrackColor = Color(0xFFD8C9A6)),
                        onValueChange = { value ->
                        musicVolume = value
                        prefs.edit().putFloat("audio_music_v1", value).apply()
                    })
                    Text("Sound effects · ${(sfxVolume * 100).toInt()}%")
                    Slider(value = sfxVolume,
                        modifier = Modifier.semantics { contentDescription = "Sound effects volume" },
                        colors = SliderDefaults.colors(thumbColor = Forest, activeTrackColor = Forest,
                            inactiveTrackColor = Color(0xFFD8C9A6)),
                        onValueChange = { value ->
                        sfxVolume = value
                        prefs.edit().putFloat("audio_sfx_v1", value).apply()
                    }, onValueChangeFinished = { audio.play(TabletopCue.CLICK) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Touch feedback", Modifier.weight(1f))
                        Switch(checked = touchFeedback,
                            colors = SwitchDefaults.colors(checkedThumbColor = Cream, checkedTrackColor = Forest,
                                uncheckedThumbColor = Bark, uncheckedTrackColor = Color(0xFFEAE1CA)),
                            modifier = Modifier.semantics { contentDescription = "Touch feedback" },
                            onCheckedChange = {
                            touchFeedback = it
                            prefs.edit().putBoolean("feel_touch_feedback_v1", it).apply()
                        })
                    }
                }
            },
            confirmButton = { TabletopUtilityButton("Done", { showAudioSettings = false }, Modifier.fillMaxWidth(), dark = true) }
        )
    }
    // QA-only presentation switch, independent from match state and saves.
    // Allows a same-board/same-art comparison of illustrated route treatments.
    var trailStyle by remember {
        mutableStateOf(
            startup.settings.trailStyle
        )
    }
    // QA-only art preference, never included in checkpoint or LAN protocol.
    var woodlandPieces by remember {
        mutableStateOf(startup.settings.woodlandPieces)
    }
    // Cosmetic QA-only comparison; never included in authoritative match saves.
    var paintedMarkers by remember {
        mutableStateOf(startup.settings.paintedMarkers)
    }
    var transitionDelay by remember(game) { mutableLongStateOf(0L) }
    var turnReady by remember(game) { mutableStateOf(true) }
    var cameraTrackIndex by remember(game) { mutableIntStateOf(game?.currentIndex ?: 0) }
    var routeDialogDismissed by remember(game) { mutableStateOf(true) }
    // Let players first choose directly on the board; the detail sheet is optional.
    LaunchedEffect(game, state?.revision) { routeDialogDismissed = true }
    fun persistGame(current: GameSession) {
        // Nearby QA does not convert a remote match into an offline
        // pass-the-phone recovery save or change the user's solo record.
        if (lanRole != LanRole.OFFLINE) return
        val saved = runCatching {
            recoveryStore.persist(current, activeMatchId, matchStartedAtEpochMillis)
        }.getOrDefault(false)
        if (!saved) {
            recoveryWarning = "Progress couldn't be saved on this device. Please check storage before leaving."
        } else {
            matches = prefs.getInt("completed", 0)
            wins = prefs.getInt("wins", 0)
            recoveryWarning = null
        }
    }
    fun leaveGame() {
        lanHost?.close()
        lanGuest?.close()
        nearby?.stop()
        lanHost = null
        lanGuest = null
        lanScreen = LanScreen.NONE
        lanConnected = false
        lanBusy = false
        lanPendingAction = false
        val previousRole = lanRole
        lanRole = LanRole.OFFLINE
        val cleared = if (previousRole == LanRole.OFFLINE)
            recoveryStore.discard() else true
        if (!cleared) {
            recoveryWarning = "The saved journey couldn't be cleared; it may reopen on restart."
        }
        session = null
    }
    var rollingFace by remember(game) { mutableIntStateOf(1) }
    var settledFace by remember(game) { mutableStateOf<Int?>(null) }
    val rollingTilt by animateFloatAsState(
        targetValue = if (rollingDie) {
            when (rollingFace % 4) { 0 -> -12f; 1 -> 9f; 2 -> 13f; else -> -8f }
        } else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "dice-wobble"
    )
    var recentReveal by remember(game) { mutableStateOf<EncounterNote?>(null) }
    val latestNote = state?.encounters?.lastOrNull()?.let { game?.presentedEncounter(it) ?: it }
    LaunchedEffect(game, latestNote) {
        if (latestNote != null && !(startedFromCheckpoint && revision == 0)) {
            if (appInForeground) audio.play(when (latestNote.kind) {
                "setback" -> TabletopCue.HAZARD
                "mischief" -> TabletopCue.MISCHIEF
                else -> TabletopCue.BENEFIT
            })
            recentReveal = latestNote
            // Keep encounter feedback readable without slowing the next action.
            // Capture the selected pace at reveal time, like the dice animation.
            delay(PresentationPacing.encounterRevealMillis(speed, transitionDelay))
            recentReveal = null
        }
    }
    LaunchedEffect(game, rollingDie, appInForeground) {
        if (game != null && rollingDie && appInForeground) {
            // Visual dice cycling is presentation only: the rules engine draws the
            // real die exactly once after the animation; no new RNG affects matches.
            // Capture the pace for the full animation, even if the user
            // switches Cozy/Brisk while a roll is in progress.
            val rollSpeed = speed
            audio.play(TabletopCue.ROLL)
            val previewFaces = intArrayOf(2, 5, 1, 6, 3, 4)
            repeat(rollSpeed.dieFrames) { step ->
                // These deterministic preview pips are decorative only; the
                // authoritative result is drawn once by GameSession.roll().
                rollingFace = if (game.playtestRules &&
                    queuedLabRoll == LabRoll.STEADY) 4
                    else previewFaces[step % previewFaces.size]
                delay(rollSpeed.dieFrameDelayMillis(step))
            }
            // If Android paused us just as the last decorative face finished,
            // keep rollingDie pending rather than silently losing the tap.
            // The foreground-keyed effect will replay the visual sequence on resume.
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                return@LaunchedEffect
            }
            if (game.phase == Phase.ROLL && !game.players[game.currentIndex].isBot) {
                val localSeat = if (lanRole == LanRole.GUEST) 1 else 0
                if (lanRole == LanRole.OFFLINE || (
                    lanConnected && game.currentIndex == localSeat && !lanPendingAction
                )) {
                    if (lanRole == LanRole.GUEST) {
                        runCatching {
                            lanGuest?.submit(LanAction(
                                LanActionType.ROLL, expectedMatchId = activeMatchId,
                                expectedRevision = game.revision
                            ))
                        }.onSuccess { lanPendingAction = true }
                            .onFailure { lanMessage = "Reconnect before rolling." }
                    } else {
                        val before = game.snapshot()
                        if (lanRole == LanRole.HOST) {
                            LanTurnAuthority.apply(game, 0, LanAction(LanActionType.ROLL))
                            lanHost?.publish(game.checkpoint(activeMatchId, matchStartedAtEpochMillis))
                        } else {
                            if (game.playtestRules) {
                                when (queuedLabRoll) {
                                    LabRoll.STEADY -> game.rollSteady()
                                    LabRoll.PUSH -> game.rollBold()
                                    null -> error("No tactical travel choice was selected")
                                }
                            } else game.roll() // One authoritative action after preview.
                            persistGame(game)
                        }
                        cameraTrackIndex = PresentationPacing.mover(before, game.snapshot())
                        transitionDelay = PresentationPacing.waitForMovement(before, game.snapshot(), rollSpeed)
                        turnReady = false
                        // The actual rolled face is available only after the engine action.
                        // Display it during the opening part of travel; never reroll or defer persistence.
                        settledFace = game.lastPresentedRoll
                        revision++
                    }
                }
            }
            rollingDie = false
            queuedLabRoll = null
        }
    }
    LaunchedEffect(game, settledFace, revision) {
        if (settledFace != null) {
            if (appInForeground) audio.play(TabletopCue.SETTLE)
            delay(if (speed == PresentationSpeed.COZY) 650L else 180L)
            settledFace = null
        }
    }
    val actionScroll = rememberScrollState()
    // The lower control pane changes height between roll, route choice and results.
    // Reset its position on each new action so the title/options don't open half-clipped.
    LaunchedEffect(game, state?.revision) {
        // Also resets when a die roll reaches a second fork in the same turn.
        actionScroll.scrollTo(0)
    }

    LaunchedEffect(game, revision) {
        if (game != null && state != null) {
            // Finish the visual movement even if the player opens a menu.
            // Turn readiness is independent of the optional reading surfaces.
            if (transitionDelay > 0L) delay(transitionDelay)
            cameraTrackIndex = state.playerIndex
            transitionDelay = 0L
            turnReady = true
        }
    }
    // Pausing for instructions, board overview, the journal or match options
    // should also pause the AI. Splitting this from the movement effect prevents
    // a dismissed menu from replaying the last movement delay or skipping a turn.
    val readingOrMenuOpen = showGuide || showJournal || inspectBoard ||
        confirmExit || showMatchOptions || showResults ||
        importPending != null || transferMessage != null || showAudioSettings
    LaunchedEffect(game, revision, turnReady, readingOrMenuOpen, appInForeground, lanRole, lanConnected) {
        // In nearby play only the host advances AI. Guests replay host checkpoints
        // and must never independently consume their own dice/event randomness.
        // A disconnected host also pauses bots so the returning guest misses nothing.
        if (game != null && lanRole != LanRole.GUEST &&
            (lanRole != LanRole.HOST || lanConnected) &&
            TurnFlowGate.mayAdvanceAi(state, turnReady, readingOrMenuOpen, appInForeground)
        ) {
            delay(PresentationPacing.aiDecisionDelay(game.phase, speed))
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
                lanRole == LanRole.GUEST || (lanRole == LanRole.HOST && !lanConnected)
            ) {
                return@LaunchedEffect
            }
            val before = game.snapshot()
            game.botStep()
            if (lanRole == LanRole.HOST) {
                lanHost?.publish(game.checkpoint(activeMatchId, matchStartedAtEpochMillis))
            } else {
                persistGame(game)
            }
            cameraTrackIndex = PresentationPacing.mover(before, game.snapshot())
            transitionDelay = PresentationPacing.waitForMovement(before, game.snapshot(), speed)
            turnReady = false
            if (before.phase == Phase.ROLL && lanRole == LanRole.OFFLINE) {
                settledFace = game.lastPresentedRoll
            }
            revision++
        }
    }
    // Completion stats are written once in the *same committed transaction* as
    // the final action by MatchRecoveryStore. Recomposition/recovery cannot
    // double-count a finished match.
    // Freeze elapsed time when final movement has settled: reopening the results
    // must not make the match duration continue growing.
    LaunchedEffect(game, state?.phase, turnReady) {
        if (game != null && state?.phase == Phase.FINISHED && turnReady && !resultsPresented) {
            finishedElapsedSeconds = if (lanRole == LanRole.OFFLINE) {
                recoveryStore.completedElapsedSeconds(activeMatchId, matchStartedAtEpochMillis)
            } else {
                ((System.currentTimeMillis() - matchStartedAtEpochMillis).coerceAtLeast(0L) / 1000L)
            }
            if (appInForeground && !(startedFromCheckpoint && revision == 0))
                audio.play(TabletopCue.FINISH)
            resultsPresented = true
            showResults = true
        }
    }
    fun beginOfflineRace(newGame: GameSession) {
        activeMatchId = java.util.UUID.randomUUID().toString()
        matchStartedAtEpochMillis = System.currentTimeMillis()
        startedFromCheckpoint = false
        persistGame(newGame)
        session = newGame
        revision++
    }

    fun start(seats: Int, passAndPlay: Boolean,
              opponents: Map<Int, BotOpponentConfigurationV1>, starterChoice: Int) {
        if (lanRole != LanRole.OFFLINE) leaveGame()
        val humans = if (passAndPlay) (0 until seats).toSet() else setOf(0)
        val boardId = CrossroadsExperimentalMode.boardId(
            selectedCourseId, BuildConfig.DEBUG && playtestRules, BuildConfig.DEBUG && fairFinishExperiment
        )
        val newGame = GameSession(knownBoards.getValue(boardId), catalogue, seats = seats,
            seed = java.util.Random().nextInt(), humanIndices = humans,
            botSeatPolicies = OfflineOpponentPreview.policies(BuildConfig.DEBUG, passAndPlay,
                boardId, seats, opponents),
            startingSeat = OfflineStartingSeatPreview.resolve(BuildConfig.DEBUG, passAndPlay,
                boardId, seats, starterChoice) { count -> java.util.Random().nextInt(count) })
        beginOfflineRace(newGame)
    }

    fun startLanHost(requireCode: Boolean, seats: Int) {
        if (!BuildConfig.DEBUG) return
        if (seats !in 2..4) {
            lanMessage = "Nearby games support two to four participants."
            return
        }
        if (nearby?.hasWifi() != true) {
            lanMessage = "Connect both phones to the same Wi-Fi before hosting."
            return
        }
        lanBusy = true
        lanMessage = null
        val roomGame = GameSession(
            classicBoard, catalogue, seats = seats, seed = java.util.Random().nextInt(),
            humanIndices = setOf(0, 1)
        )
        val roomId = java.util.UUID.randomUUID().toString()
        val started = System.currentTimeMillis()
        lanRole = LanRole.HOST
        lanSeats = seats
        activeMatchId = roomId
        matchStartedAtEpochMillis = started
        startedFromCheckpoint = false
        // Bind a socket off the UI thread; the host never edits state from a
        // socket worker. Every guest command is forwarded to Android's main queue.
        Thread({
            try {
                lateinit var server: CrossroadsLanHost
                server = CrossroadsLanHost(
                    initial = roomGame.checkpoint(roomId, started),
                    requiresCode = requireCode,
                    onAction = { action ->
                        mainHandler.post {
                            val currentGame = session
                            if (lanRole == LanRole.HOST && lanHost === server &&
                                lanConnected && currentGame != null
                            ) {
                                if (!appInForeground) {
                                    server.message("Host is away. Try again when they return.")
                                } else {
                                    val before = currentGame.snapshot()
                                    runCatching {
                                        LanTurnAuthority.applyRemote(
                                            currentGame, activeMatchId, 1, action
                                        )
                                    }.onSuccess {
                                        server.publish(currentGame.checkpoint(
                                            activeMatchId, matchStartedAtEpochMillis
                                        ))
                                        cameraTrackIndex = PresentationPacing.mover(
                                            before, currentGame.snapshot()
                                        )
                                        transitionDelay = PresentationPacing.waitForMovement(
                                            before, currentGame.snapshot(), speed
                                        )
                                        turnReady = false
                                        revision++
                                    }.onFailure { error ->
                                        server.message(error.message ?: "Invalid turn")
                                        // A rejected duplicate/old command must not strand the
                                        // guest's pending-action UI. Re-send authoritative state.
                                        server.publish(currentGame.checkpoint(
                                            activeMatchId, matchStartedAtEpochMillis
                                        ))
                                    }
                                }
                            }
                        }
                    },
                    onPresence = { joined, detail ->
                        mainHandler.post {
                            if (lanRole == LanRole.HOST && lanHost === server) {
                                lanConnected = joined
                                lanBusy = false
                                if (joined) {
                                    lanMessage = null
                                    lanScreen = LanScreen.NONE
                                } else {
                                    lanMessage = detail ?: "Player 2 disconnected. Rejoin to continue."
                                }
                            }
                        }
                    }
                )
                mainHandler.post {
                    if (lanRole == LanRole.HOST && activeMatchId == roomId) {
                        lanHost = server
                        session = roomGame
                        revision++
                        lanBusy = false
                        lanScreen = LanScreen.HOST_WAIT
                    } else {
                        server.close()
                    }
                }
            } catch (e: Exception) {
                mainHandler.post {
                    if (lanRole == LanRole.HOST && activeMatchId == roomId) {
                        lanBusy = false
                        lanRole = LanRole.OFFLINE
                        lanMessage = e.message ?: "Couldn't open a local room."
                    }
                }
            }
        }, "crossroads-start-lan").apply { isDaemon = true }.start()
    }

    fun joinLan(host: String, port: Int, code: String, resume: Boolean = false) {
        if (!BuildConfig.DEBUG) return
        if (nearby?.hasWifi() != true) {
            lanMessage = "Connect both phones to the same Wi-Fi before joining."
            return
        }
        lanLastHost = host
        lanLastPort = port
        lanLastCode = code
        lanRole = LanRole.GUEST
        lanScreen = LanScreen.JOIN
        lanBusy = true
        lanMessage = null
        if (!resume || lanGuest == null) {
            lanGuest?.close()
            lanGuest = CrossroadsLanGuest(
                socketFactory = { requireNotNull(nearby).wifiSocket() },
                onState = { checkpoint ->
                    mainHandler.post {
                        if (lanRole == LanRole.GUEST) {
                            runCatching {
                                // LAN-23 remains Classic-only until actual two-phone QA.
                                GameSession.restore(classicBoard, catalogue, checkpoint)
                            }.onSuccess { restored ->
                                if (restored.players.size !in 2..4 ||
                                    restored.players.take(2).any { it.isBot } ||
                                    restored.players.drop(2).any { !it.isBot }
                                ) {
                                    lanMessage = "The host has an incompatible match."
                                    lanBusy = false
                                } else {
                                    activeMatchId = checkpoint.matchId
                                    matchStartedAtEpochMillis = checkpoint.startedAtEpochMillis
                                    session = restored
                                    startedFromCheckpoint = true
                                    lanPendingAction = false
                                    lanBusy = false
                                    lanScreen = LanScreen.NONE
                                    revision++
                                }
                            }.onFailure {
                                lanMessage = "Couldn't verify this match. Both devices need the same app version."
                                lanBusy = false
                            }
                        }
                    }
                },
                onConnection = { connected, note ->
                    mainHandler.post {
                        if (lanRole == LanRole.GUEST) {
                            lanConnected = connected
                            lanBusy = false
                            if (connected && !note.isNullOrBlank()) {
                                lanPendingAction = false
                            }
                            if (!connected) {
                                lanScreen = LanScreen.JOIN
                                lanPendingAction = false
                                lanMessage = note ?: "Disconnected. Rejoin the room."
                            } else if (!note.isNullOrBlank()) {
                                lanMessage = note
                            }
                        }
                    }
                }
            )
        }
        val token = if (resume) lanGuest?.rejoinToken.orEmpty() else ""
        runCatching { lanGuest?.connect(host, port, code, token) }.onFailure {
            lanBusy = false
            lanMessage = it.message ?: "Unable to connect."
        }
    }

    fun localAction(action: LanAction) {
        val current = session ?: return
        // Reject stale callbacks before recomposition disables their controls.
        if (!turnReady || rollingDie || current.players[current.currentIndex].isBot) return
        if (lanRole == LanRole.GUEST) {
            if (!lanConnected || lanPendingAction || current.currentIndex != 1) return
            runCatching {
                lanGuest?.submit(action.copy(
                    expectedMatchId = activeMatchId,
                    expectedRevision = current.revision
                ))
            }.onSuccess { lanPendingAction = true }
                .onFailure { lanMessage = it.message ?: "Reconnect to play." }
            return
        }
        if (lanRole == LanRole.HOST &&
            (!lanConnected || current.currentIndex != 0)
        ) return
        val before = current.snapshot()
        val result = runCatching {
            if (lanRole == LanRole.HOST) {
                LanTurnAuthority.apply(current, 0, action)
            } else {
                when (action.type) {
                    LanActionType.ROLL -> current.roll()
                    LanActionType.ROUTE -> current.chooseRoute(requireNotNull(action.route))
                    LanActionType.TARGET -> current.chooseTarget(requireNotNull(action.target))
                }
            }
        }
        if (result.isFailure) {
            lanMessage = result.exceptionOrNull()?.message ?: "Unavailable move"
            return
        }
        // Only a legal human action gets tactile confirmation. The UI never
        // vibrates for AI turns or changes the result of the die.
        if (touchFeedback && lanRole == LanRole.OFFLINE &&
            action.type != LanActionType.ROLL) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        if (lanRole == LanRole.HOST) {
            lanHost?.publish(current.checkpoint(activeMatchId, matchStartedAtEpochMillis))
        } else {
            persistGame(current)
        }
        cameraTrackIndex = PresentationPacing.mover(before, current.snapshot())
        transitionDelay = PresentationPacing.waitForMovement(before, current.snapshot(), speed)
        turnReady = false
        revision++
    }

    fun localEncounterChoice(choice: String) {
        val current = session ?: return
        if (lanRole != LanRole.OFFLINE ||
            current.players[current.currentIndex].isBot || !turnReady) return
        val before = current.snapshot()
        val outcome = runCatching { current.chooseEncounter(choice) }
        if (outcome.isFailure) {
            lanMessage = outcome.exceptionOrNull()?.message ?: "Unavailable encounter choice"
            return
        }
        if (touchFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        persistGame(current)
        cameraTrackIndex = PresentationPacing.mover(before, current.snapshot())
        transitionDelay = PresentationPacing.waitForMovement(before, current.snapshot(), speed)
        turnReady = false
        revision++
    }

    fun rematch(rotateStarter: Boolean = false) {
        val current = session ?: return
        if (current.phase != Phase.FINISHED) return
        if (rotateStarter && (lanRole != LanRole.OFFLINE ||
            !OfflineOpponentPreview.enabled(BuildConfig.DEBUG,
                current.players.count { !it.isBot } != 1 || current.players[0].isBot,
                current.board.id))) return
        if (lanRole == LanRole.HOST) {
            if (!lanConnected) return
            val next = current.freshRematch(java.util.Random().nextInt())
            activeMatchId = java.util.UUID.randomUUID().toString()
            matchStartedAtEpochMillis = System.currentTimeMillis()
            startedFromCheckpoint = false
            session = next
            lanHost?.publish(next.checkpoint(activeMatchId, matchStartedAtEpochMillis))
            revision++
        } else if (lanRole == LanRole.OFFLINE) {
            beginOfflineRace(current.freshRematch(java.util.Random().nextInt(), rotateStarter))
        }
    }

    // The OS Back action follows the same protection as Leave Match. Dialogs
    // (including the 3-way junction) own Back while they are visible.
    val localIsCurrentSeat = state != null && (
        lanRole == LanRole.OFFLINE ||
            (lanRole == LanRole.HOST && state.playerIndex == 0 && lanConnected) ||
            (lanRole == LanRole.GUEST && state.playerIndex == 1 && lanConnected)
    )
    val routeChoiceSheetVisible = game != null && state?.phase == Phase.ROUTE &&
        localIsCurrentSeat && !state.players[state.playerIndex].isBot &&
        game.availableRoutes().size >= 2 && turnReady &&
        !routeDialogDismissed && !inspectBoard && !confirmExit && !showGuide
    // Announce a new actionable junction once, not every reopening of its sheet.
    var lastAudibleFork by remember(activeMatchId) { mutableStateOf<String?>(null) }
    val audibleFork = if (routeChoiceSheetVisible && state != null)
        "${state.revision}:${state.playerIndex}:${state.players[state.playerIndex].position}" else null
    LaunchedEffect(activeMatchId, audibleFork) {
        if (audibleFork != null && audibleFork != lastAudibleFork) {
            lastAudibleFork = audibleFork
            if (appInForeground && !(startedFromCheckpoint && revision == 0))
                audio.play(TabletopCue.FORK)
        }
    }
    // A real game viewport hides Android system chrome during an active match.
    // The home / lobby / dialogs retain their normal app presentation.
    val matchIsImmersive = startupInteractive && game != null && lanScreen == LanScreen.NONE
    DisposableEffect(matchIsImmersive, context) {
        val activity = context as ComponentActivity
        val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
        if (matchIsImmersive) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    BackHandler(
        enabled = lanScreen == LanScreen.NONE && game != null && state != null &&
            !routeChoiceSheetVisible && !showGuide && !showJournal &&
            !showResults && !inspectBoard && !confirmExit && !showMatchOptions
    ) {
        if (state?.phase == Phase.FINISHED) {
            leaveGame()
        } else {
            confirmExit = true
        }
    }

    BackHandler(enabled = lanScreen != LanScreen.NONE) { leaveGame() }
    if (BuildConfig.DEBUG && lanScreen != LanScreen.NONE) {
        CrossroadsLanLobby(
            screen = lanScreen,
            rooms = lanRooms,
            hostAddress = nearby?.address().orEmpty(),
            hostPort = lanHost?.port ?: 0,
            hostSeats = lanSeats,
            inviteCode = lanHost?.code.orEmpty(),
            note = lanMessage,
            busy = lanBusy,
            onHost = { requireCode, seats -> startLanHost(requireCode, seats) },
            onJoin = { host, port, code -> joinLan(host, port, code) },
            onRefresh = { nearby?.discover { lanRooms = it } },
            onExit = { leaveGame() },
            onRejoin = {
                if (lanLastHost.isNotBlank() && lanLastPort in 1..65535) {
                    joinLan(lanLastHost, lanLastPort, lanLastCode, resume = true)
                }
            },
            hasRejoin = lanGuest?.rejoinToken?.isNotBlank() == true &&
                lanLastHost.isNotBlank()
        )
    } else if (game == null || state == null) {
        CrossroadsHomeScreen(
            wins = wins,
            completed = matches,
            onStart = { seats, localPlayers, opponents, starter ->
                audio.play(TabletopCue.CLICK)
                start(seats, localPlayers, opponents, starter)
            },
            onAudioSettings = { audio.play(TabletopCue.CLICK); showAudioSettings = true },
            selectedCourseId = selectedCourseId,
            regionalCourseId = regionalBoard?.id,
            convergenceCourseId = convergenceBoard?.id,
            onCourseChange = { courseId ->
                if (courseId in knownBoards && selectedCourseId != courseId) {
                    audio.play(TabletopCue.CLICK)
                    selectedCourseId = courseId
                }
            },
            boardLook = boardLook,
            onBoardLookChange = { look ->
                boardLook = look
                prefs.edit().putString("board_look_v1", look.name).apply()
            },
            playtestRules = playtestRules,
            onPlaytestRulesChange = { if (BuildConfig.DEBUG) playtestRules = it },
            fairFinishExperiment = fairFinishExperiment,
            onFairFinishExperimentChange = {
                if (BuildConfig.DEBUG) {
                    fairFinishExperiment = it
                    prefs.edit().putBoolean("lab_v5_equal_round_opt_in_v1", it).apply()
                }
            },
            onNearbyHost = {
                if (BuildConfig.DEBUG) {
                    lanMessage = null
                    lanRole = LanRole.HOST
                    lanScreen = LanScreen.HOST_SETUP
                }
            },
            onNearbyJoin = {
                if (BuildConfig.DEBUG) {
                    lanMessage = null
                    lanRole = LanRole.GUEST
                    lanScreen = LanScreen.JOIN
                }
            },
            onExportProgress = { exportLauncher.launch("GridMates-Crossroads-backup.json") },
            onImportProgress = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            },
            recoveryWarning = recoveryWarning
        )
    } else {
        val showOpponentIdentity = BuildConfig.DEBUG && lanRole == LanRole.OFFLINE &&
            board.id.endsWith(DecisionLab.V5_SUFFIX) &&
            state.players.indices.any { seat ->
                state.players[seat].isBot && game.policyForBotSeat(seat) != BotPolicyVersion.LEGACY_V1
            }
        fun displaySeatName(seat: Int): String {
            val player = state.players[seat]
            return OfflineOpponentPreview.liveName(player.name, seat,
                if (showOpponentIdentity && player.isBot) game.policyForBotSeat(seat) else null)
        }

        fun displayRecordedName(name: String): String =
            OfflineOpponentPreview.recordedName(name, state.players.map { it.name },
                state.players.indices.map { displaySeatName(it) })

        fun displayNarrative(message: String): String =
            if (showOpponentIdentity) OfflineOpponentPreview.narrative(message,
                state.players.map { it.name }, state.players.indices.map { displaySeatName(it) })
            else message

        // UI-52: game-first layout, not a scrolling app page. The real board
        // occupies the playfield; status and contextual controls float above it.
        // All actions still invoke the exact existing match/nearby callbacks.
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
                .background(Color(0xFF304433))
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Remember the BoxWithConstraints scope's dimensions outside
            // descendant Box lambdas, which have their own receiver.
            val viewportHeight = maxHeight
            var topOverlayPx by remember(game) { mutableIntStateOf(0) }
            var bottomOverlayPx by remember(game) { mutableIntStateOf(0) }
            // The world extends behind both HUD layers. It is a cropped
            // square, never a stretched portrait background or board card.
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                BoardCanvas(board, state, height = viewportHeight,
                    displayName = ::displayRecordedName,
                    topOverlayPx = topOverlayPx.toFloat(),
                    bottomOverlayPx = bottomOverlayPx.toFloat(),
                    immersiveWorld = true,
                    matchKey = game,
                    boardLook = boardLook, trailStyle = trailStyle,
                    woodlandPieces = woodlandPieces,
                    paintedMarkers = paintedMarkers,
                    topDownPreview = topDownBoardPreview,
                    routeChoiceIds = if (state.phase == Phase.ROUTE &&
                        localIsCurrentSeat && turnReady &&
                        !state.players[state.playerIndex].isBot)
                        game.availableRoutes().map { it.id } else emptyList(),
                    onRouteChosen = { destination ->
                        // Validate against CURRENT engine state before submitting,
                        // even if a touch started before a turn transition.
                        if (turnReady && localIsCurrentSeat &&
                            state.phase == Phase.ROUTE &&
                            !state.players[state.playerIndex].isBot &&
                            game.availableRoutes().any { it.id == destination }) {
                            localAction(LanAction(LanActionType.ROUTE, route = destination))
                        }
                    },
                    stepMillis = speed.stepMillis, focusPlayerIndex = cameraTrackIndex,
                    isTurnTransitioning = !turnReady,
                    startAtCurrent = startedFromCheckpoint,
                    onTravelCue = { audio.play(it) })
            }
            // Die anticipation takes place over the world, not in a dialog.
            // The engine still rolls once after this decorative preview.
            AnimatedVisibility(
                visible = (rollingDie && state.phase == Phase.ROLL && localIsCurrentSeat) || settledFace != null,
                modifier = Modifier.align(Alignment.Center).offset(y = (-82).dp),
                enter = fadeIn(tween(durationMillis = 95)),
                exit = fadeOut(tween(durationMillis = 120))
            ) {
                Surface(
                    color = Color(0xF5F5E6CA),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                    border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFFD9B776)),
                    shadowElevation = 14.dp,
                    modifier = Modifier.semantics {
                        contentDescription = settledFace?.let { "Rolled $it" } ?: "Rolling travel die"
                        // Only the authoritative result is a live announcement.
                        // Decorative preview faces remain silent.
                        if (settledFace != null) liveRegion = LiveRegionMode.Polite
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DieFace(settledFace ?: rollingFace,
                            modifier = Modifier.size(66.dp).graphicsLayer {
                                rotationZ = rollingTilt
                            },
                            announceFace = false)
                        Text(
                            settledFace?.let { face ->
                                if (state.players[cameraTrackIndex.coerceIn(state.players.indices)].isBot)
                                    "${displaySeatName(cameraTrackIndex)} rolled $face" else "ROLLED $face"
                            } ?: when (queuedLabRoll) {
                                LabRoll.STEADY -> "STEADY"
                                LabRoll.PUSH -> "PUSH"
                                else -> "ROLLING…"
                            },
                            color = Forest, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            // Compact on-board scoreboard and controls, without a page header.
            val matchBrand = if (BuildConfig.DEBUG) "CROSSROADS · QA" else "CROSSROADS"
            Column(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .onSizeChanged { topOverlayPx = it.height }
                    .background(if (BuildConfig.DEBUG) Color(0xF2383026) else Color(0xED352C20))
                    .semantics { contentDescription = "$matchBrand · ${CrossroadsCourse.title(board.id)} scoreboard" }
                    .padding(top = 3.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
            val displayedSeat = (if (!turnReady) cameraTrackIndex else state.playerIndex)
                .coerceIn(state.players.indices)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.players.forEachIndexed { i, player ->
                    val isFocused = i == displayedSeat && state.phase != Phase.FINISHED
                    val seatStatus = when {
                        state.phase == Phase.FINISHED -> OfflineOpponentPreview.finishedStatus(
                            state.winnerIndex == i, board.id.endsWith(DecisionLab.V5_SUFFIX),
                            player.position == board.finish)
                        isFocused && !turnReady -> "currently moving"
                        isFocused -> "current player"
                        else -> "waiting"
                    }
                    TabletopSeatPlate(
                        seatIndex = i,
                        name = OfflineOpponentPreview.plateName(player.name, i,
                            if (showOpponentIdentity && player.isBot) game.policyForBotSeat(i) else null),
                        accessibleName = OfflineOpponentPreview.accessiblePlateName(player.name, i,
                            if (showOpponentIdentity && player.isBot) game.policyForBotSeat(i) else null),
                        stackLabel = state.players.size >= 3,
                        seatColor = PlayerColors[i],
                        active = isFocused,
                        shielded = player.shield,
                        status = seatStatus,
                        onOpenDetails = { inspectedSeat = i },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Keep utility controls alongside the player tokens rather than
                // reserving a second full-width toolbar. The complete course
                // title remains available through the full map and menu.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TabletopUtilityButton(
                        text = "Map", onClick = { inspectBoard = true }, dark = true,
                        modifier = Modifier.width(68.dp).semantics { contentDescription = "Full map" }
                    )
                    Box {
                        IconButton(
                            onClick = { showMatchOptions = true },
                            modifier = Modifier.size(48.dp).semantics {
                                contentDescription = "Match options"
                            }
                        ) {
                            if (BuildConfig.DEBUG) {
                                OptionalTabletopIcon(TabletopIconArt.SETTINGS, Modifier.size(32.dp)) {
                                    Text("⋯", fontSize = 25.sp, color = Color(0xFFF8EED7))
                                }
                            } else Text("⋯", fontSize = 25.sp, color = Color(0xFFF8EED7))
                        }
                        DropdownMenu(
                            expanded = showMatchOptions,
                            onDismissRequest = { showMatchOptions = false },
                            containerColor = Cream,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TabletopMaterials.brass),
                            shadowElevation = 8.dp
                        ) {
                            Text("MATCH OPTIONS", color = Forest,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                            HorizontalDivider(color = TabletopMaterials.brass.copy(alpha = .65f))
                            DropdownMenuItem(
                                text = {
                                    Text(if (speed == PresentationSpeed.COZY)
                                        "Movement speed: Cozy" else "Movement speed: Brisk")
                                },
                                onClick = {
                                    speed = if (speed == PresentationSpeed.COZY)
                                        PresentationSpeed.BRISK else PresentationSpeed.COZY
                                    prefs.edit().putString("match_pace_v1", speed.name).apply()
                                    showMatchOptions = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("How to play") },
                                onClick = { showMatchOptions = false; showGuide = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Board overview") },
                                onClick = { showMatchOptions = false; inspectBoard = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Journey journal (${state.encounters.size})") },
                                enabled = state.encounters.isNotEmpty(),
                                onClick = { showMatchOptions = false; showJournal = true }
                            )
                            if (lanRole == LanRole.OFFLINE) {
                                DropdownMenuItem(
                                    text = { Text("Export progress") },
                                    onClick = {
                                        showMatchOptions = false
                                        exportLauncher.launch("GridMates-Crossroads-backup.json")
                                    }
                                )
                            }
                            HorizontalDivider()
                            if (BuildConfig.DEBUG) {
                                if (CourseOverheadStyle.forBoard(board.id) != null &&
                                    boardLook == CrossroadsBoardLook.ILLUSTRATED) {
                                DropdownMenuItem(
                                    text = {
                                        Text(if (topDownBoardPreview)
                                            "${if (CourseOverheadStyle.forBoard(board.id) == CourseOverheadStyle.WOVEN) "Woven" else "Course"} board art: Overhead (QA)"
                                        else "${if (CourseOverheadStyle.forBoard(board.id) == CourseOverheadStyle.WOVEN) "Woven" else "Course"} board art: Storybook (QA)")
                                    },
                                    onClick = {
                                        topDownBoardPreview = !topDownBoardPreview
                                        prefs.edit().putBoolean(
                                            "qa_overhead_board_v2", topDownBoardPreview
                                        ).apply()
                                        showMatchOptions = false
                                    }
                                )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text("Trail style: ${trailStyle.label}")
                                    },
                                    onClick = {
                                        trailStyle = trailStyle.next()
                                        prefs.edit().putString(
                                            "qa_trail_style_v2", trailStyle.name
                                        ).apply()
                                        showMatchOptions = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(if (woodlandPieces) "Pieces: Woodland"
                                            else "Pieces: Standard")
                                    },
                                    onClick = {
                                        woodlandPieces = !woodlandPieces
                                        prefs.edit().putBoolean(
                                            "qa_woodland_pieces_v1", woodlandPieces
                                        ).apply()
                                        showMatchOptions = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(if (paintedMarkers) "Markers: Illustrated"
                                            else "Markers: Standard")
                                    },
                                    onClick = {
                                        paintedMarkers = !paintedMarkers
                                        prefs.edit().putBoolean(
                                            "qa_painted_markers_v1", paintedMarkers
                                        ).apply()
                                        showMatchOptions = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Audio settings") },
                                onClick = { showMatchOptions = false; showAudioSettings = true }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(if (touchFeedback) "Touch feedback: On"
                                        else "Touch feedback: Off")
                                },
                                onClick = {
                                    touchFeedback = !touchFeedback
                                    prefs.edit().putBoolean(
                                        "feel_touch_feedback_v1", touchFeedback
                                    ).apply()
                                    showMatchOptions = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(if (state.phase == Phase.FINISHED) "Main menu"
                                        else "Leave match", color = Bark)
                                },
                                onClick = {
                                    showMatchOptions = false
                                    if (state.phase == Phase.FINISHED) leaveGame()
                                    else confirmExit = true
                                }
                            )
                        }
                    }
                    }
                }

                if (showBoardGestureHint) {
                    Surface(
                        color = Color(0xFFE6E9D6),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 5.dp, bottom = 5.dp, end = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Explore the board", fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium, color = Forest)
                                Text("Pinch to zoom · Drag to explore · Double-tap to follow",
                                    style = MaterialTheme.typography.bodySmall, color = Bark)
                            }
                            TextButton(onClick = {
                                showBoardGestureHint = false
                                prefs.edit().putBoolean("board_gesture_hint_seen_v1", true).apply()
                            }) { Text("Got it") }
                        }
                    }
                }

            }
            // EXPERIENCE-60: controls come BEFORE lengthy explanatory text.
            // A short, stable action island is more useful than a scrollable form.
            // Details never push the primary action offscreen.
            var showTurnDetails by remember(game, state.turn, state.phase) {
                mutableStateOf(false)
            }
            val dockMaxFraction = gameActionDockMaxFraction(state.phase)
            // Expanded details retain the established room; ordinary rolls need less.
            val compactRollDock = state.phase == Phase.ROLL && !showTurnDetails &&
                !game.playtestRules && recoveryWarning == null && lanRole == LanRole.OFFLINE &&
                turnReady && !rollingDie && localIsCurrentSeat &&
                !state.players[state.playerIndex].isBot &&
                state.players.any { it.isBot } && !game.finalRoundPending && recentReveal == null
            TabletopActionTray(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .onSizeChanged { bottomOverlayPx = it.height }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .fillMaxWidth()
                    .heightIn(
                        max = maxOf(
                            maxHeight * (if (compactRollDock) .24f else dockMaxFraction),
                            if (compactRollDock) 174.dp else gameActionDockMinimumHeight(state.phase)
                        ).coerceAtMost((maxHeight - 20.dp).coerceAtLeast(1.dp))
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val round = (state.turn - 1) / state.players.size + 1
                    val currentName = displaySeatName(state.playerIndex)
                    val trackedName = displaySeatName(cameraTrackIndex.coerceIn(state.players.indices))
                    val myAction = localIsCurrentSeat && !state.players[state.playerIndex].isBot
                    GameHudTurnStrip(
                        title = if (state.phase == Phase.FINISHED && !turnReady)
                            "Approaching the finish…"
                        else if (state.phase == Phase.FINISHED) "Journey complete!"
                        else if (game.finalRoundPending) "FINAL CHANCE · $currentName"
                        else if (!turnReady && !rollingDie) {
                            if (trackedName == "You") "You're on the move…"
                            else "$trackedName is on the move…"
                        } else if (currentName == "You") "Round $round · Your turn"
                        else "Round $round · $currentName's turn",
                        phase = state.phase,
                        moving = !turnReady && !rollingDie,
                        seatColor = PlayerColors[
                            (if (!turnReady) cameraTrackIndex else state.playerIndex)
                                .coerceIn(state.players.indices)
                        ],
                        // Match the badge to the traveler shown in the title and seat color,
                        // not the next actor while the previous move is still animating.
                        botTurn = state.players[
                            (if (!turnReady) cameraTrackIndex else state.playerIndex)
                                .coerceIn(state.players.indices)
                        ].isBot,
                        detailsExpanded = showTurnDetails,
                        onToggleDetails = if (state.phase != Phase.FINISHED && (myAction || showTurnDetails))
                            ({ showTurnDetails = !showTurnDetails }) else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recoveryWarning != null) {
                        Text(recoveryWarning!!, color = Color(0xFF955B33),
                            style = MaterialTheme.typography.labelSmall)
                    }
                    if (lanRole == LanRole.OFFLINE &&
                        state.players.all { !it.isBot } && state.turn > 1 &&
                        state.phase == Phase.ROLL && turnReady && !rollingDie
                    ) {
                        Text("Pass the phone to $currentName",
                            color = Bark, style = MaterialTheme.typography.labelMedium)
                    }
                    if (lanRole != LanRole.OFFLINE && !lanMessage.isNullOrBlank()) {
                        Text(lanMessage!!, color = Color(0xFF955B33),
                            style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    val initialInstructions = state.turn == 1 &&
                        state.phase == Phase.ROLL && state.die == null &&
                        state.encounters.isEmpty()
                    val actionNote = if (game.finalRoundPending)
                            "Final round · ${game.leadingFinisherName?.let { displayRecordedName(it) } ?: "A racer"} is at Finish. Remaining racers get one last turn."
                        else if (initialInstructions) when {
                            state.players[state.playerIndex].isBot -> "$currentName will roll first."
                            !localIsCurrentSeat -> "Waiting for $currentName to roll."
                            rollingDie -> "Rolling the die…"
                            game.playtestRules && lanRole == LanRole.OFFLINE -> "Choose Steady or Push to begin."
                            else -> "Roll the die to travel that many spaces."
                        }
                        else turnActionSummary(
                            phase = state.phase,
                            botTurn = state.players[state.playerIndex].isBot,
                            actorName = currentName,
                            latestAction = displayNarrative(game.presentedNarrative(state))
                        )
                    // Long encounter explanations should not be clipped while
                    // an otherwise empty action dock occupies the bottom.
                    // The encounter card itself explains the human's next action.
                    // Avoid a redundant two-line explanation above it, which
                    // pushed event choices off shorter portrait screens.
                    if (!showTurnDetails && (state.phase != Phase.ROLL || initialInstructions || game.finalRoundPending || recentReveal != null) && !(initialInstructions && game.playtestRules && lanRole == LanRole.OFFLINE) && showCollapsedActionNote(
                            phase = state.phase,
                            humanEncounterChoiceReady =
                                state.phase == Phase.ENCOUNTER &&
                                localIsCurrentSeat &&
                                !state.players[state.playerIndex].isBot &&
                                turnReady
                        )
                    ) {
                        val compactNote = recentReveal?.takeIf { state.phase == Phase.ROLL && !game.finalRoundPending }
                        Text(
                            if (compactNote != null)
                                "${compactNote.title} · ${displayNarrative(compactNote.outcome)}"
                            else actionNote,
                            color = Bark,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    val die = state.die
                    // A completed roll can retain its face in the snapshot, but
                    // zero remaining steps is not an instruction to the next player.
                    // The settled die overlay and journal preserve the roll feedback.
                    if (die != null && state.phase != Phase.FINISHED &&
                        state.remainingSteps > 0) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = Color(0xFFE5E8D2),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB1B99A))
                        ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            DieFace(die, modifier = Modifier.size(28.dp))
                            Text(
                                "${state.remainingSteps} ${if (state.remainingSteps == 1) "step" else "steps"} to move",
                                color = Forest,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        }
                    }
                    // Expandable information takes only spare height. Primary
                    // action controls below stay at the bottom and always remain
                    // reachable, including at larger Android font scales.
                    if (showTurnDetails) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(actionNote, style = MaterialTheme.typography.bodySmall,
                                color = Bark)
                            when (state.phase) {
                                Phase.ROLL -> {
                                    Text(
                                        if (game.playtestRules && lanRole == LanRole.OFFLINE)
                                            "Steady moves 4 and blocks one setback. Push: 1–2 stumbles 1 space; 3–6 moves 5–8."
                                        else "A fair six-sided die decides how many spaces you travel.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Bark
                                    )
                                }
                                Phase.ROUTE -> Text(
                                    "Tap a highlighted trail, or compare the risk and remaining distance of each legal path.",
                                    style = MaterialTheme.typography.bodySmall, color = Bark
                                )
                                Phase.ENCOUNTER -> Text(
                                    if (game.pendingPushHazardBonus > 0)
                                        "Supplies: +2. Cover: +1 and shield. Gamble: hazard; successful advance gets +2 Push bonus. Brace: stop and shield."
                                    else "Supplies: advance 2. Cover: advance 1 and gain a shield. Gamble: face the hazard. Brace: stop and gain a shield.",
                                    style = MaterialTheme.typography.bodySmall, color = Bark
                                )
                                else -> Unit
                            }
                            if (state.phase != Phase.FINISHED && recentReveal != null) {
                                EncounterRibbon(recentReveal!!)
                            }
                        }
                    }
                    if (state.phase == Phase.FINISHED && !turnReady) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Forest,
                            trackColor = Color(0xFFD8C9A6))
                    } else if (state.phase == Phase.FINISHED) {
                        TabletopPrimaryActionButton(
                            text = "SEE RACE RESULTS",
                            onClick = { showResults = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (lanRole != LanRole.OFFLINE &&
                        (!lanConnected || lanPendingAction ||
                            state.playerIndex != (if (lanRole == LanRole.HOST) 0 else 1))
                    ) {
                        Text(
                            if (!lanConnected) "Waiting for your partner to reconnect…"
                            else if (lanPendingAction) "Waiting for the host to confirm…"
                            else "$currentName is taking a turn…",
                            color = Bark, style = MaterialTheme.typography.bodySmall
                        )
                    } else if (!turnReady && !rollingDie) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Forest,
                            trackColor = Color(0xFFD8C9A6))
                        Text("Following the traveler…",
                            color = Bark, style = MaterialTheme.typography.labelMedium)
                    } else if (!myAction) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Forest,
                            trackColor = Color(0xFFD8C9A6))
                        Text("Watching $currentName play…",
                            color = Bark, style = MaterialTheme.typography.labelMedium)
                    } else {
                        when (state.phase) {
                            Phase.ROLL -> {
                                if (game.playtestRules && lanRole == LanRole.OFFLINE) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TabletopActionTile(
                                            title = "STEADY",
                                            detail = "4 spaces",
                                            onClick = {
                                                if (turnReady && !rollingDie && game.phase == Phase.ROLL) {
                                                    queuedLabRoll = LabRoll.STEADY
                                                    rollingDie = true
                                                }
                                            },
                                            enabled = turnReady && !rollingDie,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TabletopActionTile(
                                            title = "PUSH",
                                            detail = "1 or 5–8 spaces",
                                            warm = true,
                                            onClick = {
                                                if (turnReady && !rollingDie && game.phase == Phase.ROLL) {
                                                    queuedLabRoll = LabRoll.PUSH
                                                    rollingDie = true
                                                }
                                            },
                                            enabled = turnReady && !rollingDie,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    TabletopRollControl(
                                        text = if (rollingDie) "ROLLING…" else "ROLL THE DIE",
                                        onClick = {
                                            if (turnReady && !rollingDie && game.phase == Phase.ROLL &&
                                                !game.players[game.currentIndex].isBot &&
                                                (lanRole == LanRole.OFFLINE ||
                                                    (lanConnected && !lanPendingAction))) {
                                                rollingDie = true
                                                if (touchFeedback) {
                                                    haptics.performHapticFeedback(
                                                        HapticFeedbackType.TextHandleMove
                                                    )
                                                }
                                            }
                                        },
                                        enabled = !rollingDie && turnReady &&
                                            (lanRole == LanRole.OFFLINE ||
                                                (lanConnected && !lanPendingAction)),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Phase.ROUTE -> {
                                val fork = board.forkAt(state.players[state.playerIndex].position)
                                val routeCount = game.availableRoutes().size
                                Row(verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(fork?.title ?: "Choose a path",
                                        modifier = Modifier.weight(1f),
                                        fontWeight = FontWeight.Bold, color = Forest,
                                        maxLines = 1)
                                    Text("$routeCount paths", color = Bark,
                                        style = MaterialTheme.typography.labelSmall)
                                }
                                TabletopPrimaryActionButton(
                                    text = "COMPARE OR CHOOSE PATHS",
                                    onClick = { routeDialogDismissed = false },
                                    enabled = turnReady && routeCount >= 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Phase.ENCOUNTER -> {
                                val choices = game.availableEncounterChoices()
                                val art = rememberOptionalCrossroadsArt(
                                    if (TabletopEncounterPresentation.isShelter(choices))
                                        CrossroadsArtSlot.EVENT_SHELTER
                                    else CrossroadsArtSlot.EVENT_HAZARD
                                )
                                // One compact illustrated tabletop card holds
                                // the actual legal actions. No extra choice
                                // screen, copied outcome, or decorative delay.
                                TabletopEncounterCard(
                                    choices = choices,
                                    artwork = art,
                                    enabled = turnReady,
                                    pushHazardSuccessBonus = game.pendingPushHazardBonus,
                                    onChoose = { option -> localEncounterChoice(option) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Phase.TARGET -> {
                                Text("Choose a rival", color = Forest, fontWeight = FontWeight.Bold)
                                game.availableTargets().chunked(2).forEach { pair ->
                                    Row(modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        pair.forEach { target ->
                                            TabletopActionTile(
                                                title = displaySeatName(target),
                                                detail = game.targetConsequence(target) ?: "Choose rival",
                                                onClick = {
                                                    localAction(LanAction(
                                                        LanActionType.TARGET, target = target
                                                    ))
                                                },
                                                enabled = turnReady,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                            Phase.FINISHED -> Unit
                        }
                    }
                }
            }
        }
        // One optional, scrollable route-comparison sheet for two or three exits.
        // The primary action remains touching a highlighted trail on the board.
        if (state.phase == Phase.ROUTE && localIsCurrentSeat &&
            !state.players[state.playerIndex].isBot &&
            game.availableRoutes().size >= 2 && turnReady &&
            !routeDialogDismissed && !inspectBoard && !confirmExit && !showGuide) {
            val junction = board.forkAt(state.players[state.playerIndex].position)
            val routeChoiceScroll = rememberScrollState()
            val routeDistances = remember(board, state.players[state.playerIndex].position) {
                RouteDecisionClarity.compare(board, state.players[state.playerIndex].position)
            }
            // Keep all legal route details readable, without a platform dialog.
            // Only the choice list scrolls on short phones;
            // the title and Inspect full map action stay accessible.
            Dialog(
                onDismissRequest = { routeDialogDismissed = true },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                    val compactRouteSheet = maxHeight < 480.dp || fontScale >= 1.3f
                    val sheetFraction = if (compactRouteSheet) 0.94f else 0.76f
                    Surface(
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(max = (maxHeight * sheetFraction).coerceAtLeast(200.dp)
                                .coerceAtMost(maxHeight)),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                            topStart = 24.dp, topEnd = 24.dp
                        ),
                        color = TabletopMaterials.paper,
                        border = androidx.compose.foundation.BorderStroke(
                            2.dp, TabletopMaterials.brass
                        ),
                        shadowElevation = 12.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 17.dp,
                                vertical = if (compactRouteSheet) 10.dp else 16.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compactRouteSheet) 6.dp else 12.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(junction?.title ?: "Choose your path",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold, color = Forest)
                                    Text("${game.availableRoutes().size} paths",
                                        style = MaterialTheme.typography.bodySmall, color = Bark)
                                }
                                Surface(color = Color(0xFFE1E8D4),
                                    shape = MaterialTheme.shapes.medium) {
                                    Text("${state.remainingSteps} " +
                                        if (state.remainingSteps == 1) "step left" else "steps left",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold, color = Forest)
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(routeChoiceScroll),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                game.availableRoutes().forEach { route ->
                                    val choice = junction?.choices?.firstOrNull { it.to == route.id }
                                    val routeInteraction = remember(route.id) {
                                        androidx.compose.foundation.interaction.MutableInteractionSource()
                                    }
                                    val routePressed by routeInteraction.collectIsPressedAsState()
                                    val routeScale by animateFloatAsState(
                                        CrossroadsTabletopFeedback.scale(routePressed && turnReady),
                                        tween(if (routePressed) 65 else 125), label = "route-card-contact"
                                    )
                                    // A clickable Surface sizes to ALL text lines.
                                    // OutlinedButton's internal layout allowed the final
                                    // line of Cedar Bridge to paint over its lower border.
                                    Surface(
                                        onClick = {
                                            localAction(LanAction(LanActionType.ROUTE, route = route.id))
                                        },
                                        enabled = turnReady,
                                        interactionSource = routeInteraction,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp)
                                            .semantics { contentDescription = "Take this path: ${choice?.label ?: route.id}" }
                                            .graphicsLayer { scaleX = routeScale; scaleY = routeScale },
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp),
                                        color = if (routePressed && turnReady) Color(0xFFE1D6B9)
                                            else TabletopMaterials.paper,
                                        contentColor = Forest,
                                        shadowElevation = if (routePressed) 1.dp else 5.dp,
                                        border = androidx.compose.foundation.BorderStroke(
                                            2.dp, if (routePressed && turnReady) Forest else TabletopMaterials.brass
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(
                                                horizontal = 12.dp, vertical = 10.dp
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            RouteChoiceSummary(
                                                label = choice?.label ?: route.id,
                                                description = if (game.playtestRules)
                                                        DecisionLab.routePreview(
                                                            board, route.id, choice?.risk,
                                                            game.steadyTravelChosen,
                                                            game.routeEncounterAvailable
                                                        )
                                                    else listOfNotNull(
                                                        choice?.description ?: "Follow this trail",
                                                        game.originalRouteForecast(route.id)
                                                    ).joinToString("\n"),
                                                risk = choice?.risk,
                                                distance = if (game.playtestRules) null else routeDistances[route.id]
                                            )

                                        }
                                    }
                                }
                            }
                            if (routeChoiceScroll.maxValue > routeChoiceScroll.value) {
                                Text(
                                    "Scroll for more route details ↓",
                                    color = Forest,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TabletopUtilityButton(
                                    text = "Board",
                                    onClick = { routeDialogDismissed = true },
                                    modifier = Modifier.weight(1f).semantics { contentDescription = "Back to board" }, icon = TabletopIconArt.MAP
                                )
                                TabletopUtilityButton(
                                    // Keep the legal route decision intact while inspecting.
                                    text = "Full map", onClick = { inspectBoard = true },
                                    modifier = Modifier.weight(1f), icon = TabletopIconArt.MAP
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showGuide) {
            CrossroadsHowToPlayDialog(onDismiss = { showGuide = false })
        }
        if (showJournal) {
            AlertDialog(
                onDismissRequest = { showJournal = false },
                containerColor = Cream,
                title = {
                    Column {
                        if (BuildConfig.DEBUG) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OptionalTabletopIcon(TabletopIconArt.JOURNAL, Modifier.size(32.dp)) { }
                                Text("Journey journal", color = Forest, fontWeight = FontWeight.Bold)
                            }
                        } else Text("Journey journal", color = Forest, fontWeight = FontWeight.Bold)
                        Text("${state.encounters.size} recorded encounters · newest first",
                            color = Bark, style = MaterialTheme.typography.labelMedium)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 370.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.encounters.asReversed().forEach { note ->
                            Row(Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                val tint = when (note.kind) {
                                    "setback" -> Color(0xFFA15B24)
                                    "mischief" -> Color(0xFF76518E)
                                    else -> Color(0xFF426B44)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(12.dp).background(tint,
                                        androidx.compose.foundation.shape.CircleShape))
                                    Box(Modifier.width(1.dp).height(36.dp)
                                        .background(tint.copy(alpha = .35f)))
                                }
                                Column(Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Turn ${note.turn} · ${displayRecordedName(note.actor)}",
                                        style = MaterialTheme.typography.labelSmall, color = Bark)
                                    Text(note.title, fontWeight = FontWeight.Bold, color = Forest)
                                    Text(displayNarrative(game.presentedEncounter(note).outcome),
                                        style = MaterialTheme.typography.bodySmall, color = Bark)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TabletopUtilityButton("Back to game", { showJournal = false },
                        Modifier.fillMaxWidth(), dark = true)
                }
            )
        }
        if (inspectBoard) {
            // A read-only full-screen map, independent of live camera and actions.
            Dialog(
                onDismissRequest = { inspectBoard = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                        .background(TabletopMaterials.walnut)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("FULL MAP", color = TabletopMaterials.brass, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall)
                            Text(CrossroadsCourse.title(board.id), color = Color(0xFFFFF5DA),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton(onClick = { inspectBoard = false },
                            modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Close", color = Color(0xFFFFF5DA))
                        }
                    }
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                            .padding(2.dp)
                            .clipToBounds(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        // Fit the complete square into the actual remaining
                        // space. Pinch/pan belongs only to the map canvas.
                        val mapSide = minOf(maxWidth, maxHeight).coerceAtLeast(1.dp)
                        Surface(
                            modifier = Modifier.size(mapSide),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                            color = Color(0xFF263D2C),
                            border = androidx.compose.foundation.BorderStroke(2.dp, TabletopMaterials.brass),
                            shadowElevation = 3.dp
                        ) {
                            BoardCanvas(
                                board, state,
                                height = mapSide, tokenScale = 1.35f,
                                displayName = ::displayRecordedName,
                                animateTokens = false, matchKey = game,
                                boardLook = boardLook, trailStyle = trailStyle,
                                woodlandPieces = woodlandPieces,
                                paintedMarkers = paintedMarkers,
                                topDownPreview = topDownBoardPreview
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.Transparent, shape = MaterialTheme.shapes.medium
                    ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Hazard" to Color(0xFFA15B24), "Shelter" to Color(0xFF426B44),
                                "Mischief" to Color(0xFF76518E)).forEach { (label, tint) ->
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(12.dp).background(tint,
                                        androidx.compose.foundation.shape.CircleShape))
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFF5DA))
                                }
                            }
                        }
                        Text("Pinch to inspect · drag to explore",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFFDCC99E))
                    }
                    }
                    TabletopPrimaryActionButton(
                        text = if (state.phase == Phase.ROUTE && localIsCurrentSeat &&
                            game.availableRoutes().size >= 2 && !routeDialogDismissed)
                            "RETURN TO ROUTE CHOICES" else "BACK TO THE TRAIL",
                        onClick = { inspectBoard = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        inspectedSeat?.let { seat ->
            state.players.getOrNull(seat)?.let { player ->
                val focused = (if (!turnReady) cameraTrackIndex else state.playerIndex) == seat &&
                    (!BuildConfig.DEBUG || state.phase != Phase.FINISHED)
                val status = when {
                    state.phase == Phase.FINISHED -> OfflineOpponentPreview.finishedStatus(
                        state.winnerIndex == seat, board.id.endsWith(DecisionLab.V5_SUFFIX),
                        player.position == board.finish)
                    focused && !turnReady -> "On the move"
                    focused -> "Current player"
                    else -> "Waiting for their turn"
                }
                Dialog(onDismissRequest = { inspectedSeat = null }) {
                    TabletopPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("TRAVELER " + (seat + 1), color = Bark,
                                style = MaterialTheme.typography.labelMedium)
                            val portrait = rememberV2Travelers(BuildConfig.DEBUG && woodlandPieces)
                                .getOrNull(seat)
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (portrait != null) {
                                    Image(bitmap = portrait, contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        contentScale = ContentScale.Fit)
                                }
                                TabletopSeatPlate(seatIndex = seat, name = displaySeatName(seat),
                                    seatColor = PlayerColors[seat], active = focused,
                                    shielded = player.shield, status = status,
                                    modifier = Modifier.weight(1f))
                            }
                            Text(status, color = Forest, fontWeight = FontWeight.Bold)
                            Text(if (player.isBot) "Computer traveler" else "Human traveler",
                                color = Bark, style = MaterialTheme.typography.bodyMedium)
                            Text(if (player.shield) "Shield ready · blocks one setback" else "No shield active",
                                color = Bark, style = MaterialTheme.typography.bodyMedium)
                            if (focused && state.remainingSteps > 0) {
                                Text("${state.remainingSteps} steps remaining", color = Forest,
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                            TabletopUtilityButton("Close", { inspectedSeat = null },
                                modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
        if (showResults && state.phase == Phase.FINISHED && turnReady) {
            // The race outcome is a game moment, not a generic settings popup.
            // The summary scrolls; rematch and return actions stay visible.
            Dialog(
                onDismissRequest = { showResults = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                        .background(Color(0xD914251A))
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .heightIn(max = (maxHeight - 24.dp).coerceAtLeast(260.dp)),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(25.dp),
                        color = Cream,
                        border = androidx.compose.foundation.BorderStroke(
                            2.dp, Color(0xFFC9AE78)
                        ),
                        shadowElevation = 16.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                                color = Color(0xFF284C38),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.5.dp, Color(0xFFD9C08C)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("JOURNEY COMPLETE", color = Color(0xFFFFF0CD),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium)
                                    Text(CrossroadsCourse.title(board.id),
                                        color = Color(0xFFE6D5AA),
                                        style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            CrossroadsResultsContent(
                                // Results are presentation only; keep the verified snapshot intact.
                                state = state.copy(encounters = state.encounters.map(game::presentedEncounter)),
                                courseId = board.id,
                                elapsedSeconds = finishedElapsedSeconds,
                                finishReceipt = game.fairFinishReceipt,
                                displayName = ::displayRecordedName,
                                displayNarrative = ::displayNarrative,
                                localSeatIndex = when (lanRole) {
                                    LanRole.GUEST -> 1
                                    LanRole.HOST -> 0
                                    LanRole.OFFLINE -> state.players.indices.singleOrNull { !state.players[it].isBot }
                                },
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            TabletopPrimaryActionButton(
                                text = if (lanRole == LanRole.GUEST)
                                    "HOST STARTS NEXT RACE" else "RACE AGAIN",
                                onClick = { rematch() },
                                enabled = lanRole != LanRole.GUEST &&
                                    (lanRole != LanRole.HOST || lanConnected),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (lanRole == LanRole.OFFLINE &&
                                OfflineOpponentPreview.enabled(BuildConfig.DEBUG,
                                    game.players.count { !it.isBot } != 1 || game.players[0].isBot,
                                    game.board.id)) {
                                TabletopUtilityButton(
                                    text = "Race again · rotate starter (QA)",
                                    onClick = { rematch(rotateStarter = true) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TabletopUtilityButton(
                                    text = "View course",
                                    onClick = {
                                        showResults = false
                                        inspectBoard = true
                                    },
                                    modifier = Modifier.weight(1f), icon = TabletopIconArt.MAP
                                )
                                TabletopUtilityButton(
                                    text = "Main menu",
                                    onClick = { leaveGame() },
                                    modifier = Modifier.weight(1f), icon = TabletopIconArt.HOME
                                )
                            }
                        }
                    }
                }
            }
        }
        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                containerColor = Cream,
                title = { Text("Leave this match?") },
                text = { Text("Leave and discard this journey? Your completed-match record will be kept.") },
                confirmButton = {
                    TextButton(onClick = { leaveGame(); confirmExit = false }) { Text("Leave") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmExit = false }) { Text("Keep playing") }
                }
            )
        }
    }
    if (importPending != null) {
        val candidate = requireNotNull(importPending)
        AlertDialog(
            onDismissRequest = { importPending = null },
            containerColor = Cream,
            title = { Text("Replace local progress?") },
            text = {
                val explanation = if (candidate.restoredMatch != null) {
                    " and a saved offline race. Importing replaces this device's current records and saved race."
                } else {
                    ". Importing replaces this device's current records and removes any saved race."
                }
                Text("This backup contains ${candidate.bundle.completed} finished matches, " +
                    "${candidate.bundle.wins} solo wins" + explanation)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (lanRole != LanRole.OFFLINE || session != null) {
                        transferMessage = "Finish or leave the current game before importing."
                    } else {
                        val imported = runCatching { recoveryStore.importProgress(candidate) }
                            .getOrDefault(false)
                        if (imported) {
                            matches = prefs.getInt("completed", 0)
                            wins = prefs.getInt("wins", 0)
                            val restored = recoveryStore.load()
                            session = restored.match?.game
                            activeMatchId = restored.match?.matchId.orEmpty()
                            matchStartedAtEpochMillis = restored.match?.startedAtEpochMillis ?: 0L
                            startedFromCheckpoint = restored.match != null
                            if (restored.match != null) {
                                selectedCourseId = DecisionLab.baseId(restored.match.game.board.id)
                            }
                            recoveryWarning = null
                            revision++
                            transferMessage = "Local progress imported. Keep your backup file until you have checked your records."
                        } else {
                            transferMessage = "Import failed. Your existing local progress was not replaced."
                        }
                    }
                    importPending = null
                }) { Text("Replace & import") }
            },
            dismissButton = {
                TextButton(onClick = { importPending = null }) { Text("Keep my data") }
            }
        )
    }
    if (transferMessage != null) {
        AlertDialog(
            onDismissRequest = { transferMessage = null },
            containerColor = Cream,
            title = { Text("Local backup") },
            text = { Text(transferMessage.orEmpty()) },
            confirmButton = {
                TextButton(onClick = { transferMessage = null }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun BoardCanvas(
    board: BoardDefinition,
    state: Snapshot,
    height: Dp = 315.dp,
    immersiveWorld: Boolean = false,
    boardLook: CrossroadsBoardLook = CrossroadsBoardLook.ILLUSTRATED,
    trailStyle: CrossroadsTrailStyle = CrossroadsTrailStyle.SIMPLE,
    woodlandPieces: Boolean = false,
    paintedMarkers: Boolean = false,
    topDownPreview: Boolean = false,
    routeChoiceIds: List<String> = emptyList(),
    onRouteChosen: (String) -> Unit = {},
    tokenScale: Float = 1f,
    animateTokens: Boolean = true,
    matchKey: Any? = null,
    stepMillis: Int = PresentationSpeed.COZY.stepMillis,
    focusPlayerIndex: Int = state.playerIndex,
    isTurnTransitioning: Boolean = false,
    startAtCurrent: Boolean = false,
    displayName: (String) -> String = { it },
    topOverlayPx: Float = 0f,
    bottomOverlayPx: Float = 0f,
    onTravelCue: (TabletopCue) -> Unit = {}
) {
    // The scene is data-independent: scenery and optional illustrated pawns
    // are drawn beneath the authoritative routes and numeric seat labels.
    val useOverheadArtwork = useOverheadBoardPreview(
        boardId = board.id, debug = BuildConfig.DEBUG,
        requested = topDownPreview || com.playereden.crossroads.core.DecisionLab.baseId(board.id) == CrossroadsCourse.CONVERGENCE_ID,
        illustrated = boardLook == CrossroadsBoardLook.ILLUSTRATED
    )
    val boardBackdrop = rememberOptionalCrossroadsArt(
        if (boardLook == CrossroadsBoardLook.ILLUSTRATED &&
            (!useOverheadArtwork || CourseOverheadStyle.forBoard(board.id) != CourseOverheadStyle.WOVEN))
            CrossroadsArtCatalog.backplate(board.id) else null
    )
    val brooksideV2 = rememberBrooksideV2(
        BuildConfig.DEBUG && !useOverheadArtwork &&
            boardLook == CrossroadsBoardLook.ILLUSTRATED &&
            com.playereden.crossroads.core.DecisionLab.baseId(board.id) == "woodland_brookside_quick_v01"
    )
    val environmentAtlas = rememberOptionalCrossroadsArt(
        if (useOverheadArtwork) CrossroadsArtSlot.ENVIRONMENT_ATLAS else null
    )
    val visualProfile = PublicVisualProfile.resolve(BuildConfig.DEBUG,
        trailStyle == CrossroadsTrailStyle.ARTWORK, woodlandPieces, paintedMarkers)
    val trailAtlas = rememberOptionalCrossroadsArt(
        if (boardLook == CrossroadsBoardLook.ILLUSTRATED)
            CrossroadsArtSlot.TRAIL_ATLAS else null
    )
    val effectiveTrails = effectiveTrailStyle(
        wanted = if (BuildConfig.DEBUG) trailStyle else CrossroadsTrailStyle.ARTWORK,
        illustratedBoard = boardLook == CrossroadsBoardLook.ILLUSTRATED,
        atlasPresent = trailAtlas != null
    )
    val woodlandTokenAtlas = rememberOptionalCrossroadsArt(
        if (visualProfile.woodlandPieces) CrossroadsArtSlot.TOKEN_ATLAS else null
    )
    val v2Travelers = rememberV2Travelers(BuildConfig.DEBUG && visualProfile.woodlandPieces)
    val showWoodlandTokens = visualProfile.woodlandPieces &&
        (woodlandTokenAtlas != null || v2Travelers.size == 4)
    val markerAtlas = rememberOptionalCrossroadsArt(
        if (visualProfile.illustratedMarkers &&
            boardLook == CrossroadsBoardLook.ILLUSTRATED)
            CrossroadsArtSlot.MARKER_ATLAS else null
    )
    val showPaintedMarkers = visualProfile.illustratedMarkers && markerAtlas != null &&
        boardLook == CrossroadsBoardLook.ILLUSTRATED
    // Pure, fixed overhead scenery positions are remembered per authored
    // graph; no per-frame random generation or fake game path data.
    val courseOverheadStyle = CourseOverheadStyle.forBoard(board.id)
    val wovenOverhead = useOverheadArtwork && courseOverheadStyle == CourseOverheadStyle.WOVEN
    val siblingAccents = remember(board, courseOverheadStyle, useOverheadArtwork) {
        if (useOverheadArtwork && courseOverheadStyle != null)
            CourseOverheadScenery.plan(courseOverheadStyle, board.nodes) else emptyList()
    }
    val overheadDecor = remember(board, wovenOverhead) {
        if (wovenOverhead) OverheadScenery.plan(board.nodes) else emptyList()
    }
    val environmentAccents = remember(board, overheadDecor, wovenOverhead) {
        if (wovenOverhead) WovenEnvironmentAccents.plan(board.nodes, overheadDecor)
        else emptyList()
    }
    val groundcover = remember(board, courseOverheadStyle, useOverheadArtwork, boardLook,
        overheadDecor, environmentAccents, siblingAccents) {
        if (boardLook == CrossroadsBoardLook.ILLUSTRATED && courseOverheadStyle != null) {
            WoodlandGroundcover.plan(board.nodes, courseOverheadStyle,
                overheadDecor.map { Offset(it.x,it.y) } +
                    (environmentAccents + siblingAccents).map { Offset(it.x,it.y) })
        } else emptyList()
    }
    val landscapeFootprints = remember(overheadDecor, environmentAccents, siblingAccents) {
        LandscapeComposition.plan(overheadDecor.map {
            EnvironmentAccent(it.x, it.y, EnvironmentAtlas.spriteFor(it.kind))
        } + environmentAccents + siblingAccents)
    }
    val overheadBridges = remember(board, wovenOverhead) {
        if (wovenOverhead) OverheadScenery.bridges(board.nodes) else emptyList()
    }
    val brooksideBridges = remember(board, brooksideV2.isNotEmpty()) {
        if (brooksideV2.isNotEmpty()) brooksideV2Bridges(board.nodes) else emptyList()
    }
    // The live world magnifies interactive art; the full-map inspector keeps
    // its previous compact geometry for legibility and path overview.
    val gamePieceScale = tokenScale * CrossroadsCameraPreset.tokenScale(immersiveWorld) *
        (if (immersiveWorld) 1.45f else 1.15f)
    val roadVisibilityScale = CrossroadsCameraPreset.trailScale(immersiveWorld) *
        (if (immersiveWorld) 1.45f else 1.20f)
    val nodeVisibilityScale = CrossroadsCameraPreset.markerScale(immersiveWorld)
    // Cached nearest-node spacing keeps wooden landing discs apart on dense courses.
    // The exact graph and node coordinates remain authoritative.
    val nearestSpaceSpacing = remember(board) {
        board.nodes.associate { node ->
            node.id to CrossroadsBoardSpaceGeometry.nearestSpacing(node, board.nodes)
        }
    }
    val seatImages = listOf(
        rememberOptionalCrossroadsArt(CrossroadsArtSlot.TOKEN_SEAT_1),
        rememberOptionalCrossroadsArt(CrossroadsArtSlot.TOKEN_SEAT_2),
        rememberOptionalCrossroadsArt(CrossroadsArtSlot.TOKEN_SEAT_3),
        rememberOptionalCrossroadsArt(CrossroadsArtSlot.TOKEN_SEAT_4)
    )
    // The new GameSession object resets visual positions after Rematch.
    val motion = remember(matchKey, board.id, state.players.size, animateTokens, startAtCurrent) {
        List(state.players.size) { i ->
            val node = board.node(
                if (animateTokens && !startAtCurrent) board.start else state.players[i].position
            )
            Animatable(Offset(node.x, node.y), Offset.VectorConverter)
        }
    }
    val landingGlow = remember(matchKey, board.id, state.players.size, animateTokens) {
        List(state.players.size) { Animatable(0f) }
    }
    // A separate, purely visual hop runs alongside each existing graph step.
    // It never modifies the authoritative position or movement timing.
    val hopProgress = remember(matchKey, board.id, state.players.size, animateTokens) {
        List(state.players.size) { Animatable(0f) }
    }
    val liveTravelCue by rememberUpdatedState(onTravelCue)
    val displayed = state.players.mapIndexed { i, player ->
        val path = player.traversed.toList()
        // The animation observes the rendered route history, never changes the rules engine.
        var previous by remember(matchKey, board.id, i, animateTokens, startAtCurrent) {
            mutableStateOf(if (animateTokens && !startAtCurrent) listOf(board.start) else path)
        }
        LaunchedEffect(matchKey, board.id, path, animateTokens) {
            if (!animateTokens) {
                hopProgress[i].snapTo(0f)
                motion[i].snapTo(Offset(board.node(player.position).x, board.node(player.position).y))
            } else {
                val nodes = MoveTrail.steps(previous, path)
                previous = path
                // Use brief segments along the exact route, including backwards pranks.
                for ((stepIndex, id) in nodes.withIndex()) {
                    val target = board.node(id)
                    hopProgress[i].snapTo(0f)
                    kotlinx.coroutines.coroutineScope {
                        launch {
                            hopProgress[i].animateTo(
                                1f, animationSpec = tween(durationMillis = stepMillis)
                            )
                        }
                        motion[i].animateTo(
                            Offset(target.x, target.y),
                            animationSpec = tween(durationMillis = stepMillis)
                        )
                    }
                    if (stepIndex < nodes.lastIndex) liveTravelCue(TabletopCue.STEP)
                }
                if (nodes.isNotEmpty()) {
                    liveTravelCue(TabletopCue.LAND)
                    landingGlow[i].snapTo(1f)
                    landingGlow[i].animateTo(0f, animationSpec = tween(durationMillis = 260))
                }
            }
        }
        motion[i].value
    }
    // Camera is purely visual and match-scoped. Moving it cannot move a piece,
    // change the route graph, or affect the authoritative game snapshot.
    var cameraMode by remember(matchKey, board.id, animateTokens) {
        mutableStateOf(if (animateTokens) BoardCameraMode.FOLLOW else BoardCameraMode.MANUAL)
    }
    var manualZoom by remember(matchKey, board.id, animateTokens) { mutableFloatStateOf(1f) }
    var manualTranslation by remember(matchKey, board.id, animateTokens) {
        mutableStateOf(Offset.Zero)
    }
    var canvasDimensions by remember(matchKey, board.id, animateTokens) {
        mutableStateOf(IntSize.Zero)
    }
    var lastCenteredTurn by remember(matchKey, board.id, animateTokens) {
        mutableIntStateOf(-1)
    }
    // Only re-enter follow mode once a NEW roll is ready. Never interrupt an
    // ongoing step animation or override a player's pan during that turn.
    LaunchedEffect(matchKey, board.id, state.turn, state.phase,
        isTurnTransitioning, immersiveWorld, animateTokens) {
        if (BoardFollowTurnPolicy.shouldRecenter(
                phase = state.phase,
                turn = state.turn,
                lastCenteredTurn = lastCenteredTurn,
                immersiveWorld = immersiveWorld,
                animateTokens = animateTokens,
                isTurnTransitioning = isTurnTransitioning
            )
        ) {
            cameraMode = BoardCameraMode.FOLLOW
            manualZoom = 1f
            manualTranslation = Offset.Zero
            lastCenteredTurn = state.turn
        }
    }
    val cameraSubject = focusPlayerIndex.coerceIn(displayed.indices)
    val focusPlayerName = displayName(state.players[cameraSubject].name)
    val focusRegion = board.node(state.players[cameraSubject].position).region
    val cameraDescription = "${CrossroadsCourse.title(board.id)} board. $focusPlayerName in $focusRegion."
    // The snapshot may have advanced to the next player while a piece is still
    // visibly traveling. The highlighted token follows the actual presentation.
    val highlightedSeat = if (isTurnTransitioning && animateTokens)
        cameraSubject else state.playerIndex
    val active = displayed[cameraSubject]
    val viewportWidth = canvasDimensions.width.toFloat()
    val viewportHeight = canvasDimensions.height.toFloat()
    val worldFrame = BoardWorldViewport.frame(canvasDimensions, immersiveWorld)
    val atFork = state.phase == Phase.ROUTE && focusPlayerIndex == state.playerIndex &&
        !isTurnTransitioning
    val forkNode = if (atFork) board.node(state.players[state.playerIndex].position) else null
    val forkExits = forkNode?.next?.map { dest ->
        board.node(dest).let { Offset(it.x, it.y) }
    }.orEmpty()
    val forkPreview = if (immersiveWorld && animateTokens && forkNode != null &&
        forkExits.size >= 2 && viewportWidth > 0f && viewportHeight > 0f) {
        CrossroadsCameraPreset.forkPreview(
            Offset(forkNode.x, forkNode.y), forkExits, worldFrame,
            viewportWidth, viewportHeight
        )
    } else null
    val cameraTarget = forkPreview?.focus ?: if (forkNode != null) {
        CrossroadsCameraPreset.forkAnchor(
            source = Offset(forkNode.x, forkNode.y),
            exits = forkExits,
            immersive = immersiveWorld
        )
    } else active
    val followedFocus by animateOffsetAsState(
        targetValue = cameraTarget,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "follow-board-position"
    )
    val autoZoom by animateFloatAsState(
        targetValue = when (cameraMode) {
            BoardCameraMode.FOLLOW -> {
                val preset = forkPreview?.zoom ?: CrossroadsCameraPreset.followZoom(
                    if (isTurnTransitioning && state.phase != Phase.ROLL) Phase.ROLL else state.phase,
                    state.turn, animateTokens
                )
                if (immersiveWorld) CrossroadsCameraPreset.portraitContextZoom(
                    preset, viewportWidth, viewportHeight
                ) else preset
            }
            BoardCameraMode.MANUAL -> manualZoom
        },
        animationSpec = tween(durationMillis = if (stepMillis >= 300) 520 else 330),
        label = "board-camera-zoom"
    )
    val cameraZoom = if (cameraMode == BoardCameraMode.MANUAL) manualZoom else autoZoom
    val drawWoodlandPortraits = shouldDrawWoodlandPortrait(
        artAvailable = showWoodlandTokens,
        cameraZoom = cameraZoom,
        liveWorld = immersiveWorld,
        baseDiameterPx = 22f * gamePieceScale
    )
    // The pawn is already animated along its exact path. A second spring
    // during travel adds avoidable camera lag, especially in Brisk mode.
    // Keep the spring for stationary framing and subsequent fork previews.
    val visibleFollowFocus = if (animateTokens && isTurnTransitioning &&
        cameraMode == BoardCameraMode.FOLLOW) active else followedFocus
    val focusPx = worldFrame.position(visibleFollowFocus.x, visibleFollowFocus.y)
    val desiredTranslation = when (cameraMode) {
        BoardCameraMode.FOLLOW -> Offset(
            CameraGeometry.centerTranslation(viewportWidth / 2f, focusPx.x, cameraZoom),
            CameraGeometry.centerTranslation(viewportHeight / 2f, focusPx.y, cameraZoom) +
                (CrossroadsCameraPreset.visibleFocusY(viewportHeight, topOverlayPx, bottomOverlayPx,
                    if (forkPreview != null) CrossroadsCameraPreset.FORK_PREVIEW_HEIGHT
                    else CrossroadsCameraPreset.focusHeightFraction(state.phase, immersiveWorld)) - viewportHeight / 2f)
        )
        BoardCameraMode.MANUAL -> manualTranslation
    }
    val boundedTranslation = Offset(
        CameraGeometry.boundTranslation(desiredTranslation.x, viewportWidth,
            worldFrame.left, worldFrame.right, cameraZoom),
        if (cameraMode == BoardCameraMode.FOLLOW)
            CrossroadsCameraPreset.boundFollowVertical(
                desiredTranslation.y, viewportHeight, worldFrame.top,
                worldFrame.bottom, cameraZoom, state.phase, immersiveWorld
            )
        else CrossroadsCameraPreset.boundManualVertical(desiredTranslation.y, viewportHeight,
            worldFrame.top, worldFrame.bottom, cameraZoom, topOverlayPx, bottomOverlayPx, immersiveWorld)
    )

    // Touching the focused piece or double-tapping resumes cinematic following.
    val liveViewportSize by rememberUpdatedState(canvasDimensions)
    // Match the pawn's true visual offset at the shared Start; tapping its
    // painted location should still recenter at higher zoom.
    val focusedGroup = displayed.indices.filter { index ->
        (displayed[index] - active).getDistance() < 0.012f
    }
    val focusedRank = focusedGroup.indexOf(cameraSubject)
    val focusedOffset = CrossroadsPiecePlacement.offset(
        focusedRank.coerceAtLeast(0), focusedGroup.size.coerceAtLeast(1), gamePieceScale
    )
    val focusedAnchor = worldFrame.position(active.x, active.y)
    val focusedShift = if (!immersiveWorld) CrossroadsPiecePlacement.edgeShift(
        focusedAnchor, focusedGroup.size.coerceAtLeast(1), gamePieceScale,
        viewportWidth, viewportHeight
    ) else Offset.Zero
    val paintedPawn = focusedAnchor + focusedOffset + focusedShift
    val actualTranslation = if (immersiveWorld && animateTokens &&
        cameraMode == BoardCameraMode.FOLLOW && state.phase != Phase.FINISHED &&
        topOverlayPx > 0f && bottomOverlayPx > 0f) {
        val margin = 26f * gamePieceScale * cameraZoom
        val center = Offset(viewportWidth / 2f, viewportHeight / 2f)
        val pawnScreen = center + (paintedPawn - center) * cameraZoom + boundedTranslation
        Offset(
            CrossroadsCameraPreset.revealPawn(boundedTranslation.x, pawnScreen.x,
                margin, viewportWidth - margin),
            CrossroadsCameraPreset.revealPawn(boundedTranslation.y, pawnScreen.y,
                topOverlayPx + margin, viewportHeight - bottomOverlayPx - margin)
        )
    } else boundedTranslation
    // Keep pointer handlers in sync with the final rendered camera.
    val liveTopOverlay by rememberUpdatedState(topOverlayPx)
    val liveBottomOverlay by rememberUpdatedState(bottomOverlayPx)
    val liveZoom by rememberUpdatedState(cameraZoom)
    val liveTranslation by rememberUpdatedState(actualTranslation)
    val livePieceLocation by rememberUpdatedState(paintedPawn)
    // Pointer handlers persist across Compose recompositions; keep the latest
    // legal destinations and action callback bound to the latest phase.
    val liveRouteDestinations by rememberUpdatedState(
        routeChoiceIds.mapNotNull { board.index[it] }
    )
    val liveRouteOrigin by rememberUpdatedState(
        board.index[state.players[state.playerIndex].position]
    )
    val liveRouteChosen by rememberUpdatedState(onRouteChosen)
    val density = LocalDensity.current
    val insetPx = with(density) { if (immersiveWorld) 0f else 8.dp.toPx() }
    val pieceTapRadiusPx = with(density) { 40.dp.toPx() }
    val routeTapRadiusPx = with(density) { 26.dp.toPx() }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF263D2C)),
        shape = if (immersiveWorld) androidx.compose.foundation.shape.RoundedCornerShape(0.dp)
            else MaterialTheme.shapes.medium
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(height).clipToBounds()
                .semantics {
                    contentDescription = "$cameraDescription Pinch to zoom or drag to explore. " +
                        "Accessibility actions: Recenter board or Show whole board."
                    stateDescription = if (cameraMode == BoardCameraMode.FOLLOW)
                        "Following the action" else "Exploring manually"
                    customActions = listOf(
                        CustomAccessibilityAction("Recenter board") {
                            cameraMode = if (animateTokens) BoardCameraMode.FOLLOW else BoardCameraMode.MANUAL
                            manualZoom = 1f
                            manualTranslation = Offset.Zero
                            true
                        },
                        CustomAccessibilityAction("Show whole board") {
                            cameraMode = BoardCameraMode.MANUAL
                            manualZoom = 1f
                            manualTranslation = Offset.Zero
                            true
                        }
                    )
                }
                .pointerInput(matchKey, animateTokens) {
                    detectTapGestures(
                        onDoubleTap = {
                            cameraMode = if (animateTokens) BoardCameraMode.FOLLOW else BoardCameraMode.MANUAL
                            manualZoom = 1f
                            manualTranslation = Offset.Zero
                        },
                        onTap = { tap ->
                            val routeHit = liveRouteOrigin?.let { startNode ->
                                BoardRouteHitTest.select(
                                    tap = tap,
                                    origin = startNode,
                                    destinations = liveRouteDestinations,
                                    canvas = liveViewportSize,
                                    insetPx = insetPx,
                                    zoom = liveZoom,
                                    translation = liveTranslation,
                                    touchRadiusPx = routeTapRadiusPx,
                                    immersiveWorld = immersiveWorld
                                )
                            }
                            if (routeHit != null) {
                                liveRouteChosen(routeHit)
                            } else if (animateTokens) {
                                // Preserve prior tap-to-recenter behavior outside choices.
                                val width = liveViewportSize.width.toFloat()
                                val height = liveViewportSize.height.toFloat()
                                val renderedPiece = Offset(
                                    insetPx + width / 2f +
                                        (livePieceLocation.x - width / 2f) * liveZoom +
                                        liveTranslation.x,
                                    insetPx + height / 2f +
                                        (livePieceLocation.y - height / 2f) * liveZoom +
                                        liveTranslation.y
                                )
                                if ((tap - renderedPiece).getDistance() <= pieceTapRadiusPx) {
                                    cameraMode = BoardCameraMode.FOLLOW
                                    manualTranslation = Offset.Zero
                                }
                            }
                        }
                    )
                }
                .pointerInput(matchKey, animateTokens) {
                    detectTransformGestures(panZoomLock = true) { centroid, pan, gestureZoom, _ ->
                        val wasManual = cameraMode == BoardCameraMode.MANUAL
                        val fromZoom = if (wasManual) manualZoom else liveZoom
                        val fromTranslation = if (wasManual) manualTranslation else liveTranslation
                        val nextZoom = CameraGeometry.zoom(fromZoom * gestureZoom)
                        val nextTranslation = Offset(
                            CameraGeometry.zoomAt(
                                fromTranslation.x, centroid.x - (size.width - canvasDimensions.width) / 2f,
                                canvasDimensions.width / 2f, fromZoom, nextZoom, pan.x
                            ),
                            CameraGeometry.zoomAt(
                                fromTranslation.y, centroid.y - (size.height - canvasDimensions.height) / 2f,
                                canvasDimensions.height / 2f, fromZoom, nextZoom, pan.y
                            )
                        )
                        manualZoom = nextZoom
                        manualTranslation = Offset(
                            CameraGeometry.boundTranslation(nextTranslation.x, canvasDimensions.width.toFloat(),
                                worldFrame.left, worldFrame.right, nextZoom),
                            CrossroadsCameraPreset.boundManualVertical(nextTranslation.y, canvasDimensions.height.toFloat(),
                                worldFrame.top, worldFrame.bottom, nextZoom, liveTopOverlay, liveBottomOverlay, immersiveWorld)
                        )
                        cameraMode = BoardCameraMode.MANUAL
                    }
                }
        ) {
            Canvas(
                modifier = Modifier.fillMaxSize()
                    .then(if (immersiveWorld) Modifier else Modifier.padding(8.dp))
                    .onSizeChanged { canvasDimensions = it }
                    .graphicsLayer {
                        scaleX = cameraZoom
                        scaleY = cameraZoom
                        translationX = actualTranslation.x
                        translationY = actualTranslation.y
                    }
            ) {
            val frame = BoardWorldViewport.frame(
                IntSize(size.width.toInt(), size.height.toInt()), immersiveWorld
            )
            val left = frame.left
            val top = frame.top
            val drawWidth = frame.width
            val drawHeight = frame.height
            fun position(id: String): Offset {
                val node = board.node(id)
                return Offset(left + node.x * drawWidth, top + node.y * drawHeight)
            }
            // Artwork is strictly below all navigable routes, nodes, pieces and
            // hit targets. A missing art slot preserves the tested ART-08 drawing.
            // Both use the same normalized board frame and camera transform.
            if (useOverheadArtwork && !wovenOverhead && courseOverheadStyle != null &&
                environmentAtlas != null && EnvironmentAtlas.validDimensions(environmentAtlas.width, environmentAtlas.height)) {
                drawSiblingCourseOverhead(courseOverheadStyle, siblingAccents, environmentAtlas,
                    left, top, drawWidth, drawHeight, groundcover, landscapeFootprints)
            } else if (wovenOverhead) {
                // Same graph, different VIEWPOINT: overhead trees, rock,
                // rooftops and clearings rather than a landscape horizon.
                drawOverheadWoodlandPrint(
                    nodes = board.nodes,
                    features = overheadDecor,
                    bridges = overheadBridges,
                    left = left, top = top, width = drawWidth, height = drawHeight,
                    environmentAtlas = environmentAtlas,
                    environmentAccents = environmentAccents,
                    groundcover = groundcover,
                    footprints = landscapeFootprints
                )
            } else if (brooksideV2.isNotEmpty() &&
                com.playereden.crossroads.core.DecisionLab.baseId(board.id) == "woodland_brookside_quick_v01" &&
                boardLook == CrossroadsBoardLook.ILLUSTRATED && !useOverheadArtwork) {
                drawBrooksideV2(brooksideV2, left, top, drawWidth, drawHeight,
                    brooksideBridges, minimumDeckWidth = 32f * roadVisibilityScale)
            } else if (boardBackdrop == null) {
                drawWoodlandBoardArt(
                    boardId = board.id,
                    left = left, top = top, width = drawWidth, height = drawHeight
                )
            } else {
                drawImage(
                    image = boardBackdrop,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(boardBackdrop.width, boardBackdrop.height),
                    dstOffset = IntOffset(left.toInt(), top.toInt()),
                    dstSize = IntSize(drawWidth.toInt().coerceAtLeast(1),
                        drawHeight.toInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.High
                )
            }
            // Storybook also receives quiet route-safe groundcover; overhead already draws it.
            if (!useOverheadArtwork && boardLook == CrossroadsBoardLook.ILLUSTRATED) {
                drawWoodlandGroundcover(groundcover, left, top, drawWidth, drawHeight)
            }
            // Shared warm light and quiet edge shading unify both generated
            // backplates and procedural scenery. Apply beneath gameplay ink:
            // tokens, route cues, and landing colors retain full contrast.
            if (boardLook == CrossroadsBoardLook.ILLUSTRATED && drawWidth > 0f && drawHeight > 0f) {
                val origin = Offset(left, top)
                val extent = androidx.compose.ui.geometry.Size(drawWidth, drawHeight)
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(Color(0xFFFFE6B1).copy(alpha = .12f),
                            Color.Transparent, Color(0xFF263C2B).copy(alpha = .13f)),
                        start = origin,
                        end = Offset(left + drawWidth, top + drawHeight)
                    ), topLeft = origin, size = extent
                )
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            .68f to Color.Transparent,
                            1f to Color(0xFF293522).copy(alpha = .16f)
                        ),
                        center = Offset(left + drawWidth * .5f, top + drawHeight * .5f),
                        radius = kotlin.math.sqrt(drawWidth * drawWidth + drawHeight * drawHeight) * .5f
                    ), topLeft = origin, size = extent
                )
            }
            // Region names make the fixed course easier to learn between matches.
            drawIntoCanvas { canvas ->
                val labelPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    this.color = android.graphics.Color.rgb(110, 99, 79)
                    textSize = 12f
                    isFakeBoldText = true
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                if (DecisionLab.baseId(board.id) == CrossroadsCourse.REGIONAL_ID) {
                    listOf("VILLAGE" to .06f, "FOREST" to .47f, "MEADOW" to .76f)
                        .forEach { (label, y) ->
                            canvas.nativeCanvas.drawText(label, left + .50f * drawWidth,
                                top + y * drawHeight, labelPaint)
                        }
                } else {
                    listOf("MEADOW", "FOREST", "VILLAGE").forEachIndexed { index, label ->
                        canvas.nativeCanvas.drawText(label, left + (0.2f + index * 0.29f) * drawWidth, top + 8f, labelPaint)
                    }
                }
            }
            // Longer authored courses have more route nodes in the same viewport.
            // Reduce plain-node and trail thickness just for this dense atlas.
            val denseBoard = board.nodes.size >= 100
            // Shared board geography never changes with the event seed.
            // Paint the complete terrain contact bed BEFORE any road surfaces.
            // Per-edge shadowing on top of a previous edge made joins look taped.
            // A shared, low-contrast earth shoulder connects the entire network.
            if (boardLook == CrossroadsBoardLook.ILLUSTRATED &&
                effectiveTrails == CrossroadsTrailStyle.ARTWORK && trailAtlas != null) {
                val shoulder = (if (denseBoard) 24f else 28f) * roadVisibilityScale
                board.nodes.forEach { node ->
                    val from = position(node.id)
                    node.next.forEach { dest ->
                        val to = position(dest)
                        drawLine(Color(0xFF435333).copy(alpha = .16f), from, to,
                            strokeWidth = shoulder, cap = StrokeCap.Round)
                        val contact = Offset(0f, 1.8f * roadVisibilityScale)
                        drawLine(Color(0xFF493B27).copy(alpha = .20f),
                            from + contact, to + contact,
                            strokeWidth = shoulder * .86f, cap = StrokeCap.Round)
                    }
                }
            }
            board.nodes.forEach { node ->
                val from = position(node.id)
                node.next.forEach { dest ->
                    val route = when {
                        board.node(dest).route != "neutral" -> board.node(dest).route
                        node.route != "neutral" -> node.route
                        else -> "neutral"
                    }
                    if (effectiveTrails == CrossroadsTrailStyle.ARTWORK && trailAtlas != null &&
                        (immersiveWorld || useOverheadArtwork) && boardLook == CrossroadsBoardLook.ILLUSTRATED) {
                        // BETA-FEEL-01: raised carved paths give the live board tactile depth.
                        // Render at Canvas resolution, not from a stretched texture.
                        // Original coordinates, route colors and tap hit geometry stay identical.
                        // V2 QA: matte woodland paths instead of raised railway-like rails.
                        // Release and classic map continue using their existing treatment.
                        if (BuildConfig.DEBUG) {
                            drawCrossroadsEarthenTrail(from, position(dest), route,
                                denseBoard, roadVisibilityScale)
                        } else {
                            drawCrossroadsCarvedTrail(from, position(dest), route,
                                denseBoard, roadVisibilityScale)
                        }
                    } else if (effectiveTrails == CrossroadsTrailStyle.ARTWORK && trailAtlas != null) {
                        // Storybook overview retains its older atlas for A/B review.
                        drawCrossroadsIllustratedTrail(
                            from = from,
                            to = position(dest),
                            route = route,
                            dense = denseBoard,
                            atlas = trailAtlas,
                            visibilityScale = roadVisibilityScale
                        )
                    } else {
                        drawCrossroadsTrail(
                            from = from,
                            to = position(dest),
                            route = route,
                            dense = denseBoard,
                            printed = effectiveTrails == CrossroadsTrailStyle.PRINTED,
                            visibilityScale = roadVisibilityScale
                        )
                    }
                }
            }
            // Finish the earthen trails at real graph junctions instead of letting
            // multiple painted endcaps pile up into an accidental timber star.
            // Draw BELOW the existing symbols and pawns; this has no effect on
            // route geometry, node counts, or pointer hit testing.
            if (immersiveWorld && boardLook == CrossroadsBoardLook.ILLUSTRATED &&
                effectiveTrails == CrossroadsTrailStyle.ARTWORK && trailAtlas != null
            ) {
                board.nodes.forEach { node ->
                    if (CrossroadsJunctionHubGeometry.eligible(
                            kind = node.kind,
                            immersive = immersiveWorld,
                            illustrated = true,
                            paintedRoad = true
                        )
                    ) {
                        val radius = CrossroadsJunctionHubGeometry.radius(
                            nearestNodeSpacing =
                                nearestSpaceSpacing[node.id] ?: Float.POSITIVE_INFINITY,
                            worldSide = drawWidth,
                            denseCourse = denseBoard
                        )
                        drawCrossroadsEarthenJunction(position(node.id), radius)
                    }
                }
            }
            board.nodes.forEach { node ->
                val center = position(node.id)
                val color = when (node.kind) {
                    "fork" -> Color(0xFFD7AB50)
                    "event" -> when (node.eventPool) {
                        "hazard" -> Color(0xFFC28D43)
                        "shelter" -> Color(0xFF709973)
                        "mischief" -> Color(0xFF9B80AB)
                        else -> Color(0xFF8B9F7B)
                    }
                    "start" -> Forest
                    "finish" -> Color(0xFFB47E40)
                    else -> Color(0xFFFDF8E9)
                }
                val nominalRadius = (when {
                    node.kind == "fork" -> if (denseBoard) 11f else 12f
                    node.kind == "start" || node.kind == "finish" -> 13f
                    denseBoard && node.kind == "plain" -> 4.75f
                    denseBoard && node.kind == "event" -> 6.25f
                    else -> 7f
                }) * nodeVisibilityScale * (if (immersiveWorld) {
                    when (node.kind) {
                        "event" -> 1.8f
                        "fork" -> 1.5f
                        "start", "finish" -> 1.4f
                        else -> 1.5f
                    }
                } else 1.2f)
                // Keep details legible at wide zoom without covering neighboring spaces.
                // Screen-space floors are subordinate to actual authored node spacing.
                val spacingPx = (nearestSpaceSpacing[node.id] ?: Float.POSITIVE_INFINITY) * drawWidth
                val minimumScreenRadius = when (node.kind) {
                    "fork", "start", "finish" -> 12.dp.toPx()
                    "event" -> 10.dp.toPx()
                    else -> 7.dp.toPx()
                }
                val readableRadius = maxOf(nominalRadius,
                    minimumScreenRadius / cameraZoom.coerceAtLeast(.1f))
                val radius = minOf(readableRadius, (spacingPx * .34f).coerceAtLeast(2f))
                // Ground the medallions in the same warm material as the road.
                // Limit contact footprint to the authored nearest-space budget.
                if (boardLook == CrossroadsBoardLook.ILLUSTRATED &&
                    effectiveTrails == CrossroadsTrailStyle.ARTWORK && trailAtlas != null &&
                    node.kind != "plain" && node.kind != "merge") {
                    val contactRadius = minOf(radius * 1.18f,
                        (spacingPx * .42f).coerceAtLeast(2f))
                    drawCircle(Color(0xFF493B27).copy(alpha = .28f),
                        radius = contactRadius, center = center + Offset(0f, radius * .13f))
                }
                // VISUAL-83: Start and Finish feel like physical sockets for
                // the travelers, not two ordinary dots. Shared graph centers
                // and the original S/F labels remain authoritative.
                if (immersiveWorld &&
                    boardLook == CrossroadsBoardLook.ILLUSTRATED &&
                    (node.kind == "start" || node.kind == "finish")) {
                    drawCarvedStartFinishBase(
                        center = center,
                        radius = CarvedWaypointGeometry.socketRadius(
                            baseRadius = radius * 1.1f,
                            neighborDistanceNormalized =
                                nearestSpaceSpacing[node.id] ?: Float.POSITIVE_INFINITY,
                            worldSide = drawWidth
                        ),
                        isFinish = node.kind == "finish"
                    )
                }
                // The painted artwork is purely decorative. Unknown nodes,
                // start/finish, and missing art retain the exact old marker.
                val paintedType = if (showPaintedMarkers)
                    woodlandMarkerFor(node.kind, node.eventPool) else null
                if (paintedType != null && markerAtlas != null) {
                    drawCrossroadsPaintedMarker(center, radius, paintedType, markerAtlas)
                    if (node.kind == "fork") {
                        // Keep the authored "?" semantic label visible without
                        // covering the actual fork icon inside the medallion.
                        val labelAt = center + Offset(radius * 0.59f, radius * 0.62f)
                        drawCircle(Forest, radius = radius * 0.45f, center = labelAt)
                        drawCircle(Color(0xFFF8EDCF), radius = radius * 0.45f,
                            center = labelAt,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f))
                        drawIntoCanvas { canvas ->
                            val paint = android.graphics.Paint().apply {
                                isAntiAlias = true
                                this.color = android.graphics.Color.WHITE
                                textSize = radius * .71f
                                isFakeBoldText = true
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                            val baseline = labelAt.y - (paint.ascent() + paint.descent()) / 2f
                            canvas.nativeCanvas.drawText("?", labelAt.x, baseline, paint)
                        }
                    }
                } else {
                    // Preserve old shapes as the QA comparison and art fallback.
                    if (node.kind == "finish") {
                        drawCircle(Color(0xFFFFE8B6).copy(alpha = 0.55f),
                            radius = 22f, center = center)
                        drawCircle(Color(0xFFAC7C3B).copy(alpha = 0.77f),
                            radius = 18f, center = center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f))
                    } else if (node.kind == "start") {
                        drawCircle(Color(0xFFDEE9D5).copy(alpha = 0.56f),
                            radius = 19f, center = center)
                        drawCircle(Forest.copy(alpha = 0.48f),
                            radius = 16.5f, center = center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f))
                    }
                    // Carved landing spaces are physical-looking board pieces.
                    // Preserve the compact full-map overview and classic appearance.
                    if (immersiveWorld &&
                        boardLook == CrossroadsBoardLook.ILLUSTRATED &&
                        (node.kind == "plain" || node.kind == "merge")
                    ) {
                        // The tactile shadow extends 1.5 radii from the center.
                        // Keep that footprint inside half the nearest node spacing.
                        val diskRadius = minOf(radius * 1.2f, (spacingPx * .30f).coerceAtLeast(2f))
                        drawCrossroadsTactileSpace(center, diskRadius)
                    } else {
                        when (effectiveTrails) {
                            CrossroadsTrailStyle.ARTWORK -> if (trailAtlas != null) {
                                drawCrossroadsIllustratedJunction(center, radius, trailAtlas)
                            }
                            CrossroadsTrailStyle.PRINTED -> {
                                drawCircle(Color(0xFF334C3C).copy(alpha = 0.66f),
                                    radius = radius + 3.2f, center = center)
                                drawCircle(Color(0xFFF7EBD2),
                                    radius = radius + 1.8f, center = center)
                            }
                            CrossroadsTrailStyle.SIMPLE -> Unit
                        }
                        drawCircle(color, radius, center)
                        drawCircle(Color(0xFF9E896B), radius, center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.3f))
                    }
                    if (node.kind == "fork" || node.kind == "start" || node.kind == "finish") {
                        drawIntoCanvas { canvas ->
                            val label = when (node.kind) { "fork" -> "?"; "start" -> "S"; else -> "F" }
                            val paint = android.graphics.Paint().apply {
                                isAntiAlias = true
                                // Dark ink on the gold/brown markers; cream on the green Start.
                                this.color = if (node.kind == "start")
                                    android.graphics.Color.rgb(255, 248, 225)
                                else android.graphics.Color.rgb(37, 29, 20)
                                textSize = radius * .85f
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                            val baseline = center.y - (paint.ascent() + paint.descent()) / 2f
                            canvas.nativeCanvas.drawText(label, center.x, baseline, paint)
                        }
                    }
                }
            }
            // Quietly trace each player's actual chosen journey.
            state.players.forEachIndexed { playerIndex, player ->
                val trail = PlayerColors[playerIndex].copy(alpha = 0.50f)
                player.traversed.zipWithNext().forEach { (from, to) ->
                    drawLine(trail, position(from), position(to), strokeWidth = 3f, cap = StrokeCap.Round)
                }
            }
            // Route highlights are ONLY for the current legal human choice.
            // These interactive signs follow the original graph edges exactly;
            // they do not invent paths or displace scenic artwork.
            if (routeChoiceIds.isNotEmpty() && state.phase == Phase.ROUTE &&
                !isTurnTransitioning) {
                val start = position(state.players[state.playerIndex].position)
                drawCircle(
                    Color(0xFFFFEAC0).copy(alpha = 0.88f),
                    radius = if (immersiveWorld) 30f else 17f,
                    center = start,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = if (immersiveWorld) 3.8f else 2.8f
                    )
                )
                routeChoiceIds.forEach { candidate ->
                    val end = position(candidate)
                    val ring = when (board.node(candidate).route) {
                        "risky" -> Color(0xFFAE773B)
                        "mischief" -> Color(0xFF8A6D9B)
                        else -> Color(0xFF4A7650)
                    }
                    // Painted map comes first. Only emphasize the first part
                    // of an available branch: no opaque UI tape across scenery.
                    val (cueStart, cueEnd) = BoardRouteHitTest.cueSegment(start, end)
                    val outlineWidth = if (immersiveWorld) 16f else 7.5f
                    val colorWidth = if (immersiveWorld) 6.5f else 3f
                    drawLine(Color(0xFFF5E9C8).copy(alpha = 0.72f),
                        cueStart, cueEnd, strokeWidth = outlineWidth,
                        cap = StrokeCap.Round)
                    drawLine(ring.copy(alpha = 0.93f),
                        cueStart, cueEnd, strokeWidth = colorWidth,
                        cap = StrokeCap.Round)
                    drawCircle(Color(0xFFFFF7DD),
                        radius = if (immersiveWorld) 25f else 15f,
                        center = end,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = if (immersiveWorld) 4.8f else 3f
                        ))
                    drawCircle(ring,
                        radius = if (immersiveWorld) 21f else 12f,
                        center = end,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = if (immersiveWorld) 3.8f else 2.4f
                        ))
                }
            }
            // Use animated on-screen coordinates to spread clustered tokens.
            // Snapshot positions can already be several spaces ahead mid-animation.
            // Draw the active/moving traveler last so overlapping neighbors cannot
            // obscure its seat number. Cluster offsets still use original seat order.
            val pawnDrawOrder = state.players.indices.filter { it != highlightedSeat } +
                state.players.indices.filter { it == highlightedSeat }
            pawnDrawOrder.forEach { i ->
                val group = displayed.indices.filter { index ->
                    (displayed[index] - displayed[i]).getDistance() < 0.012f
                }
                val rank = group.indexOf(i)
                val offset = CrossroadsPiecePlacement.offset(rank, group.size, gamePieceScale)
                val anchor = Offset(left + displayed[i].x * drawWidth,
                    top + displayed[i].y * drawHeight)
                // Full-map/compact view only: keep a shared cluster visible,
                // without pulling live travelers off their authored trail.
                val shift = if (!immersiveWorld) {
                    val clusterAnchor = group.map { displayed[it] }.let { points ->
                        Offset(left + points.map { it.x }.average().toFloat() * drawWidth,
                            top + points.map { it.y }.average().toFloat() * drawHeight)
                    }
                    CrossroadsPiecePlacement.edgeShift(clusterAnchor, group.size,
                        gamePieceScale, size.width, size.height)
                } else Offset.Zero
                val marker = anchor + offset + shift - Offset(0f,
                    BoardMotionAccent.hopOffsetPx(hopProgress[i].value, gamePieceScale))
                val highlighted = i == highlightedSeat
                // Besides the end-of-move ripple, gently signal EACH actual
                // authored space as the character hops onto it. No additional
                // animation clock or movement delay is introduced.
                val stepContact = BoardMotionAccent.stepContactPulse(
                    hopProgress[i].value,
                    animateTokens && hopProgress[i].isRunning
                )
                val landingStrength = maxOf(landingGlow[i].value, stepContact)
                val tokenRadius = (if (highlighted) 12.5f else 11f) *
                    gamePieceScale * BoardMotionAccent.arrivalScale(landingStrength)
                if (landingStrength > 0.001f) {
                    val alpha = BoardMotionAccent.arrivalRippleAlpha(landingStrength)
                    drawCircle(
                        Color(0xFFFFF4D7).copy(alpha = alpha),
                        radius = tokenRadius * (1.65f + (1f - landingStrength) * 0.9f),
                        center = marker,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 4.3f * gamePieceScale
                        )
                    )
                    drawCircle(
                        PlayerColors[i].copy(alpha = alpha * 0.65f),
                        radius = tokenRadius * (1.98f + (1f - landingStrength) * 0.8f),
                        center = marker,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 2.1f * gamePieceScale
                        )
                    )
                }
                drawCrossroadsPiece(
                    center = marker,
                    radius = tokenRadius,
                    seatColor = PlayerColors[i],
                    highlighted = highlighted,
                    traveling = highlighted && isTurnTransitioning
                )
                // Local art lives only inside this token's colored/rimmed seat.
                // Game-state positions, seat index, and readable number stay authoritative.
                if (drawWoodlandPortraits && i < 4 && (v2Travelers.size == 4 || woodlandTokenAtlas != null)) {
                    val v2 = v2Travelers.getOrNull(i)
                    val image = v2 ?: requireNotNull(woodlandTokenAtlas)
                    val diameter = (tokenRadius * if (v2 != null) 2.35f else 1.88f).toInt().coerceAtLeast(1)
                    drawImage(
                        image = image,
                        srcOffset = if (v2 != null) IntOffset.Zero else IntOffset(i * 128, 0),
                        srcSize = if (v2 != null) IntSize(image.width, image.height) else IntSize(128, 128),
                        dstOffset = IntOffset(
                            (marker.x - diameter / 2f).toInt(),
                            (marker.y - diameter / 2f).toInt()
                        ),
                        dstSize = IntSize(diameter, diameter),
                        filterQuality = FilterQuality.Medium
                    )
                    // A separate number medallion lets the character remain visible.
                    val numberAt = marker + Offset(tokenRadius * 0.58f, tokenRadius * 0.62f)
                    drawCircle(
                        color = Color(0xFF35553E), radius = tokenRadius * 0.59f,
                        center = numberAt
                    )
                    drawCircle(
                        color = Color(0xFFF7F0DE), radius = tokenRadius * 0.59f,
                        center = numberAt,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 1.4f * gamePieceScale
                        )
                    )
                } else {
                    seatImages.getOrNull(i)?.let { art ->
                        val diameter = (tokenRadius * 1.35f).toInt().coerceAtLeast(1)
                        drawImage(
                            image = art,
                            srcSize = IntSize(art.width, art.height),
                            dstOffset = IntOffset(
                                (marker.x - diameter / 2f).toInt(),
                                (marker.y - diameter / 2f).toInt()
                            ),
                            dstSize = IntSize(diameter, diameter),
                            filterQuality = FilterQuality.Medium
                        )
                    }
                }
                val numberX = if (drawWoodlandPortraits) marker.x + tokenRadius * 0.58f
                    else marker.x
                val numberY = if (drawWoodlandPortraits) marker.y + tokenRadius * 0.62f
                    else marker.y
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = (if (drawWoodlandPortraits) 9.4f else 12f) * gamePieceScale
                        isAntiAlias = true
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        setShadowLayer(1.6f, 0f, 0.6f,
                            android.graphics.Color.argb(110, 40, 34, 24))
                    }
                    canvas.nativeCanvas.drawText("${i + 1}", numberX,
                        numberY + (if (drawWoodlandPortraits) 3.2f else 4f) * gamePieceScale,
                        paint)
                }
            }
            }
            // VISUAL-82: the static slim wooden board edge sits OUTSIDE the
            // camera transform. It frames the illustrated world like a
            // tabletop game without moving routes or intercepting gestures.
            if (immersiveWorld) {
                TabletopBoardRim()
            }
            // A conventional game-camera control floats above the world.
            // It never changes engine state, route selection, or saved matches.
            if (immersiveWorld && animateTokens) {
                Surface(
                    onClick = {
                        cameraMode = BoardCameraMode.FOLLOW
                        manualZoom = 1f
                        manualTranslation = Offset.Zero
                    },
                    modifier = Modifier.align(Alignment.TopEnd)
                        .padding(top = if (height < 440.dp) 94.dp else 116.dp, end = 12.dp)
                        .size(48.dp)
                        .semantics { contentDescription = "Follow active player" },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = Color(0xEA233B2B),
                    border = androidx.compose.foundation.BorderStroke(
                        1.5.dp, Color(0xFFE7D3A4)
                    ),
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("⌖", color = Color(0xFFF8EED7),
                            fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

        }
    }
}
