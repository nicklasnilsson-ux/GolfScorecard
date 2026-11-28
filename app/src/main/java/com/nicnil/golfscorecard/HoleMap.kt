package com.nicnil.golfscorecard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Kartfärger, avstämda för ljust och mörkt läge. Kanter på green, bunker och vatten har minst 3:1
 * kontrast mot fairway och ruff (WCAG 1.4.11); spellinjen ritas med mörk kontur av samma skäl.
 */
private data class MapPalette(
    val outside: Color,
    val rough: Color,
    val fairway: Color,
    val green: Color,
    val greenEdge: Color,
    val tee: Color,
    val bunker: Color,
    val bunkerEdge: Color,
    val water: Color,
    val waterEdge: Color,
    val path: Color,
    val holeLine: Color,
    val marker: Color,
    val markerEdge: Color,
    val player: Color,
    val labelBackground: Color,
    val labelText: Color
)

private val LightMapPalette = MapPalette(
    outside = Color(0xFFE3E6DC),
    rough = Color(0xFFA3C585),
    fairway = Color(0xFF80B964),
    green = Color(0xFF67B84E),
    greenEdge = Color(0xFF245717),
    tee = Color(0xFF8CC56F),
    bunker = Color(0xFFEFE3B8),
    bunkerEdge = Color(0xFF5C4A14),
    water = Color(0xFF8BBCE8),
    waterEdge = Color(0xFF1F4D7E),
    path = Color(0xFFD8CFBA),
    holeLine = Color(0xE6FFFFFF),
    marker = Color(0xFFFFFFFF),
    markerEdge = Color(0xFF1A1B21),
    player = Color(0xFF2F4578),
    labelBackground = Color(0xF21A1B21),
    labelText = Color(0xFFFFFFFF)
)

private val DarkMapPalette = MapPalette(
    outside = Color(0xFF1B1D19),
    rough = Color(0xFF2C4529),
    fairway = Color(0xFF3B6533),
    green = Color(0xFF4C8A3E),
    greenEdge = Color(0xFF6BA85B),
    tee = Color(0xFF437537),
    bunker = Color(0xFF8C805A),
    bunkerEdge = Color(0xFFB0A274),
    water = Color(0xFF2D5878),
    waterEdge = Color(0xFF9CC6EE),
    path = Color(0xFF5B5647),
    holeLine = Color(0xCCFFFFFF),
    marker = Color(0xFFFFFFFF),
    markerEdge = Color(0xFF121318),
    player = Color(0xFFB1C5FF),
    labelBackground = Color(0xF2E3E2E9),
    labelText = Color(0xFF121318)
)

private class XY(val x: Double, val y: Double)

private class Bounds(val minX: Double, val minY: Double, val maxX: Double, val maxY: Double) {
    fun intersects(o: Bounds) = minX <= o.maxX && maxX >= o.minX && minY <= o.maxY && maxY >= o.minY
    fun contains(p: XY) = p.x in minX..maxX && p.y in minY..maxY
}

private class RotatedFeature(val kind: FeatureKind, val rings: List<List<XY>>, val bounds: Bounds)

/**
 * Hålets koordinatsystem: meter, vridet så att tee hamnar nederst och green överst.
 */
private class HoleFrame(holeLine: List<LatLng>, green: GreenGeo, features: List<MapFeature>) {
    private val tee = holeLine.first()
    private val projection = LocalProjection(
        LatLng((tee.lat + green.center.lat) / 2, (tee.lon + green.center.lon) / 2)
    )
    private val rotation: Double
    val bounds: Bounds
    val features: List<RotatedFeature>
    val holeLinePoints: List<XY>
    val front: XY
    val center: XY
    val back: XY

    init {
        val (tx, ty) = projection.toXY(tee)
        val (gx, gy) = projection.toXY(green.center)
        rotation = Math.PI / 2 - atan2(gy - ty, gx - tx)
        holeLinePoints = holeLine.dropLast(1).map(::toFrame) + toFrame(green.center)
        front = toFrame(green.front)
        center = toFrame(green.center)
        back = toFrame(green.back)
        val keyPoints = holeLinePoints + listOf(front, back)
        var minX = keyPoints.minOf { it.x } - 35
        var maxX = keyPoints.maxOf { it.x } + 35
        val minY = keyPoints.minOf { it.y } - 20
        val maxY = keyPoints.maxOf { it.y } + 30
        val minWidth = 110.0
        if (maxX - minX < minWidth) {
            val mid = (minX + maxX) / 2
            minX = mid - minWidth / 2
            maxX = mid + minWidth / 2
        }
        bounds = Bounds(minX, minY, maxX, maxY)
        // Ta med objekt i ett generöst område runt hålet (vyn breddas för att fylla skärmen).
        val margin = max(maxX - minX, maxY - minY)
        val searchArea = Bounds(minX - margin, minY - margin, maxX + margin, maxY + margin)
        this.features = features.mapNotNull { feature ->
            val rings = feature.rings.map { ring -> ring.map(::toFrame) }
            val all = rings.flatten()
            val b = Bounds(all.minOf { it.x }, all.minOf { it.y }, all.maxOf { it.x }, all.maxOf { it.y })
            if (b.intersects(searchArea)) RotatedFeature(feature.kind, rings, b) else null
        }
    }

    fun toFrame(p: LatLng): XY {
        val (x, y) = projection.toXY(p)
        return XY(x * cos(rotation) - y * sin(rotation), x * sin(rotation) + y * cos(rotation))
    }

    fun toLatLng(p: XY): LatLng {
        val x = p.x * cos(-rotation) - p.y * sin(-rotation)
        val y = p.x * sin(-rotation) + p.y * cos(-rotation)
        return projection.toLatLng(x, y)
    }
}

/**
 * Skärmtransform för en given ritstorlek: hålet centreras och skalas så att det får plats
 * inom ytan som blir kvar efter [padding] (t.ex. under en panel), medan kartan ritas över hela ytan.
 * [zoom] och [pan] (pixlar) läggs på ovanpå grundläget där hela hålet syns.
 */
private class ScreenTransform(
    frame: HoleFrame,
    size: Size,
    padding: FloatArray,
    zoom: Float = 1f,
    pan: Offset = Offset.Zero
) {
    private val b = frame.bounds
    private val innerWidth = (size.width - padding[0] - padding[2]).coerceAtLeast(1f)
    private val innerHeight = (size.height - padding[1] - padding[3]).coerceAtLeast(1f)
    private val scale = min(innerWidth / (b.maxX - b.minX), innerHeight / (b.maxY - b.minY)) * zoom
    private val centerX = (b.minX + b.maxX) / 2
    private val centerY = (b.minY + b.maxY) / 2

    /** Skärmpunkt där hålets mitt hamnar när kartan inte är zoomad. */
    val anchor = Offset(padding[0] + innerWidth / 2, padding[1] + innerHeight / 2)
    private val halfWidth = anchor.x + pan.x
    private val halfHeight = anchor.y + pan.y

    /** Meter per pixel → pixlar per meter. */
    val pixelsPerMeter: Float get() = scale.toFloat()

    fun toScreen(p: XY) = Offset(
        (halfWidth + (p.x - centerX) * scale).toFloat(),
        (halfHeight - (p.y - centerY) * scale).toFloat()
    )

    fun fromScreen(o: Offset) = XY(centerX + (o.x - halfWidth) / scale, centerY - (o.y - halfHeight) / scale)
}

@Composable
fun HoleMap(
    features: List<MapFeature>,
    holeLine: List<LatLng>,
    green: GreenGeo,
    tees: Map<String, LatLng>,
    selectedTee: String,
    player: LocationFix?,
    measurePoint: LatLng?,
    playerToPointLabel: String?,
    pointToGreenLabel: String?,
    onMeasurePoint: (LatLng) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val palette = if (isSystemInDarkTheme()) DarkMapPalette else LightMapPalette
    val frame = remember(holeLine, green, features) { HoleFrame(holeLine, green, features) }
    val transformHolder = remember(frame) { arrayOfNulls<ScreenTransform>(1) }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.labelText)
    val teeStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.labelText)
    val selectedTeeStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.markerEdge)
    val teePoints = remember(frame, tees) { tees.mapValues { frame.toFrame(it.value) } }
    val playerXY = player?.let { frame.toFrame(it.position) }
    val playerOutsideMap = playerXY != null && !frame.bounds.contains(playerXY)

    // Zoom och panorering nollställs när hålet (eller teen) byts, eftersom frame då är ny.
    var zoom by remember(frame) { mutableFloatStateOf(1f) }
    var pan by remember(frame) { mutableStateOf(Offset.Zero) }

    /** Zoomar med [factor] kring skärmpunkten [focus] och flyttar [panChange]; håller kartan inom rimliga gränser. */
    fun applyZoom(focus: Offset, factor: Float, panChange: Offset, viewSize: Size) {
        val anchor = transformHolder[0]?.anchor ?: Offset(viewSize.width / 2, viewSize.height / 2)
        val newZoom = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val f = newZoom / zoom
        // Punkten under fingrarna ligger kvar på samma ställe på skärmen.
        val origin = anchor + pan
        val newOrigin = focus - (focus - origin) * f + panChange
        var newPan = newOrigin - anchor
        val maxX = (newZoom - 1f) * viewSize.width * 0.6f
        val maxY = (newZoom - 1f) * viewSize.height * 0.6f
        newPan = Offset(newPan.x.coerceIn(-maxX, maxX), newPan.y.coerceIn(-maxY, maxY))
        zoom = newZoom
        pan = if (newZoom <= MIN_ZOOM + 0.001f) Offset.Zero else newPan
    }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .semantics {
                    contentDescription = "Karta över hålet med tee nederst och green överst. " +
                        "Tryck på kartan för att mäta avstånd till en punkt. Nyp för att zooma, dubbeltryck för att zooma in eller ut."
                }
                .pointerInput(frame) {
                    detectTransformGestures { centroid, panChange, zoomChange, _ ->
                        applyZoom(centroid, zoomChange, panChange, Size(size.width.toFloat(), size.height.toFloat()))
                    }
                }
                .pointerInput(frame) {
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            val viewSize = Size(size.width.toFloat(), size.height.toFloat())
                            if (zoom > MIN_ZOOM + 0.01f) {
                                zoom = MIN_ZOOM
                                pan = Offset.Zero
                            } else {
                                applyZoom(offset, DOUBLE_TAP_ZOOM, Offset.Zero, viewSize)
                            }
                        },
                        onTap = { offset ->
                            transformHolder[0]?.let { onMeasurePoint(frame.toLatLng(it.fromScreen(offset))) }
                        }
                    )
                }
        ) {
            val padding = floatArrayOf(
                contentPadding.calculateLeftPadding(layoutDirection).toPx(),
                contentPadding.calculateTopPadding().toPx(),
                contentPadding.calculateRightPadding(layoutDirection).toPx(),
                contentPadding.calculateBottomPadding().toPx()
            )
            val transform = ScreenTransform(frame, size, padding, zoom, pan)
            transformHolder[0] = transform
            drawRect(palette.outside)
            frame.features.forEach { drawFeature(it, transform, palette) }

            // Spellinje.
            val linePath = Path().apply {
                frame.holeLinePoints.forEachIndexed { i, p ->
                    val o = transform.toScreen(p)
                    if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                }
            }
            // Mörk kontur under den streckade linjen ger kontrast mot ljust gräs.
            drawPath(
                linePath,
                palette.markerEdge.copy(alpha = 0.6f),
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                linePath,
                palette.holeLine,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                    cap = StrokeCap.Round
                )
            )
            // Tee-markeringar: övriga tees små och dova, vald tee tydlig (ritas sist).
            teePoints.filterKeys { it != selectedTee }.forEach { (name, p) ->
                drawTeeMarker(textMeasurer, name, teeStyle, transform.toScreen(p), palette.labelBackground)
            }
            val selectedTeePoint = teePoints[selectedTee] ?: frame.holeLinePoints.first()
            drawTeeMarker(textMeasurer, selectedTee, selectedTeeStyle, transform.toScreen(selectedTeePoint), palette.marker)

            // Greenens fram, mitt och bak.
            listOf(frame.front, frame.back).forEach {
                drawCircle(palette.marker, 2.5.dp.toPx(), transform.toScreen(it))
            }
            val center = transform.toScreen(frame.center)
            drawCircle(palette.marker, 6.dp.toPx(), center)
            drawCircle(palette.markerEdge, 6.dp.toPx(), center, style = Stroke(2.dp.toPx()))

            // Mätpunkt med linjer och avståndsetiketter.
            val pointXY = measurePoint?.let { frame.toFrame(it) }
            if (pointXY != null) {
                val point = transform.toScreen(pointXY)
                if (playerXY != null) {
                    val from = transform.toScreen(playerXY)
                    drawLine(palette.marker, from, point, 3.dp.toPx(), cap = StrokeCap.Round)
                    playerToPointLabel?.let { drawLabel(textMeasurer, it, labelStyle, midpoint(from, point), palette) }
                }
                drawLine(
                    palette.marker, point, center, 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
                )
                pointToGreenLabel?.let { drawLabel(textMeasurer, it, labelStyle, midpoint(point, center), palette) }
                drawCircle(palette.marker, 9.dp.toPx(), point)
                drawCircle(palette.markerEdge, 9.dp.toPx(), point, style = Stroke(2.5.dp.toPx()))
                drawCircle(palette.markerEdge, 2.5.dp.toPx(), point)
            }

            // Spelarens position med noggrannhetscirkel.
            if (playerXY != null && player != null) {
                val o = transform.toScreen(playerXY)
                player.accuracyMeters?.let { accuracy ->
                    drawCircle(palette.player.copy(alpha = 0.18f), accuracy * transform.pixelsPerMeter, o)
                }
                drawCircle(Color.White, 9.dp.toPx(), o)
                drawCircle(palette.player, 6.5.dp.toPx(), o)
            }
        }
        // Etiketterna uppe till vänster bryts före en eventuell panel till höger (contentPadding end).
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = 10.dp,
                    top = 10.dp,
                    end = contentPadding.calculateRightPadding(LocalLayoutDirection.current)
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (playerOutsideMap) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.labelBackground,
                    contentColor = palette.labelText
                ) {
                    Text(
                        "Din position är utanför kartan",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (zoom > MIN_ZOOM + 0.01f) {
                Surface(
                    onClick = {
                        zoom = MIN_ZOOM
                        pan = Offset.Zero
                    },
                    shape = RoundedCornerShape(50),
                    color = palette.labelBackground,
                    contentColor = palette.labelText
                ) {
                    Text(
                        "Visa hela hålet",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** Textfärg direkt på kartan (t.ex. källhänvisning) med tillräcklig kontrast i ljust och mörkt läge. */
@Composable
fun mapOverlayTextColor(): Color = if (isSystemInDarkTheme()) Color(0xCCFFFFFF) else Color(0xB3000000)

private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 6f
private const val DOUBLE_TAP_ZOOM = 2.5f

private fun midpoint(a: Offset, b: Offset) = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)

private fun DrawScope.drawFeature(feature: RotatedFeature, transform: ScreenTransform, palette: MapPalette) {
    val path = Path().apply {
        fillType = PathFillType.EvenOdd
        feature.rings.forEach { ring ->
            ring.forEachIndexed { i, p ->
                val o = transform.toScreen(p)
                if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
            if (!feature.kind.isLine) close()
        }
    }
    when (feature.kind) {
        FeatureKind.BOUNDARY -> drawPath(path, palette.rough)
        FeatureKind.FAIRWAY -> drawPath(path, palette.fairway)
        FeatureKind.TEE -> drawPath(path, palette.tee)
        FeatureKind.GREEN -> {
            drawPath(path, palette.green)
            drawPath(path, palette.greenEdge, style = Stroke(1.5.dp.toPx()))
        }
        FeatureKind.BUNKER -> {
            drawPath(path, palette.bunker)
            drawPath(path, palette.bunkerEdge, style = Stroke(1.5.dp.toPx()))
        }
        FeatureKind.WATER -> {
            drawPath(path, palette.water)
            drawPath(path, palette.waterEdge, style = Stroke(1.5.dp.toPx()))
        }
        FeatureKind.PATH -> drawPath(
            path,
            palette.path,
            style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawTeeMarker(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    style: TextStyle,
    at: Offset,
    background: Color
) {
    val layout = textMeasurer.measure(text, style)
    val padX = 5.dp.toPx()
    val padY = 2.dp.toPx()
    val w = layout.size.width + 2 * padX
    val h = layout.size.height + 2 * padY
    val topLeft = Offset(at.x - w / 2, at.y - h / 2)
    drawRoundRect(background, topLeft, Size(w, h), CornerRadius(h / 2, h / 2))
    drawText(layout, topLeft = Offset(topLeft.x + padX, topLeft.y + padY))
}

private fun DrawScope.drawLabel(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    style: TextStyle,
    at: Offset,
    palette: MapPalette
) {
    val layout = textMeasurer.measure(text, style)
    val padX = 8.dp.toPx()
    val padY = 4.dp.toPx()
    val w = layout.size.width + 2 * padX
    val h = layout.size.height + 2 * padY
    val left = (at.x - w / 2).coerceIn(0f, size.width - w)
    val top = (at.y - h / 2).coerceIn(0f, size.height - h)
    drawRoundRect(palette.labelBackground, Offset(left, top), Size(w, h), CornerRadius(h / 2, h / 2))
    drawText(layout, topLeft = Offset(left + padX, top + padY))
}
