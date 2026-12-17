package com.bloom.launcher.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.bloom.launcher.R
import com.bloom.launcher.domain.ClockFormat
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.delay

@Composable
internal fun StatusPill(backdrop: Backdrop, clock: ClockFormat) {
    val context = LocalContext.current

    val locale = LocalConfiguration.current.locales[0]
    val use24 = clock == ClockFormat.H24 || (clock == ClockFormat.SYSTEM && DateFormat.is24HourFormat(context))
    val time by produceState("", locale, use24) {
        val formatter = SimpleDateFormat(if (use24) "HH:mm" else "h:mm a", locale)
        while (true) {
            value = formatter.format(Date())
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }
    val network = connectionIcon(context)
    Glass(backdrop, CircleShape) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 9.dp), Arrangement.spacedBy(13.dp),
            Alignment.CenterVertically) {
            Text(time, color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLargeEmphasized)
            Icon(painterResource(network), null, Modifier.size(23.dp), MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun connectionIcon(context: Context): Int {
    val manager = remember(context) { context.getSystemService(ConnectivityManager::class.java) }
    fun current(): Int {
        val caps = manager.getNetworkCapabilities(manager.activeNetwork)
        return when {
            caps == null -> R.drawable.ic_offline
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> R.drawable.ic_vpn
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> R.drawable.ic_ethernet
            else -> R.drawable.ic_wifi
        }
    }
    var icon by remember(manager) { mutableIntStateOf(current()) }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) { icon = current() }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                icon = current()
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        onDispose {
            manager.unregisterNetworkCallback(callback)
        }
    }
    return icon
}
