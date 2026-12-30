package io.ferventio.app.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import java.io.Closeable

class NetworkMonitor(
    context: Context,
    private val onAvailable: () -> Unit,
    private val onLost: () -> Unit,
) : Closeable {
    private val connectivityManager =
        context.getSystemService(ConnectivityManager::class.java)
    private var registered = false
    private var lastAvailable: Boolean? = null

    @Synchronized
    private fun publish(available: Boolean) {
        if (lastAvailable == available) return
        lastAvailable = available
        if (available) onAvailable() else onLost()
    }

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onLost(network: Network) {
            publish(hasValidatedNetwork())
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            // Wi-Fi can lose validation without disconnecting. Keep chat running
            // if another network still has Internet access.
            publish(
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                    hasValidatedNetwork(),
            )
        }
    }

    fun start() {
        if (registered) return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, callback)
        registered = true

        publish(hasValidatedNetwork())
    }

    override fun close() {
        if (!registered) return
        runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        registered = false
        lastAvailable = null
    }

    @Suppress("DEPRECATION") // Preserve multi-network validation semantics until ConnectivityDiagnostics migration.
    private fun hasValidatedNetwork(): Boolean =
        connectivityManager.allNetworks.any { network: Network ->
            connectivityManager.getNetworkCapabilities(network)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        }
}
