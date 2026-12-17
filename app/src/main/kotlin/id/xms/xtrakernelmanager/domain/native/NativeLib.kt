package id.xms.xtrakernelmanager.domain.native

import android.util.Log

/**
 * JNI boundary for XKM Native Rust Engine (`libxkm_native.so`).
 * Provides direct access to Linux kernel subsystems, hardware telemetry,
 * DRM/TEE security, Vulkan GPU capabilities, NPU, sensors, eBPF, and tuning.
 */
object NativeLib {
    private const val TAG = "NativeLib"

    val isLoaded: Boolean = try {
        System.loadLibrary("xkm_native")
        runCatching { Log.i(TAG, "Loaded libxkm_native.so successfully") }
        true
    } catch (t: Throwable) {
        runCatching { Log.e(TAG, "Failed to load libxkm_native.so: ${t.message}", t) }
        false
    }

    // --- Subsystem Snapshots (JSON payloads) ---

    @JvmStatic external fun getTelemetrySnapshotNative(): String
    @JvmStatic external fun getSystemInfoNative(): String
    @JvmStatic external fun getHomeSnapshotNative(): String
    @JvmStatic external fun getGpuCapabilitiesNative(): String
    @JvmStatic external fun getDrmSecurityInfoNative(): String
    @JvmStatic external fun getSensorInfoNative(): String
    @JvmStatic external fun getNpuInfoNative(): String
    @JvmStatic external fun getMediaCodecInfoNative(): String
    @JvmStatic external fun getNetworkInfoNative(): String
    @JvmStatic external fun listLoadedModulesNative(): String

    // --- FPS & Frame Timing ---

    @JvmStatic external fun readFpsNative(): Float
    @JvmStatic external fun readFpsInfoNative(): String
    @JvmStatic external fun attachFpsPidNative(pid: Int): Boolean
    @JvmStatic external fun clearFpsNative()
    @JvmStatic external fun detachFpsNative(): Boolean
    @JvmStatic external fun setFpsTargetPackageNative(pkg: String)
    @JvmStatic external fun clearFpsTargetPackageNative()
    @JvmStatic external fun isFpsEbpfAttachedNative(): Boolean
    @JvmStatic external fun getFpsAttachedPidNative(): Int
    @JvmStatic external fun setFpsTargetFpsNative(target: Float)
    @JvmStatic external fun getFpsTargetFpsNative(): Float
    @JvmStatic external fun getFpsDropCauseNative(): String

    // --- Kernel Tuning & Presets ---

    @JvmStatic external fun applyPresetNative(presetName: String): Boolean
    @JvmStatic external fun restoreDefaultsNative(): Boolean
    @JvmStatic external fun lockCpuFrequencyNative(cluster: Int, freqKhz: Long): Boolean
    @JvmStatic external fun unlockCpuFrequencyNative(cluster: Int): Boolean
    @JvmStatic external fun setGovernorNative(cluster: Int, governor: String): Boolean
    @JvmStatic external fun setSwappinessNative(swappiness: Int): Boolean

    // --- Binder Power & Thermal ---

    @JvmStatic external fun isPowerSaveModeNative(): Boolean
    @JvmStatic external fun setPowerSaveModeNative(enabled: Boolean): Boolean
    @JvmStatic external fun setPowerModeNative(mode: Int, enabled: Boolean): Boolean
    @JvmStatic external fun isPowerModeSupportedNative(mode: Int): Boolean
    @JvmStatic external fun setPowerBoostNative(boost: Int, durationMs: Int): Boolean
    @JvmStatic external fun getThermalStatusNative(): Int
    @JvmStatic external fun getThermalHeadroomNative(forecastSeconds: Int): Float
    @JvmStatic external fun isChargingControlSupportedNative(): Boolean
    @JvmStatic external fun getChargingEnabledNative(): Boolean
    @JvmStatic external fun setChargingEnabledNative(enabled: Boolean): Boolean

    // --- Binder Display & Touch ---

    @JvmStatic external fun getActiveDisplayRefreshRateNative(): Float
    @JvmStatic external fun applyRefreshRateNative(rate: Float): Boolean
    @JvmStatic external fun isHighTouchPollingRateSupportedNative(): Boolean
    @JvmStatic external fun getHighTouchPollingRateEnabledNative(): Boolean
    @JvmStatic external fun setHighTouchPollingRateEnabledNative(enabled: Boolean): Boolean

    // --- Binder Process & Task Management ---

    @JvmStatic external fun getForegroundAppNative(): String
    @JvmStatic external fun killBackgroundProcessesNative(pkg: String): Boolean
    @JvmStatic external fun killAllBackgroundProcessesNative(): Boolean
    @JvmStatic external fun forceStopPackageNative(pkg: String): Boolean
    @JvmStatic external fun killPidsNative(pid: Int): Boolean
    @JvmStatic external fun isProcessFrozenNative(pid: Int): Boolean
    @JvmStatic external fun trimProcessMemoryNative(process: String, uid: Int, level: Int): Boolean
    @JvmStatic external fun setAppStandbyBucketNative(pkg: String, bucket: Int): Boolean
    @JvmStatic external fun getAppStandbyBucketNative(pkg: String): Int
    @JvmStatic external fun getRunningProcessesNative(): String

    // --- Binder System, Storage & Wi-Fi ---

    @JvmStatic external fun runFstrimNative(): Boolean
    @JvmStatic external fun getStorageLifeTimeNative(): String
    @JvmStatic external fun checkRecentKernelCrashesNative(): String
    @JvmStatic external fun rebootSystemNative(target: String): Boolean
    @JvmStatic external fun isWifiLowLatencyActiveNative(): Boolean
    @JvmStatic external fun setWifiLowLatencyLockNative(enabled: Boolean): Boolean

    // --- Kernel Modules ---

    @JvmStatic external fun loadKernelModuleNative(path: String, params: String): Boolean
    @JvmStatic external fun unloadKernelModuleNative(name: String): Boolean
    @JvmStatic external fun getModuleParametersNative(name: String): String
    @JvmStatic external fun setModuleParameterNative(module: String, param: String, value: String): Boolean
    @JvmStatic external fun listKernelDriversNative(): String

    // --- Native Logging ---

    @JvmStatic external fun getNativeLogsNative(limit: Int): String
    @JvmStatic external fun setNativeLogLevelNative(level: Int)

    // --- Safe Fallback Wrappers ---

    fun safeGetTelemetry(): String = safeCall("{}") { getTelemetrySnapshotNative() }
    fun safeGetSystemInfo(): String = safeCall("{}") { getSystemInfoNative() }
    fun safeGetHomeSnapshot(): String = safeCall("{}") { getHomeSnapshotNative() }
    fun safeGetGpuCapabilities(): String = safeCall("{}") { getGpuCapabilitiesNative() }
    fun safeGetDrmSecurity(): String = safeCall("{}") { getDrmSecurityInfoNative() }
    fun safeGetSensorInfo(): String = safeCall("{}") { getSensorInfoNative() }
    fun safeGetNpuInfo(): String = safeCall("{}") { getNpuInfoNative() }
    fun safeGetMediaCodecInfo(): String = safeCall("{}") { getMediaCodecInfoNative() }
    fun safeGetNetworkInfo(): String = safeCall("{}") { getNetworkInfoNative() }
    fun safeListLoadedModules(): String = safeCall("[]") { listLoadedModulesNative() }
    fun safeReadFps(): Float = safeCall(-1.0f) { readFpsNative() }
    fun safeReadFpsInfo(): String = safeCall("{}") { readFpsInfoNative() }
    fun safeIsFpsEbpfAttached(): Boolean = safeCall(false) { isFpsEbpfAttachedNative() }
    fun safeGetFpsTargetFps(): Float = safeCall(0f) { getFpsTargetFpsNative() }
    fun safeGetFpsDropCause(): String = safeCall("") { getFpsDropCauseNative() }

    fun safeApplyPreset(presetName: String): Boolean = safeCall(false) { applyPresetNative(presetName) }
    fun safeRestoreDefaults(): Boolean = safeCall(false) { restoreDefaultsNative() }
    fun safeLockCpuFrequency(cluster: Int, freqKhz: Long): Boolean =
        safeCall(false) { lockCpuFrequencyNative(cluster, freqKhz) }
    fun safeUnlockCpuFrequency(cluster: Int): Boolean =
        safeCall(false) { unlockCpuFrequencyNative(cluster) }
    fun safeSetGovernor(cluster: Int, governor: String): Boolean =
        safeCall(false) { setGovernorNative(cluster, governor) }
    fun safeSetSwappiness(swappiness: Int): Boolean = safeCall(false) { setSwappinessNative(swappiness) }

    fun safeIsPowerSaveMode(): Boolean = safeCall(false) { isPowerSaveModeNative() }
    fun safeSetPowerSaveMode(enabled: Boolean): Boolean = safeCall(false) { setPowerSaveModeNative(enabled) }
    fun safeGetThermalStatus(): Int = safeCall(-1) { getThermalStatusNative() }
    fun safeGetThermalHeadroom(forecastSeconds: Int = 10): Float =
        safeCall(-1.0f) { getThermalHeadroomNative(forecastSeconds) }
    fun safeIsChargingControlSupported(): Boolean = safeCall(false) { isChargingControlSupportedNative() }
    fun safeGetChargingEnabled(): Boolean = safeCall(true) { getChargingEnabledNative() }
    fun safeSetChargingEnabled(enabled: Boolean): Boolean = safeCall(false) { setChargingEnabledNative(enabled) }

    fun safeGetActiveDisplayRefreshRate(): Float = safeCall(0f) { getActiveDisplayRefreshRateNative() }
    fun safeApplyRefreshRate(rate: Float): Boolean = safeCall(false) { applyRefreshRateNative(rate) }
    fun safeIsHighTouchPollingRateSupported(): Boolean =
        safeCall(false) { isHighTouchPollingRateSupportedNative() }
    fun safeGetHighTouchPollingRateEnabled(): Boolean =
        safeCall(false) { getHighTouchPollingRateEnabledNative() }
    fun safeSetHighTouchPollingRateEnabled(enabled: Boolean): Boolean =
        safeCall(false) { setHighTouchPollingRateEnabledNative(enabled) }

    fun safeKillAllBackgroundProcesses(): Boolean = safeCall(false) { killAllBackgroundProcessesNative() }
    fun safeGetRunningProcesses(): String = safeCall("[]") { getRunningProcessesNative() }

    fun safeRunFstrim(): Boolean = safeCall(false) { runFstrimNative() }
    fun safeGetStorageLifeTime(): String = safeCall("{}") { getStorageLifeTimeNative() }
    fun safeCheckRecentKernelCrashes(): String = safeCall("[]") { checkRecentKernelCrashesNative() }
    fun safeIsWifiLowLatencyActive(): Boolean = safeCall(false) { isWifiLowLatencyActiveNative() }
    fun safeSetWifiLowLatencyLock(enabled: Boolean): Boolean =
        safeCall(false) { setWifiLowLatencyLockNative(enabled) }

    fun safeSetFpsTargetFps(target: Float): Boolean = safeCallUnit { setFpsTargetFpsNative(target) }
    fun safeGetNativeLogs(limit: Int = 100): String = safeCall("[]") { getNativeLogsNative(limit) }

    private inline fun <T> safeCall(fallback: T, block: () -> T): T {
        if (!isLoaded) return fallback
        return runCatching(block).getOrDefault(fallback)
    }

    private inline fun safeCallUnit(block: () -> Unit): Boolean {
        if (!isLoaded) return false
        return runCatching(block).isSuccess
    }
}
