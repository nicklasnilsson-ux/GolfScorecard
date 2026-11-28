package com.nicnil.golfscorecard

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DistanceScreen(
    course: CourseSetup,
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
    val holeLine = course.holeLineFor(holeIndex)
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
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Avstånd till green")
                        Text(
                            text = "Slinga ${course.name}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = { BackButton(onBack) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HoleSelector(course, holeIndex, onHoleChange)

            if (green == null) {
                StatusText("Det finns ingen greenposition för det här hålet.")
            } else {
                DistanceCard(distances)
            }

            when (status) {
                LocationStatus.NoPermission, LocationStatus.ApproximateOnly -> {
                    StatusText(
                        if (status == LocationStatus.NoPermission) {
                            "Appen behöver din exakta plats för att mäta avståndet till green. " +
                                "Platsen används bara medan den här vyn är öppen."
                        } else {
                            "Appen har bara tillgång till ungefärlig plats, vilket är för grovt för att mäta " +
                                "avstånd. Tillåt exakt plats."
                        }
                    )
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tillåt platsåtkomst", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                LocationStatus.Disabled -> {
                    StatusText("Platstjänster är avstängda i telefonen. Slå på dem för att mäta avstånd.")
                    Button(
                        onClick = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Öppna platsinställningar", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                LocationStatus.Searching -> StatusText("Söker GPS-position …")
                is LocationStatus.Active -> {
                    val accuracy = status.fix.accuracyMeters?.roundToInt()
                    val offCourse = distances != null && distances.direct.center > OFF_COURSE_METERS
                    StatusText(
                        buildString {
                            append(if (accuracy != null) "GPS-noggrannhet ±$accuracy m" else "GPS-position hittad")
                            if (offCourse) append(" · Du verkar inte vara på banan just nu.")
                        }
                    )
                }
            }

            val features = mapFeatures
            if (green != null && holeLine != null && features != null) {
                HoleMap(
                    features = features,
                    holeLine = holeLine,
                    green = green,
                    player = fix,
                    measurePoint = measurePoint,
                    playerToPointLabel = playerToPoint?.let { "$it m" },
                    pointToGreenLabel = pointToGreen?.let { "$it m" },
                    onMeasurePoint = { measurePoint = it },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .heightIn(min = 200.dp)
                )
                MeasureInfo(
                    hasPoint = measurePoint != null,
                    playerToPoint = playerToPoint,
                    pointToGreen = pointToGreen,
                    onClear = { measurePoint = null }
                )
            } else {
                Box(modifier = Modifier.weight(1f))
            }

            Text(
                text = "Kartdata: © OpenStreetMap-bidragsgivare",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HoleSelector(course: CourseSetup, holeIndex: Int, onHoleChange: (Int) -> Unit) {
    val holeNumber = holeIndex + 1
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(
            onClick = { onHoleChange(holeIndex - 1) },
            enabled = holeIndex > 0,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Föregående hål")
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics {
                    heading()
                    contentDescription = "Hål $holeNumber, index ${course.holeStrokeIndex[holeIndex]}, " +
                        "par ${course.parPerHole[holeIndex]}"
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Hål $holeNumber",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Index ${course.holeStrokeIndex[holeIndex]} - Par ${course.parPerHole[holeIndex]}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        FilledTonalIconButton(
            onClick = { onHoleChange(holeIndex + 1) },
            enabled = holeIndex < course.holeCount - 1,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Nästa hål")
        }
    }
}

/** Fram, mitt och bak längs hålet; fågelvägen visas under när den skiljer sig. */
@Composable
private fun DistanceCard(distances: HoleDistances?) {
    fun meters(value: Int?) = value?.toString() ?: "–"
    val along = distances?.alongHole
    val direct = distances?.direct
    val showDirect = along != null && direct != null &&
        along.center - direct.center >= SHOW_DIRECT_DIFFERENCE_METERS
    val onHighlight = GolfTheme.accent.onHighlight
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = GolfTheme.accent.highlight),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                EdgeDistance("Fram", meters(along?.front), Modifier.weight(1f))
                Column(
                    modifier = Modifier.weight(1.4f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Mitt", color = onHighlight, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${meters(along?.center)} m",
                        color = onHighlight,
                        fontSize = 48.sp,
                        lineHeight = 54.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                EdgeDistance("Bak", meters(along?.back), Modifier.weight(1f))
            }
            Text(
                text = if (showDirect) "Längs hålet · fågelvägen ${direct!!.center} m" else "Längs hålet",
                color = onHighlight.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun EdgeDistance(label: String, value: String, modifier: Modifier = Modifier) {
    val onHighlight = GolfTheme.accent.onHighlight
    Column(modifier = modifier.padding(bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = onHighlight, style = MaterialTheme.typography.titleMedium)
        Text("$value m", color = onHighlight, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MeasureInfo(hasPoint: Boolean, playerToPoint: Int?, pointToGreen: Int?, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (!hasPoint) {
                "Tryck på kartan för att mäta till en punkt."
            } else {
                listOfNotNull(
                    playerToPoint?.let { "Till punkten $it m" },
                    pointToGreen?.let { "punkten → green $it m" }
                ).joinToString(" · ")
            },
            fontSize = 17.sp,
            fontWeight = if (hasPoint) FontWeight.SemiBold else FontWeight.Normal,
            color = if (hasPoint) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (hasPoint) {
            TextButton(onClick = onClear) {
                Text("Rensa", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(
        text = text,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    )
}
