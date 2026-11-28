package com.nicnil.golfscorecard

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicnil.golfscorecard.ui.theme.GolfTheme
import kotlin.math.roundToInt

/** Avstånd längre än så här tyder på att man inte är på banan. */
private const val OFF_COURSE_METERS = 1_500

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

    // Håll skärmen tänd medan avstånden visas.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val holeNumber = holeIndex + 1
    val green = course.greenFor(holeIndex)
    val distances = (status as? LocationStatus.Active)?.let { green?.distancesFrom(it.fix.position) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hålväljare.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { onHoleChange(holeIndex - 1) },
                    enabled = holeIndex > 0,
                    modifier = Modifier.size(56.dp)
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
                        style = MaterialTheme.typography.headlineMedium,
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
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Nästa hål")
                }
            }

            if (green == null) {
                StatusText("Det finns ingen greenposition för det här hålet.")
            } else {
                DistanceCard(distances)
            }

            when (status) {
                LocationStatus.NoPermission, LocationStatus.ApproximateOnly -> {
                    StatusText(
                        if (status == LocationStatus.NoPermission) {
                            "Appen behöver tillgång till din exakta plats för att mäta avståndet till green. " +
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
                    StatusText(if (accuracy != null) "GPS-noggrannhet ±$accuracy m" else "GPS-position hittad")
                    if (distances != null && distances.center > OFF_COURSE_METERS) {
                        StatusText("Du verkar inte vara på banan just nu.")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Greenpositioner: © OpenStreetMap-bidragsgivare",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DistanceCard(distances: GreenDistances?) {
    fun meters(value: Int?) = value?.toString() ?: "–"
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
                .padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Mitten av green",
                color = GolfTheme.accent.onHighlight,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${meters(distances?.center)} m",
                color = GolfTheme.accent.onHighlight,
                fontSize = 72.sp,
                lineHeight = 80.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        EdgeDistance("Framkant", meters(distances?.front), Modifier.weight(1f))
        EdgeDistance("Bakkant", meters(distances?.back), Modifier.weight(1f))
    }
}

@Composable
private fun EdgeDistance(label: String, value: String, modifier: Modifier = Modifier) {
    OutlinedCard(
        modifier = modifier.semantics(mergeDescendants = true) {},
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text("$value m", fontSize = 36.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(
        text = text,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    )
}
