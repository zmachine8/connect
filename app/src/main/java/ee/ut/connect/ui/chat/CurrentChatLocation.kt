package ee.ut.connect.ui.chat

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

internal class CurrentChatLocation(context: Context) {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val executor = ContextCompat.getMainExecutor(context)
    private val handler = Handler(Looper.getMainLooper())
    private var signals = emptyList<CancellationSignal>()
    private var timeout: Runnable? = null

    @SuppressLint("MissingPermission") // The chat route checks the granted Android location permissions.
    fun start(precise: Boolean, callback: (Result<Location>) -> Unit) {
        cancel()
        if (!LocationManagerCompat.isLocationEnabled(manager)) {
            callback(Result.failure(IllegalStateException("Turn on device location and try again.")))
            return
        }
        val providers = buildList {
            add(LocationManager.NETWORK_PROVIDER)
            if (precise) add(LocationManager.GPS_PROVIDER)
            add("fused")
        }.filter { it in manager.allProviders && manager.isProviderEnabled(it) }
        if (providers.isEmpty()) {
            callback(Result.failure(IllegalStateException("No location provider is available. Enable Wi‑Fi and Android’s location accuracy, then try again.")))
            return
        }

        val requests = providers.map { CancellationSignal() }
        signals = requests
        var best: Location? = null
        var remaining = providers.size
        fun finish() {
            if (signals !== requests) return
            cancel()
            val location = best
            if (location != null) callback(Result.success(location))
            else callback(Result.failure(IllegalStateException("Could not get a fresh location. Check Wi‑Fi and location settings, then try again.")))
        }
        fun complete(location: Location?) {
            if (signals !== requests) return
            if (location != null && location.hasAccuracy() && location.accuracy.isFinite() &&
                location.accuracy > 0 && location.accuracy < (best?.accuracy ?: Float.MAX_VALUE)
            ) best = location
            remaining--
            if (remaining == 0 || (best?.accuracy ?: Float.MAX_VALUE) <= 35f) finish()
        }
        timeout = Runnable { finish() }.also { handler.postDelayed(it, 15_000L) }
        providers.zip(requests).forEach { (provider, signal) ->
            try {
                LocationManagerCompat.getCurrentLocation(manager, provider, signal, executor) { complete(it) }
            } catch (_: SecurityException) {
                complete(null)
            } catch (_: IllegalArgumentException) {
                complete(null)
            }
        }
    }

    fun cancel() {
        timeout?.let { handler.removeCallbacks(it) }
        timeout = null
        val requests = signals
        signals = emptyList()
        requests.forEach { it.cancel() }
    }
}
