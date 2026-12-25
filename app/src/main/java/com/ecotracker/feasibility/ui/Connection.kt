package com.wildlife.feasibility.ui

import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Whether the phone has a network now. It only says that; it never sends anything. */
@Composable
fun rememberOffline(): State<Boolean> {
    val connections = LocalContext.current.getSystemService(ConnectivityManager::class.java)
    val offline = remember { mutableStateOf(connections.activeNetwork == null) }
    DisposableEffect(connections) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { offline.value = false }
            override fun onLost(network: Network) { offline.value = true }
        }
        connections.registerDefaultNetworkCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { connections.unregisterNetworkCallback(callback) }
    }
    return offline
}
