package com.nicnil.golfscorecard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** En rad i scorekortstabellen: ett hål eller en delsumma (Ut/In/Tot). */
private data class SummaryRow(
    val label: String,
    val par: Int,
    val index: Int?,
    val strokes: String,
    val points: Int,
    val isTotal: Boolean,
    val description: String
)

private fun strokesCell(strokes: Int): String = when {
    strokes == STROKES_PICKUP -> "–"
    strokes <= 0 -> ""
    else -> strokes.toString()
}

/**
 * Komprimerat scorekort för en spelare, t.ex. för att föra över slagen till MinGolf.
 * Alla hål och delsummor ryms alltid på skärmen: raderna delar på höjden och texten anpassas efter den.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SummaryScreen(
    title: String,
    course: CourseSetup,
    tee: String,
    playerNames: List<String>,
    handicapIndexes: List<Double>,
    strokesByPlayer: List<List<Int>>,
    isCompleted: Boolean,
    onResume: () -> Unit,
    onBack: () -> Unit
) {
    var selectedPlayer by rememberSaveable { mutableIntStateOf(0) }
    val playerIndex = selectedPlayer.coerceIn(0, playerNames.lastIndex)
    val strokes = strokesByPlayer[playerIndex]
    val result = calculateRound(course, tee, handicapIndexes[playerIndex], strokes)
    val rows = summaryRows(course, result.playingHandicap, strokes)

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Scorekort",
                subtitle = "$title · Slinga ${course.name} · Tee $tee",
                onBack = onBack,
                actions = {
                    if (isCompleted) {
                        TextButton(onClick = onResume, modifier = Modifier.padding(end = 4.dp)) {
                            Text("Återuppta", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        ) {
            if (playerNames.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    playerNames.forEachIndexed { index, name ->
                        FilterChip(
                            selected = index == playerIndex,
                            onClick = { selectedPlayer = index },
                            label = { Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            Text(
                text = "Spelhandicap ${result.playingHandicap} · ${result.totalStrokes} slag · ${result.totalPoints} poäng",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            SummaryTable(rows, Modifier.weight(1f))
        }
    }
}

private fun summaryRows(course: CourseSetup, playingHandicap: Int, strokes: List<Int>): List<SummaryRow> {
    fun holeRow(i: Int): SummaryRow {
        val s = strokes.getOrElse(i) { 0 }
        val points = course.holePoints(playingHandicap, i, s)
        val spoken = when {
            s == STROKES_PICKUP -> "streck"
            s <= 0 -> "inga slag"
            else -> "$s slag"
        }
        return SummaryRow(
            label = "${i + 1}",
            par = course.parPerHole[i],
            index = course.holeStrokeIndex[i],
            strokes = strokesCell(s),
            points = points,
            isTotal = false,
            description = "Hål ${i + 1}, par ${course.parPerHole[i]}, index ${course.holeStrokeIndex[i]}, " +
                "$spoken, $points poäng"
        )
    }

    fun totalRow(label: String, spoken: String, holes: IntRange): SummaryRow {
        val par = holes.sumOf { course.parPerHole[it] }
        val anyPlayed = holes.any { strokes.getOrElse(it) { 0 } != 0 }
        val total = holes.sumOf { course.strokesForTotal(playingHandicap, it, strokes.getOrElse(it) { 0 }) }
        val points = holes.sumOf { course.holePoints(playingHandicap, it, strokes.getOrElse(it) { 0 }) }
        return SummaryRow(
            label = label,
            par = par,
            index = null,
            strokes = if (anyPlayed) total.toString() else "",
            points = points,
            isTotal = true,
            description = "$spoken: par $par, $total slag, $points poäng"
        )
    }

    val holes = course.holeCount
    return if (holes > 9) {
        (0 until 9).map(::holeRow) +
            totalRow("Ut", "Ut", 0 until 9) +
            (9 until holes).map(::holeRow) +
            totalRow("In", "In", 9 until holes) +
            totalRow("Tot", "Totalt", 0 until holes)
    } else {
        (0 until holes).map(::holeRow) + totalRow("Tot", "Totalt", 0 until holes)
    }
}

private val DividerThickness = 0.5.dp

/** Kolumner: hål, par, index, slag, poäng (relativa bredder). */
private val columnWeights = listOf(1f, 1f, 1.1f, 1.3f, 1.2f)

@Composable
private fun SummaryTable(rows: List<SummaryRow>, modifier: Modifier = Modifier) {
    val totalBackground = MaterialTheme.colorScheme.secondaryContainer
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        // Rubrikrad + alla rader delar på höjden; texten skalas efter radhöjden.
        val dividers = rows.count { !it.isTotal }
        val rowHeight = (maxHeight - DividerThickness * dividers) / (rows.size + 1)
        // Texten följer systemets textstorlek men begränsas så att raden alltid ryms (inget skrollande).
        val density = LocalDensity.current
        val fitBase = with(density) { (rowHeight * 0.55f).toSp() }
        val fitStrokes = with(density) { (rowHeight * 0.7f).toSp() }
        val baseSize = if (fitBase.value < 16f) fitBase else 16.sp
        val strokesSize = if (fitStrokes.value < 21f) fitStrokes else 21.sp
        Column(modifier = Modifier.fillMaxSize()) {
            TableRow(
                cells = listOf("Hål", "Par", "Index", "Slag", "Poäng"),
                height = rowHeight,
                background = totalBackground,
                sizes = List(5) { baseSize },
                bold = List(5) { true },
                description = null
            )
            rows.forEach { row ->
                TableRow(
                    cells = listOf(row.label, row.par.toString(), row.index?.toString() ?: "", row.strokes, row.points.toString()),
                    height = rowHeight,
                    background = if (row.isTotal) totalBackground else Color.Transparent,
                    sizes = listOf(baseSize, baseSize, baseSize, strokesSize, baseSize),
                    bold = listOf(row.isTotal, row.isTotal, false, true, row.isTotal),
                    description = row.description
                )
                if (!row.isTotal) {
                    HorizontalDivider(thickness = DividerThickness, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    height: androidx.compose.ui.unit.Dp,
    background: Color,
    sizes: List<TextUnit>,
    bold: List<Boolean>,
    description: String?
) {
    val semanticsModifier = if (description != null) {
        Modifier.clearAndSetSemantics { contentDescription = description }
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(background)
            .then(semanticsModifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cells.forEachIndexed { i, text ->
            Text(
                text = text,
                fontSize = sizes[i],
                lineHeight = sizes[i],
                fontWeight = if (bold[i]) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(columnWeights[i])
            )
        }
    }
}
