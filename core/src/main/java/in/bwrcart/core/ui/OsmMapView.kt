package `in`.bwrcart.core.ui

import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.bwrcart.core.model.BoundaryPointDto
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

enum class OsmPinStyle(val colorInt: Int) {
    CUSTOMER(0xFFE23744.toInt()),
    SHOP(0xFF18181B.toInt()),
    RIDER_LIVE(0xFF16A34A.toInt()),
    RIDER_STALE(0xFF9CA3AF.toInt()),
    POLYGON_VERTEX(0xFF2563EB.toInt())
}

data class OsmMapMarker(
    val id: String,
    val lat: Double,
    val lng: Double,
    val title: String,
    val snippet: String = "",
    val style: OsmPinStyle = OsmPinStyle.CUSTOMER
)

/**
 * Real interactive OpenStreetMap street map composable powered by osmdroid.
 * Supports zoom, pan, markers (customer/shop/online rider/stale rider), saved Barua Sagar
 * delivery boundary polygon overlay, route polyline, and map tap callbacks.
 */
@Composable
fun OsmMapView(
    centerLat: Double,
    centerLng: Double,
    modifier: Modifier = Modifier,
    zoomLevel: Double = 15.0,
    markers: List<OsmMapMarker> = emptyList(),
    polygonPoints: List<BoundaryPointDto> = emptyList(),
    routePoints: List<Pair<Double, Double>> = emptyList(),
    onMapTap: ((Double, Double) -> Unit)? = null
) {
    if (!centerLat.isFinite() || !centerLng.isFinite()) return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember {
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(zoomLevel)
            controller.setCenter(GeoPoint(centerLat, centerLng))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, CoreColors.Border, RoundedCornerShape(16.dp))
    ) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                view.overlays.clear()

                if (onMapTap != null) {
                    view.overlays.add(
                        MapEventsOverlay(object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                if (p != null) onMapTap(p.latitude, p.longitude)
                                return true
                            }
                            override fun longPressHelper(p: GeoPoint?): Boolean = false
                        })
                    )
                }

                // Draw saved/editing delivery boundary polygon
                if (polygonPoints.size >= 3) {
                    val polygon = Polygon(view).apply {
                        points = polygonPoints.map { GeoPoint(it.lat, it.lng) }
                        fillPaint.color = AndroidColor.argb(42, 22, 163, 74)
                        outlinePaint.color = AndroidColor.rgb(22, 163, 74)
                        outlinePaint.strokeWidth = 4f
                    }
                    view.overlays.add(polygon)
                } else if (polygonPoints.size == 2) {
                    val line = Polyline(view).apply {
                        setPoints(polygonPoints.map { GeoPoint(it.lat, it.lng) })
                        outlinePaint.color = AndroidColor.rgb(22, 163, 74)
                        outlinePaint.strokeWidth = 4f
                    }
                    view.overlays.add(line)
                }

                // Optional direct line between pickup & delivery
                if (routePoints.size >= 2) {
                    val route = Polyline(view).apply {
                        setPoints(routePoints.map { GeoPoint(it.first, it.second) })
                        outlinePaint.color = AndroidColor.rgb(226, 55, 68)
                        outlinePaint.strokeWidth = 6f
                    }
                    view.overlays.add(route)
                }

                // Markers
                markers.filter { it.lat.isFinite() && it.lng.isFinite() }.forEach { m ->
                    val marker = Marker(view).apply {
                        position = GeoPoint(m.lat, m.lng)
                        title = m.title
                        snippet = m.snippet
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(m.style.colorInt)
                            setStroke(6, AndroidColor.WHITE)
                            setSize(42, 42)
                        }
                    }
                    view.overlays.add(marker)
                }

                view.controller.animateTo(GeoPoint(centerLat, centerLng))
                view.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
