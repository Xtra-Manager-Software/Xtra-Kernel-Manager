package id.xms.xtrakernelmanager.domain.native

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.runtime.Immutable
import id.xms.xtrakernelmanager.domain.root.RootManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Immutable
enum class TuningPreset(val nativeKey: String, val label: String, val summary: String) {
    POWERSAVE("powersave", "Save", "Low clocks, powersave governor, higher swap"),
    BALANCED("balance", "Balanced", "Dynamic schedutil scaling & default thermal"),
    PERFORMANCE("performance", "Boost", "High clocks, performance governor, cache trim"),
    GAMING("gaming", "Gaming", "Sustained peak clocks & lowest swappiness"),
}

@Immutable
data class TuningSnapshot(
    val isNativeLoaded: Boolean = false,
    val hasRootAccess: Boolean = false,
    val telemetry: TelemetryDomainData = TelemetryDomainData(),
    val gpu: GpuDomainData = GpuDomainData(),
    val activeRefreshRateHz: Int = 0,
    val supportedRefreshRatesHz: List<Int> = emptyList(),
    val highTouchPollingSupported: Boolean = false,
    val highTouchPollingEnabled: Boolean = false,
    val powerSaveMode: Boolean = false,
    val thermalStatusCode: Int = -1,
    val thermalHeadroom: Float = -1f,
    val chargingControlSupported: Boolean = false,
    val chargingEnabled: Boolean = true,
    val wifiLowLatencyActive: Boolean = false,
    val storageHealth: StorageHealthData = StorageHealthData(),
    val recentCrashes: List<KernelCrashData> = emptyList(),
    val loadedModulesCount: Int = 0,
) {
    val thermalStatusLabel: String
        get() = when (thermalStatusCode) {
            0 -> "Nominal"
            1 -> "Light"
            2 -> "Moderate"
            3 -> "Severe"
            4 -> "Critical"
            5 -> "Emergency"
            6 -> "Shutdown"
            else -> "Unavailable"
        }
}

/**
 * Coordinates read/write operations against Rust JNI tuning, power, display,
 * memory, and storage bridges. Every write returns whether the kernel/Binder call succeeded.
 */
object TuningRepository {

    suspend fun loadSnapshot(context: Context): TuningSnapshot = withContext(Dispatchers.IO) {
        val isLoaded = NativeLib.isLoaded
        val hasRoot = runCatching { RootManager.isRootAvailable() }.getOrDefault(false)

        val telemetry = NativeInfoRepository.parseTelemetry(NativeLib.safeGetTelemetry())
        val gpu = NativeInfoRepository.parseGpu(NativeLib.safeGetGpuCapabilities())
        val drm = NativeInfoRepository.parseDrm(NativeLib.safeGetDrmSecurity())
        val modules = NativeInfoRepository.parseModules(NativeLib.safeListLoadedModules())
        val storage = NativeInfoRepository.parseStorageHealth(NativeLib.safeGetStorageLifeTime())
        val crashes = NativeInfoRepository.parseKernelCrashes(NativeLib.safeCheckRecentKernelCrashes())

        val displaySupportedRates = readAndroidRefreshRates(context)
        val combinedRates = (drm.supportedRefreshRates + displaySupportedRates)
            .filter { it > 0 }
            .distinct()
            .sorted()

        val binderRate = NativeLib.safeGetActiveDisplayRefreshRate().roundToInt()
        val activeRate = if (binderRate > 0) binderRate else readActiveDisplayRefreshRate(context)

        val touchSupported = NativeLib.safeIsHighTouchPollingRateSupported()
        val touchEnabled = if (touchSupported) NativeLib.safeGetHighTouchPollingRateEnabled() else false

        val chargingSupported = NativeLib.safeIsChargingControlSupported()
        val chargingEnabled = if (chargingSupported) NativeLib.safeGetChargingEnabled() else true

        TuningSnapshot(
            isNativeLoaded = isLoaded,
            hasRootAccess = hasRoot,
            telemetry = telemetry,
            gpu = gpu,
            activeRefreshRateHz = activeRate,
            supportedRefreshRatesHz = combinedRates,
            highTouchPollingSupported = touchSupported,
            highTouchPollingEnabled = touchEnabled,
            powerSaveMode = NativeLib.safeIsPowerSaveMode(),
            thermalStatusCode = NativeLib.safeGetThermalStatus(),
            thermalHeadroom = NativeLib.safeGetThermalHeadroom(10),
            chargingControlSupported = chargingSupported,
            chargingEnabled = chargingEnabled,
            wifiLowLatencyActive = NativeLib.safeIsWifiLowLatencyActive(),
            storageHealth = storage,
            recentCrashes = crashes,
            loadedModulesCount = modules.totalCount,
        )
    }

    suspend fun applyPreset(preset: TuningPreset): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeApplyPreset(preset.nativeKey)
    }

    suspend fun restoreDefaults(): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeRestoreDefaults()
    }

    suspend fun setGovernor(cluster: Int, governor: String): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeSetGovernor(cluster, governor)
    }

    suspend fun lockClusterMaxFreq(cluster: Int, freqKhz: Long): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeLockCpuFrequency(cluster, freqKhz)
    }

    suspend fun unlockClusterFreq(cluster: Int): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeUnlockCpuFrequency(cluster)
    }

    suspend fun setSwappiness(value: Int): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeSetSwappiness(value.coerceIn(0, 200))
    }

    suspend fun applyRefreshRate(rateHz: Int): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeApplyRefreshRate(rateHz.toFloat())
    }

    suspend fun setHighTouchPolling(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeSetHighTouchPollingRateEnabled(enabled)
    }

    suspend fun setPowerSaveMode(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeSetPowerSaveMode(enabled)
    }

    suspend fun setWifiLowLatency(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeSetWifiLowLatencyLock(enabled)
    }

    suspend fun setChargingEnabled(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeSetChargingEnabled(enabled)
    }

    suspend fun runFstrim(): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeRunFstrim()
    }

    suspend fun killBackgroundProcesses(): Boolean = withContext(Dispatchers.IO) {
        NativeLib.safeKillAllBackgroundProcesses()
    }

    private fun readAndroidRefreshRates(context: Context): List<Int> = runCatching {
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return@runCatching emptyList()
        display.supportedModes.map { it.refreshRate.roundToInt() }.filter { it > 0 }.distinct().sorted()
    }.getOrDefault(emptyList())

    private fun readActiveDisplayRefreshRate(context: Context): Int = runCatching {
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return@runCatching 0
        display.mode.refreshRate.roundToInt()
    }.getOrDefault(0)
}
