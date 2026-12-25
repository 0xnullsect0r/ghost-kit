package dev.nullsect0r.ghostkit.scan

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.os.SystemClock
import android.util.Log
import dev.nullsect0r.ghostkit.core.Radio
import dev.nullsect0r.ghostkit.core.detect.Advert
import dev.nullsect0r.ghostkit.core.scan.BleScan
import dev.nullsect0r.ghostkit.core.scan.BleStartGate
import dev.nullsect0r.ghostkit.core.scan.ScanPolicy
import dev.nullsect0r.ghostkit.core.sig.SignatureDb
import java.util.UUID

/**
 * BLE advertisements (PLAN §5.1, §8). One long-running scan, restarted only when the policy changes and never more
 * than 4 times in 30 s (Android silently throttles the 5th). Screen-off and low-power scans carry ScanFilters built
 * from the signature database (company IDs, service UUIDs, service-data UUIDs) so they keep working with the
 * screen off; payload checks the filters can't express happen in the classifier.
 */
@SuppressLint("MissingPermission") // checked in unavailable(); the service only starts sources that are available
class BleSource(private val ctx: Context, private val db: SignatureDb, private val sink: AdvertSink) : RadioSource {
    override val name = "ble"
    private val manager = ctx.getSystemService(BluetoothManager::class.java)
    private val gate = BleStartGate()

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) { toAdvert(result)?.let(sink::onAdvert) }
        override fun onBatchScanResults(results: MutableList<ScanResult>) { results.forEach { onScanResult(0, it) } }
        override fun onScanFailed(errorCode: Int) {
            Log.w(TAG, "BLE scan failed: $errorCode")
            gate.failed(gate.running) // retried by retryPending() within the start budget
        }
    }

    override fun unavailable(): String? {
        if (!Permissions.bleScan(ctx)) return "permission"
        val adapter = manager?.adapter ?: return "unsupported"
        if (!adapter.isEnabled) return "bluetooth_off"
        return null
    }

    // apply() comes from the main thread (mode, screen), retryPending() from the scan thread: one at a time.
    @Synchronized override fun apply(policy: ScanPolicy) {
        if (unavailable() != null) { stop(); return }
        val scanner = manager.adapter.bluetoothLeScanner ?: return
        val start = gate.request(policy, SystemClock.elapsedRealtime()) ?: return // running, or held back for retryPending()
        runCatching { scanner.stopScan(callback) }
        if (start.ble == BleScan.OFF) { gate.started(start); return }
        val settings = ScanSettings.Builder()
            .setScanMode(
                when (start.ble) {
                    BleScan.OPPORTUNISTIC -> ScanSettings.SCAN_MODE_OPPORTUNISTIC
                    BleScan.LOW_POWER -> ScanSettings.SCAN_MODE_LOW_POWER
                    BleScan.BALANCED -> ScanSettings.SCAN_MODE_BALANCED
                    else -> ScanSettings.SCAN_MODE_LOW_LATENCY
                },
            )
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setReportDelay(0)
            .apply {
                // Extended advertising and Coded PHY (Long Range Remote ID) where the phone supports them.
                if (manager.adapter.isLeExtendedAdvertisingSupported) {
                    setLegacy(false)
                    setPhy(ScanSettings.PHY_LE_ALL_SUPPORTED)
                }
            }
            .build()
        val filters = if (start.bleUnfiltered) null else filters
        runCatching { scanner.startScan(filters, settings, callback) }
            .onSuccess { gate.started(start) }
            .onFailure { Log.w(TAG, "startScan: $it"); gate.failed(start) }
    }

    /** Called once a second by the controller: applies a change (or a failed start) the start budget held back. */
    @Synchronized fun retryPending() { gate.pending?.let { apply(it) } }

    @Synchronized override fun stop() {
        runCatching { manager?.adapter?.bluetoothLeScanner?.stopScan(callback) }
        gate.stopped()
    }

    /** One filter per company ID, service UUID and service-data UUID the database uses (deduplicated). */
    private val filters: List<ScanFilter> by lazy {
        val m = db.signatures.map { it.match }
        val companies = m.mapNotNull { it.companyId }.toSet()
        val services = m.flatMap { it.serviceUuid.orEmpty() }.toSet()
        val serviceData = m.flatMap { it.serviceDataUuid.orEmpty() }.toSet()
        companies.map { ScanFilter.Builder().setManufacturerData(it, ByteArray(0)).build() } +
            services.map { ScanFilter.Builder().setServiceUuid(ParcelUuid(uuid(it))).build() } +
            serviceData.map { ScanFilter.Builder().setServiceData(ParcelUuid(uuid(it)), ByteArray(0)).build() }
    }

    private fun toAdvert(r: ScanResult): Advert? {
        val rec = r.scanRecord ?: return null
        val addr = r.device?.address?.uppercase()
        val mfg = HashMap<Int, ByteArray>()
        rec.manufacturerSpecificData?.let { sa -> for (i in 0 until sa.size()) mfg[sa.keyAt(i)] = sa.valueAt(i) }
        return Advert(
            radio = Radio.BLE,
            address = addr,
            publicAddress = addr != null && isPublic(r.device, addr),
            rssi = r.rssi,
            timeMs = System.currentTimeMillis(),
            name = rec.deviceName,
            serviceUuids = rec.serviceUuids.orEmpty().map { it.uuid.toString() },
            serviceData = rec.serviceData.orEmpty().mapKeys { it.key.uuid.toString() },
            manufacturerData = mfg,
        )
    }

    companion object {
        private const val TAG = "GhostKitBle"
        private const val BASE = "-0000-1000-8000-00805f9b34fb"
        fun uuid(s: String): UUID = UUID.fromString(if (s.length == 4) "0000$s$BASE" else s)

        /**
         * Android 15+ tells us the address type. Before that, the BLE address structure is the best hint: the top
         * two bits 01 mark a resolvable private address (what phones and most trackers use), never a vendor prefix.
         */
        fun isPublic(d: BluetoothDevice?, addr: String): Boolean {
            if (Build.VERSION.SDK_INT >= 35 && d != null) return d.addressType == BluetoothDevice.ADDRESS_TYPE_PUBLIC
            val top = addr.substring(0, 2).toInt(16) shr 6
            return top != 0b01
        }
    }
}
