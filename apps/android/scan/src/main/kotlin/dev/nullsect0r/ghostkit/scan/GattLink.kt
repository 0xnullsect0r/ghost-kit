package dev.nullsect0r.ghostkit.scan

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import java.util.UUID

/**
 * A small BLE GATT client for add-ons (PLAN §5.1): connect to a chosen device, subscribe to one notify
 * characteristic, optionally write a request, and reconnect after drops (backing off to a minute). Add-ons are the
 * user's own devices; nothing here touches anyone else's.
 */
@SuppressLint("MissingPermission")
class GattLink(
    private val ctx: Context,
    private val service: UUID,
    private val notify: UUID,
    private val write: UUID? = null,
    private val onReady: (GattLink) -> Unit = {},
    private val onData: (ByteArray) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var address: String? = null
    private var backoffMs = 2_000L
    @Volatile var connected = false
        private set

    fun connect(addr: String) {
        if (addr == address && gatt != null) return
        close()
        address = addr
        open()
    }

    private fun open() {
        val a = address ?: return
        if (!Permissions.bleScan(ctx)) return
        val dev = ctx.getSystemService(BluetoothManager::class.java)?.adapter?.getRemoteDevice(a) ?: return
        gatt = runCatching { dev.connectGatt(ctx, true, cb, BluetoothDevice.TRANSPORT_LE) }.getOrNull()
    }

    fun close() {
        main.removeCallbacksAndMessages(null)
        runCatching { gatt?.close() }
        gatt = null; address = null; connected = false
    }

    fun send(bytes: ByteArray) {
        val g = gatt ?: return
        val c = write?.let { g.getService(service)?.getCharacteristic(it) } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) g.writeCharacteristic(c, bytes, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)
            else @Suppress("DEPRECATION") { c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE; c.value = bytes; g.writeCharacteristic(c) }
        }
    }

    private val cb = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                backoffMs = 2_000
                g.requestMtu(247)
            } else {
                connected = false
                if (address != null) main.postDelayed({ runCatching { g.close() }; if (gatt === g) { gatt = null; open() } }, backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(60_000)
            }
        }

        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) { g.discoverServices() }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val c = g.getService(service)?.getCharacteristic(notify) ?: return
            g.setCharacteristicNotification(c, true)
            val d = c.getDescriptor(CCCD) ?: return
            if (Build.VERSION.SDK_INT >= 33) g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            else @Suppress("DEPRECATION") { d.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; g.writeDescriptor(d) }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
            connected = status == BluetoothGatt.GATT_SUCCESS
            if (connected) main.post { onReady(this@GattLink) }
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) { onData(value) }

        @Deprecated("Android 12 and older")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION") c.value?.let(onData)
        }
    }

    companion object {
        val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        /** Finds nearby devices advertising [service] for [ms]; calls [found] with (address, name) once each. */
        fun find(ctx: Context, service: UUID, ms: Long, found: (String, String) -> Unit, done: () -> Unit = {}) {
            val scanner = ctx.getSystemService(BluetoothManager::class.java)?.adapter?.bluetoothLeScanner
            if (scanner == null || !Permissions.bleScan(ctx)) { done(); return }
            val seen = HashSet<String>()
            val cb = object : ScanCallback() {
                override fun onScanResult(t: Int, r: ScanResult) {
                    val a = r.device?.address ?: return
                    if (seen.add(a)) found(a, r.scanRecord?.deviceName ?: a)
                }
            }
            runCatching {
                scanner.startScan(listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(service)).build()),
                    ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), cb)
            }
            Handler(Looper.getMainLooper()).postDelayed({ runCatching { scanner.stopScan(cb) }; done() }, ms)
        }
    }
}
