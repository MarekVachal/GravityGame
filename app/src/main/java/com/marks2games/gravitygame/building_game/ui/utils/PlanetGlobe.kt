package com.marks2games.gravitygame.building_game.ui.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.DistrictEnum
import com.marks2games.gravitygame.building_game.data.model.LargePlanet
import com.marks2games.gravitygame.building_game.data.model.MediumPlanet
import com.marks2games.gravitygame.building_game.data.model.PlanetType
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.core.data.model.DistrictNode
import com.marks2games.gravitygame.core.data.model.MapUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val fullTurn = (2 * PI).toFloat()
private const val globeRadiusFraction = 0.48f
private val connectionShadow = Color(0xFF11201F)
private val connectionColor = Color(0xFFC6C6A6)
private val settleMarkerColor = Color(0xFF9CD889)

/**
 * Renders the district map on a rotatable sphere. Drag to rotate in either axis and pinch to zoom.
 * Districts and their connections use the same projection as the terrain.
 *
 * To tune the initial view, edit the defaults of `yaw`, `pitch` and `zoom` below. Angles are
 * in radians. Zero yaw shows the default front face, and zero pitch applies no tilt.
 * For example, `PI.toFloat() / 6f` turns an axis by 30°. The initial zoom should be within
 * the gesture's `coerceIn` range. These values are defaults for a fresh view. Saved state
 * restores the player's orientation and zoom for the same planet.
 *
 * District artwork is centered on the projected point. Its production badge sits below it.
 *
 * @param planetId Identifies the planet for the saved camera state.
 * @param planetType Selects the surface texture.
 * @param mapState Supplies district positions and connections. The globe owns its own zoom.
 * @param onDistrictClick Opens the selected district.
 */
@Composable
fun PlanetGlobe(
    modifier: Modifier,
    planetId: Int?,
    planetType: PlanetType?,
    mapState: MapUiState<DistrictNode>,
    productionByDistrict: Map<Int, Map<Resource, Int>>,
    onDistrictClick: (DistrictNode) -> Unit,
) {
    var yaw by rememberSaveable(planetId) { mutableFloatStateOf(0f) }
    var pitch by rememberSaveable(planetId) { mutableFloatStateOf(0f) }
    var zoom by rememberSaveable(planetId) { mutableFloatStateOf(1f) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val layout = remember(mapState.nodes) { GlobeLayout(mapState.nodes) }
    val textureId = when (planetType?.name) {
        MediumPlanet.name -> R.drawable.planet_globe_medium
        LargePlanet.name -> R.drawable.planet_globe_large
        else -> R.drawable.planet_globe_small
    }
    val resources = LocalContext.current.resources
    val surface = remember(resources, textureId) {
        GlobeSurface(BitmapFactory.decodeResource(resources, textureId))
    }
    val density = LocalDensity.current
    val center = Offset(viewport.width / 2f, viewport.height / 2f)
    val radius = minOf(viewport.width, viewport.height) * globeRadiusFraction * zoom
    val projection = GlobeProjection(center, radius, yaw, pitch)

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { viewport = it }
            .pointerInput(planetId) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    val rotationRadius = (minOf(size.width, size.height) * globeRadiusFraction * zoom).coerceAtLeast(1f)
                    yaw = (yaw + pan.x / rotationRadius) % fullTurn
                    pitch = (pitch + pan.y / rotationRadius) % fullTurn
                    zoom = (zoom * zoomChange).coerceIn(1f, 1.8f)
                }
            },
    ) {
        if (radius <= 0f) return@Box

        Canvas(Modifier.fillMaxSize()) {
            surface.draw(drawContext.canvas.nativeCanvas, projection, center, radius)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF87CAD3).copy(alpha = 0.62f), Color(0xFF2B6673).copy(alpha = 0.14f)),
                    start = center - Offset(radius, radius),
                    end = center + Offset(radius, radius),
                ),
                radius = radius,
                center = center,
                style = Stroke(1.dp.toPx()),
            )

            for (edge in layout.edges) {
                var previous = projection.project(edge.first())
                for (index in 1 until edge.size) {
                    val current = projection.project(edge[index])
                    val depth = minOf(previous.depth, current.depth)
                    if (depth > 0f) {
                        val opacity = sqrt(depth)
                        drawLine(
                            color = connectionShadow.copy(alpha = opacity * 0.92f),
                            start = previous.position,
                            end = current.position,
                            strokeWidth = 3.dp.toPx(),
                        )
                        drawLine(
                            color = connectionColor.copy(alpha = opacity * 0.88f),
                            start = previous.position,
                            end = current.position,
                            strokeWidth = 1.25.dp.toPx(),
                        )
                    }
                    previous = current
                }
            }
        }

        val (unoccupied, occupiedNodes) = layout.nodes
            .map { node -> node to projection.project(layout.points.getValue(node.id)) }
            .filter { (_, point) -> point.depth >= 0.16f }
            .partition { (node, _) -> node.district.type == DistrictEnum.UNNOCUPATED }

        val markerTouchSize = 32.dp
        val unoccupiedName = stringResource(DistrictEnum.UNNOCUPATED.nameIdNominative)
        for ((node, point) in unoccupied) {
            val canSettle = node.buttonColor == Color.Green
            val ringColor = if (canSettle) settleMarkerColor else connectionColor
            val markerScale = if (canSettle) 3f else 1f
            val opacity = sqrt(point.depth)
            Canvas(
                Modifier.align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset {
                        val halfSize = markerTouchSize.toPx() / 2f
                        IntOffset(
                            (point.position.x - halfSize).roundToInt(),
                            (point.position.y - halfSize).roundToInt(),
                        )
                    }
                    .size(markerTouchSize)
                    .semantics { contentDescription = unoccupiedName }
                    .clickable(role = Role.Button) { onDistrictClick(node) },
            ) {
                drawCircle(connectionShadow.copy(alpha = opacity * 0.94f), radius = 5.dp.toPx() * markerScale)
                drawCircle(
                    color = ringColor.copy(alpha = opacity),
                    radius = 4.dp.toPx() * markerScale,
                    style = Stroke(1.25.dp.toPx() * markerScale),
                )
            }
        }

        val occupied = mutableListOf<Rect>()
        val maxNodeWidth = with(density) { viewport.width.toDp() }
        val baseIconSize = with(density) { (radius * 0.96f).toDp() }.coerceIn(64.dp, 128.dp)
        occupiedNodes.sortedByDescending { (_, point) -> point.depth }
            .forEach { (node, point) ->
                val production = productionByDistrict[node.district.districtId].orEmpty()
                val iconSize = (baseIconSize * (0.7f + point.depth * 0.3f)).coerceAtMost(maxNodeWidth)
                val width = maxOf(iconSize, (production.size * 42).dp).coerceAtMost(maxNodeWidth)
                val productionOverlap = iconSize * 0.18f
                val badgeExtension = if (production.isEmpty()) 0.dp else (20.dp - productionOverlap).coerceAtLeast(0.dp)
                val height = iconSize + badgeExtension
                val left = with(density) { (point.position.x - width.toPx() / 2).roundToInt() }
                val top = with(density) { (point.position.y - iconSize.toPx() / 2).roundToInt() }
                val bounds = with(density) {
                    Rect(left.toFloat(), top.toFloat(), left + width.toPx(), top + height.toPx())
                }
                if (occupied.any { it.overlaps(bounds) }) return@forEach
                occupied.add(bounds)

                Box(
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .absoluteOffset { IntOffset(left, top) }
                        .size(width, height)
                        .clickable { onDistrictClick(node) },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    DistrictNodeButton(
                        type = node.district.type,
                        iconSize = iconSize,
                        statusColor = node.buttonColor,
                        production = production,
                        productionOverlap = productionOverlap,
                    )
                }
            }
    }
}

private class GlobeLayout(val nodes: List<DistrictNode>) {
    private val columns = nodes.map { it.posX }.distinct().sorted()
    private val columnGap = columns.zipWithNext { left, right -> right - left }.minOrNull() ?: 1f
    private val longitudePeriod = (columns.lastOrNull() ?: 0f) - (columns.firstOrNull() ?: 0f) + columnGap
    private val centerLongitude = nodes.find { it.id == "0" }?.posX ?: 0.5f

    val points = nodes.associate { node ->
        val configured = node.globePosition
        val point = if (configured != null) {
            surfacePoint(configured.longitude * fullTurn / 360f, configured.latitude * fullTurn / 360f)
        } else {
            surfacePoint(
                longitude = (node.posX - centerLongitude) / longitudePeriod * fullTurn,
                latitude = (node.posY - 0.55f) * 2.45f,
            )
        }
        node.id to point
    }

    val edges = buildList {
        val seen = mutableSetOf<Pair<String, String>>()
        for (node in nodes) {
            for (targetId in node.connections) {
                if (targetId == node.id) continue
                val target = points[targetId] ?: continue
                val edge = if (node.id < targetId) node.id to targetId else targetId to node.id
                if (!seen.add(edge)) continue
                val start = points.getValue(node.id)
                add(surfaceArc(start, target))
            }
        }
    }
}

private fun surfaceArc(start: SurfacePoint, end: SurfacePoint): List<SurfacePoint> =
    List(17) { index -> start.interpolateOnSphere(end, index / 16f) }

private data class SurfacePoint(val x: Float, val y: Float, val z: Float) {
    fun interpolateOnSphere(other: SurfacePoint, fraction: Float): SurfacePoint {
        val x = x + (other.x - x) * fraction
        val y = y + (other.y - y) * fraction
        val z = z + (other.z - z) * fraction
        val length = sqrt(x * x + y * y + z * z)
        return if (length < 0.001f) this else SurfacePoint(x / length, y / length, z / length)
    }
}

private fun surfacePoint(longitude: Float, latitude: Float) = SurfacePoint(
    x = sin(longitude) * cos(latitude),
    y = sin(latitude),
    z = cos(longitude) * cos(latitude),
)

private data class ProjectedPoint(val position: Offset, val depth: Float)

private class GlobeProjection(
    private val center: Offset,
    private val radius: Float,
    yaw: Float,
    pitch: Float,
) {
    private val sinYaw = sin(yaw)
    private val cosYaw = cos(yaw)
    private val sinPitch = sin(pitch)
    private val cosPitch = cos(pitch)

    fun project(point: SurfacePoint): ProjectedPoint = project(point) { x, y, depth ->
        ProjectedPoint(center + Offset(x * radius, y * radius), depth)
    }

    inline fun <T> project(point: SurfacePoint, result: (Float, Float, Float) -> T): T {
        val x = point.x * cosYaw + point.z * sinYaw
        val turnedZ = point.z * cosYaw - point.x * sinYaw
        val y = point.y * cosPitch + turnedZ * sinPitch
        val depth = turnedZ * cosPitch - point.y * sinPitch
        return result(x, y, depth)
    }
}

private const val longitudeSegments = 128
private const val latitudeSegments = 64
private const val verticesPerRow = longitudeSegments + 1
private const val softwareSurfaceSize = 768

// The map runs west to east and north to south, with its center at zero longitude and latitude.
private val globeVertices = List(verticesPerRow * (latitudeSegments + 1)) { index ->
    val longitude = (index % verticesPerRow / longitudeSegments.toFloat() - 0.5f) * fullTurn
    val latitude = (index / verticesPerRow / latitudeSegments.toFloat() - 0.5f) * fullTurn / 2f
    surfacePoint(longitude, latitude)
}

private class GlobeSurface(texture: Bitmap) {
    private val positions = FloatArray(globeVertices.size * 2)
    private val textureCoordinates = FloatArray(positions.size) { component ->
        val vertex = component / 2
        if (component % 2 == 0) {
            (vertex % verticesPerRow) * texture.width.toFloat() / longitudeSegments
        } else {
            (vertex / verticesPerRow) * texture.height.toFloat() / latitudeSegments
        }
    }
    private val lighting = IntArray(globeVertices.size)
    private val indices = ShortArray(longitudeSegments * latitudeSegments * 6)
    private var indexCount = 0
    private val meshPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(texture, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP)
    }

    // Hardware Canvas supports drawVertices starting at API 29.
    private val softwareBitmap by lazy {
        Bitmap.createBitmap(softwareSurfaceSize, softwareSurfaceSize, Bitmap.Config.ARGB_8888)
    }
    private val softwareCanvas by lazy { AndroidCanvas(softwareBitmap) }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    fun draw(canvas: AndroidCanvas, projection: GlobeProjection, center: Offset, radius: Float) {
        globeVertices.forEachIndexed { index, vertex ->
            projection.project(vertex) { x, y, depth ->
                positions[index * 2] = x
                positions[index * 2 + 1] = y

                val sunlight = (depth * 0.83f - x * 0.37f - y * 0.42f).coerceIn(0f, 1f)
                val shade = ((0.38f + 0.62f * sunlight) * 255).roundToInt()
                lighting[index] = AndroidColor.rgb(shade, shade, shade)
            }
        }
        indexCount = 0
        for (row in 0 until latitudeSegments) {
            for (column in 0 until longitudeSegments) {
                val topLeft = row * verticesPerRow + column
                val bottomLeft = topLeft + verticesPerRow
                addVisibleTriangle(topLeft, topLeft + 1, bottomLeft)
                addVisibleTriangle(topLeft + 1, bottomLeft + 1, bottomLeft)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q || !canvas.isHardwareAccelerated) {
            drawMesh(canvas, center.x, center.y, radius)
        } else {
            val halfSize = softwareSurfaceSize / 2f
            softwareBitmap.eraseColor(AndroidColor.TRANSPARENT)
            drawMesh(softwareCanvas, halfSize, halfSize, halfSize)
            val bounds = RectF(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
            canvas.drawBitmap(softwareBitmap, null, bounds, bitmapPaint)
        }
    }

    private fun addVisibleTriangle(first: Int, second: Int, third: Int) {
        val ax = positions[first * 2]
        val ay = positions[first * 2 + 1]
        val bx = positions[second * 2] - ax
        val by = positions[second * 2 + 1] - ay
        val cx = positions[third * 2] - ax
        val cy = positions[third * 2 + 1] - ay
        // The far side has the opposite winding after projection.
        if (bx * cy - by * cx > 0f) {
            indices[indexCount++] = first.toShort()
            indices[indexCount++] = second.toShort()
            indices[indexCount++] = third.toShort()
        }
    }

    private fun drawMesh(canvas: AndroidCanvas, centerX: Float, centerY: Float, radius: Float) {
        val saved = canvas.save()
        canvas.translate(centerX, centerY)
        canvas.scale(radius, radius)
        canvas.drawVertices(
            AndroidCanvas.VertexMode.TRIANGLES,
            positions.size,
            positions,
            0,
            textureCoordinates,
            0,
            lighting,
            0,
            indices,
            0,
            indexCount,
            meshPaint,
        )
        canvas.restoreToCount(saved)
    }
}

