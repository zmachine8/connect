package ee.ut.connect.ui.chat

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan
import kotlin.math.cos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request

@Composable
internal fun ChatLocationMap(latitude: Double, longitude: Double) {
    val context = LocalContext.current
    var attempt by remember(latitude, longitude) { mutableStateOf(0) }
    val webMap = "https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=16/$latitude/$longitude"
    Column {
        if (attempt > 0) {
            val tile = remember(latitude, longitude) { MapTile.at(latitude, longitude) }
            val preview by produceState<Result<Bitmap>?>(null, tile, attempt) {
                value = null
                value = withContext(Dispatchers.IO) {
                    try {
                        Result.success(MapTiles.load(context.cacheDir, tile))
                    } catch (error: IOException) {
                        Result.failure(error)
                    }
                }
            }
            val result = preview
            val bitmap = result?.getOrNull()
            when {
                result == null -> CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp))
                bitmap == null -> {
                    Text("Map preview unavailable.", Modifier.padding(horizontal = 12.dp))
                    TextButton(onClick = { attempt++ }) { Text("Retry preview") }
                }
                else -> {
                    Box(Modifier.size(220.dp)) {
                        Image(bitmap.asImageBitmap(), contentDescription = "Map of the shared location",
                            modifier = Modifier.matchParentSize())
                        Canvas(Modifier.matchParentSize()) {
                            val radius = 5.dp.toPx()
                            val marker = Offset(
                                (tile.markerX * size.width).toFloat().coerceIn(radius, size.width - radius),
                                (tile.markerY * size.height).toFloat().coerceIn(radius, size.height - radius),
                            )
                            drawCircle(Color.White, radius, marker)
                            drawCircle(Color(0xFFB91C1C), radius * .7f, marker)
                        }
                    }
                    Text("© OpenStreetMap contributors", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        } else {
            TextButton(onClick = { attempt++ }) { Text("Show OpenStreetMap preview") }
        }
        TextButton(onClick = {
            val geo = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, geo))
            } catch (_: ActivityNotFoundException) {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webMap)))
                } catch (_: ActivityNotFoundException) {
                    if (attempt == 0) attempt++
                }
            }
        }) { Text("Open in maps") }
    }
}

internal data class MapTile(val x: Int, val y: Int, val markerX: Double, val markerY: Double) {
    companion object {
        const val ZOOM = 16

        fun at(latitude: Double, longitude: Double): MapTile {
            val side = 1 shl ZOOM
            val radians = latitude.coerceIn(-85.05112878, 85.05112878) * PI / 180
            val east = (longitude + 180) / 360 * side
            val south = (1 - ln(tan(radians) + 1 / cos(radians)) / PI) / 2 * side
            val x = floor(east).toInt().coerceIn(0, side - 1)
            val y = floor(south).toInt().coerceIn(0, side - 1)
            return MapTile(x, y, (east - x).coerceIn(0.0, 1.0), (south - y).coerceIn(0.0, 1.0))
        }
    }
}

private object MapTiles {
    @Volatile private var client: OkHttpClient? = null

    private fun client(cacheDir: File): OkHttpClient = client ?: synchronized(this) {
        client ?: OkHttpClient.Builder()
            .cache(Cache(File(cacheDir, "openstreetmap"), 8L * 1024 * 1024))
            .callTimeout(10, TimeUnit.SECONDS)
            .build().also { client = it }
    }

    fun load(cacheDir: File, tile: MapTile): Bitmap {
        val request = Request.Builder()
            .url("https://tile.openstreetmap.org/${MapTile.ZOOM}/${tile.x}/${tile.y}.png")
            .header("User-Agent", "Connect-Android/0.1 (+https://github.com/zmachine8/connect)")
            .build()
        return client(cacheDir).newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Map tile unavailable")
            val bytes = response.body?.bytes() ?: throw IOException("Map tile was empty")
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: throw IOException("Invalid map image")
        }
    }
}
