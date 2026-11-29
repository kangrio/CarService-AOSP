package com.kangrio.carserver.util

import com.kangrio.carserver.App
import com.kangrio.carserver.datastore.SettingsStore
import dadb.AdbKeyPair
import dadb.Dadb
import java.io.File
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object WirelessAdbManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun testConnection(host: String, port: Int, onResult: (Boolean, String) -> Unit) {
        scope.launch {
            val result = try {
                val keyPair = getOrCreateAdbKeyPair()
                val dadb = if (keyPair != null) Dadb.create(host, port, keyPair) else Dadb.create(host, port)
                dadb.use { connection ->
                    val response = connection.shell("echo carservice-adb-test")
                    if (response.exitCode == 0) {
                        true to "Wireless ADB connection successful."
                    } else {
                        false to "Connected, but the test command failed (exit ${response.exitCode})."
                    }
                }
            } catch (e: Exception) {
                false to "Wireless ADB connection failed (${e.javaClass.simpleName})."
            }
            mainHandler.post { onResult(result.first, result.second) }
        }
    }

    fun executeShellCommand(command: String) {
        scope.launch {
            executeConfiguredCommand(command)
        }
    }

    suspend fun executeShellCommandAndWait(command: String) {
        withContext(Dispatchers.IO) {
            executeConfiguredCommand(command)
        }
    }

    private fun executeConfiguredCommand(command: String) {
        val host = SettingsStore.getValue(SettingsStore.SETTINGS_ADB_HOST, SettingsStore.DEFAULT_ADB_HOST)
        val port = SettingsStore.getValue(SettingsStore.SETTINGS_ADB_PORT, SettingsStore.DEFAULT_ADB_PORT).toIntOrNull()
        if (port == null || port !in 1..65535) {
            LogUtils.e(TAG, "WirelessAdbManager: invalid configured ADB port")
            return
        }
        executeCommand(host, port, command)
    }

    private fun getOrCreateAdbKeyPair(): AdbKeyPair? {
        return try {
            val appFilesDir = App.getAppContext().filesDir
            val adbDir = File(appFilesDir, ".android").apply { mkdirs() }
            val privKey = File(adbDir, "adbkey")
            val pubKey = File(adbDir, "adbkey.pub")

            if (!privKey.exists() || !pubKey.exists()) {
                LogUtils.i(TAG, "WirelessAdbManager: generating adb key pair in ${adbDir.absolutePath}")
                AdbKeyPair.generate(privKey, pubKey)
            }

            if (privKey.exists() && pubKey.exists()) {
                AdbKeyPair.read(privKey, pubKey)
            } else {
                null
            }
        } catch (t: Throwable) {
            LogUtils.w(TAG, "WirelessAdbManager: failed to resolve keyPair: ${t.message}")
            null
        }
    }

    private fun executeCommand(host: String, port: Int, command: String) {
        LogUtils.i(TAG, "WirelessAdbManager: connecting to $host:$port to execute: $command")
        var dadb: Dadb? = null
        try {
            val keyPair = getOrCreateAdbKeyPair()
            dadb = if (keyPair != null) {
                Dadb.create(host, port, keyPair)
            } else {
                Dadb.create(host, port)
            }

            val response = dadb.shell(command)
            LogUtils.i(TAG, "WirelessAdbManager: exitCode=${response.exitCode}, output='${response.output}'")
        } catch (t: Throwable) {
            LogUtils.e(TAG, "WirelessAdbManager: error executing via dadb", t)
        } finally {
            try {
                dadb?.close()
            } catch (t: Throwable) {
                // ignore
            }
        }
    }
}
