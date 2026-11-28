package com.nicnil.golfscorecard

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicnil.golfscorecard.ui.theme.GolfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Avstånd längre än så här tyder på att man inte är på banan. */
private const val OFF_COURSE_METERS = 1_500

/** Fågelvägen visas när den skiljer sig minst så här mycket från avståndet längs hålet. */
private const val SHOW_DIRECT_DIFFERENCE_METERS = 5

private val PanelWidth = 96.dp
private val ChipColor = Color(0xC71A1B21)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DistanceScreen(
    course: CourseSetup,
    tee: String,
    holeIndex: Int,
    onHoleChange: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var permissionVersion by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionVersion++ }
    val status = rememberLocationStatus(permissionVersion)
    val mapFeatures by produceState<List<MapFeature>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { CourseMapData.load(context.applicationContext) }
    }

    // Håll skärmen tänd medan avstånden visas.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val green = course.greenFor(holeIndex)
    val holeLine = course.holeLineFor(holeIndex, tee)
    val fix = (status as? LocationStatus.Active)?.fix
    val distances = if (fix != null && green != null) holeDistances(fix.position, green, holeLine) else null

    var measurePoint by remember { mutableStateOf<LatLng?>(null) }
    LaunchedEffect(holeIndex) { measurePoint = null }
    val playerToPoint = measurePoint?.let { point -> fix?.let { distanceMeters(it.position, point).roundToInt() } }
    val pointToGreen = measurePoint?.let { point ->
        green?.let { g ->
            (if (holeLine != null) distanceAlongHole(point, holeLine, g.center) else distanceMeters(point, g.center))
                .roundToInt()
        }
    }

    Scaffold(
        topBar = {
            // Tillbaka till vänster, hålinfo i mitten och båda bläddringsknapparna tillsammans till höger.
            TopAppBar(
                title = { HoleTitle(course, holeIndex, tee) },
                navigationIcon = { BackButton(onBack) },
                actions = { HoleNavigation(course, holeIndex, onHoleChange) }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val features = mapFeatures
            if (green != null && holeLine != null && features != null) {
                HoleMap(
                    features = features,
                    holeLine = holeLine,
                    green = green,
                    tees = course.teesFor(holeIndex),
                    selectedTee = tee,
                    player = fix,
                    measurePoint = measurePoint,
                    playerToPointLabel = playerToPoint?.let { "$it m" },
                    pointToGreenLabel = pointToGreen?.let { "$it m" },
                    onMeasurePoint = { measurePoint = it },
                    modifier = Modifier.fillMaxSize(),
                    // Hålet placeras bredvid panelen och ovanför etiketterna i nederkanten.
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = 12.dp,
                        end = PanelWidth + 20.dp,
                        bottom = 52.dp
                    )
                )
            } else if (green == null || holeLine == null) {
                Text(
                    "Det finns ingen bandata för det här hålet.",
                    fontSize = 18.sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    textAlign = TextAlign.Center
                )
            }

            if (green != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DistancePanel(distances?.alongHole)
                    val along = distances?.alongHole
                    val direct = distances?.direct
                    if (along != null && direct != null &&
                        along.center - direct.center >= SHOW_DIRECT_DIFFERENCE_METERS
                    ) {
                        MapChip("Fågelvägen ${direct.center} m")
                    }
                }
            }

            // Nederkant: GPS-läge till vänster, mätning till höger, källhänvisning.
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (status) {
                    LocationStatus.Searching -> MapChip("Söker GPS …")
                    is LocationStatus.Active -> {
                        val accuracy = status.fix.accuracyMeters?.roundToInt()
                        val offCourse = distances != null && distances.direct.center > OFF_COURSE_METERS
                        MapChip(
                            when {
                                offCourse -> "Inte på banan"
                                accuracy != null -> "GPS ±$accuracy m"
                                else -> "GPS"
                            }
                        )
                    }
                    else -> Unit
                }
                Box(modifier = Modifier.weight(0.01f))
                if (measurePoint != null) {
                    val spoken = listOfNotNull(
                        playerToPoint?.let { "Till punkten $it meter" },
                        pointToGreen?.let { "punkten till green $it meter" }
                    ).joinToString(", ")
                    MapChip(
                        text = "Rensa mätning",
                        onClick = { measurePoint = null },
                        description = "$spoken. Rensa mätning.",
                        modifier = Modifier.weight(1f, fill = false)
                    )
                } else if (status is LocationStatus.Active) {
                    MapChip("Tryck på kartan för att mäta", modifier = Modifier.weight(1f, fill = false))
                }
            }
            Text(
                text = "© OpenStreetMap",
                fontSize = 10.sp,
                color = Color(0xB3000000),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 2.dp)
                    .semantics { contentDescription = "Kartdata från OpenStreetMap-bidragsgivare" }
            )

            // Tillstånd och avstängd plats visas som ett kort över kartans nederdel.
            if (status == LocationStatus.NoPermission || status == LocationStatus.ApproximateOnly ||
                status == LocationStatus.Disabled
            ) {
                LocationPrompt(
                    status = status,
                    onRequestPermission = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onOpenSettings = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun HoleTitle(course: CourseSetup, holeIndex: Int, tee: String) {
    val holeNumber = holeIndex + 1
    val length = course.lengthFor(holeIndex, tee)
    Column(
        modifier = Modifier
            .padding(start = 4.dp)
            .clearAndSetSemantics {
                heading()
                contentDescription = "Hål $holeNumber, par ${course.parPerHole[holeIndex]}, " +
                    "index ${course.holeStrokeIndex[holeIndex]}" +
                    (length?.let { ", $it meter från tee $tee" } ?: "")
            }
    ) {
        Text("Hål $holeNumber", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = "Par ${course.parPerHole[holeIndex]} · Index ${course.holeStrokeIndex[holeIndex]}" +
                (length?.let { " · $it m från $tee" } ?: ""),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun HoleNavigation(course: CourseSetup, holeIndex: Int, onHoleChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.padding(end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalIconButton(onClick = { onHoleChange(holeIndex - 1) }, enabled = holeIndex > 0) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Föregående hål")
        }
        FilledTonalIconButton(
            onClick = { onHoleChange(holeIndex + 1) },
            enabled = holeIndex < course.holeCount - 1
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Nästa hål")
        }
    }
}

/** Bak, mitt och fram staplade i samma ordning som på kartan (green överst). */
@Composable
private fun DistancePanel(distances: GreenDistances?) {
    fun meters(value: Int?) = value?.toString() ?: "–"
    val onHighlight = GolfTheme.accent.onHighlight
    val divider = onHighlight.copy(alpha = 0.3f)
    Card(
        modifier = Modifier
            .widthIn(min = PanelWidth)
            .width(IntrinsicSize.Max)
            .clearAndSetSemantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = if (distances == null) {
                    "Avstånd till green saknas"
                } else {
                    "Längs hålet: mitten ${distances.center} meter, framkant ${distances.front} meter, " +
                        "bakkant ${distances.back} meter"
                }
            },
        colors = CardDefaults.cardColors(containerColor = GolfTheme.accent.highlight.copy(alpha = 0.94f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PanelValue("Bak", meters(distances?.back), 24.sp)
            HorizontalDivider(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = divider)
            PanelValue("Mitt", meters(distances?.center), 36.sp)
            HorizontalDivider(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = divider)
            PanelValue("Fram", meters(distances?.front), 24.sp)
            Text("meter", color = onHighlight.copy(alpha = 0.8f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun PanelValue(label: String, value: String, size: androidx.compose.ui.unit.TextUnit) {
    val onHighlight = GolfTheme.accent.onHighlight
    Text(label, color = onHighlight.copy(alpha = 0.85f), fontSize = 13.sp)
    Text(value, color = onHighlight, fontSize = size, lineHeight = size, fontWeight = FontWeight.Bold, maxLines = 1)
}

@Composable
private fun MapChip(
    text: String,
    onClick: (() -> Unit)? = null,
    description: String? = null,
    modifier: Modifier = Modifier
) {
    val chipModifier = if (description != null) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
    }
    val content: @Composable () -> Unit = {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = chipModifier, shape = RoundedCornerShape(50), color = ChipColor,
            contentColor = Color.White, content = content)
    } else {
        Surface(modifier = chipModifier, shape = RoundedCornerShape(50), color = ChipColor,
            contentColor = Color.White, content = content)
    }
}

@Composable
private fun LocationPrompt(
    status: LocationStatus,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = when (status) {
                    LocationStatus.Disabled ->
                        "Platstjänster är avstängda i telefonen. Slå på dem för att mäta avstånd."
                    LocationStatus.ApproximateOnly ->
                        "Appen har bara tillgång till ungefärlig plats, vilket är för grovt för att mäta avstånd. " +
                            "Tillåt exakt plats."
                    else ->
                        "Appen behöver din exakta plats för att mäta avståndet till green. " +
                            "Platsen används bara medan den här vyn är öppen."
                },
                fontSize = 17.sp,
                lineHeight = 24.sp
            )
            Button(
                onClick = if (status == LocationStatus.Disabled) onOpenSettings else onRequestPermission,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (status == LocationStatus.Disabled) "Öppna platsinställningar" else "Tillåt platsåtkomst",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
