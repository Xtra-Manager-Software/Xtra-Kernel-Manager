package id.xms.xtrakernelmanager.domain.home

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.view.Display
import id.xms.xtrakernelmanager.domain.native.NativeLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Reads only the system data used on the home screen. */
object HomeSnapshotRepository {

    suspend fun load(context: Context): HomeSnapshot = withContext(Dispatchers.IO) {
        val system = JSONObject(NativeLib.safeGetSystemInfo())
        val telemetry = JSONObject(NativeLib.safeGetTelemetry())
        val cpu = telemetry.optJSONObject("cpu")
        val gpu = telemetry.optJSONObject("gpu")
        val battery = telemetry.optJSONObject("battery")
        val thermal = telemetry.optJSONObject("thermal")
        val androidBattery = readAndroidBattery(context)
        val gpuModel = gpu?.nonBlank("model")?.takeUnless {
            it.equals("Unknown", true) || it.equals("Generic GPU", true)
        }.orEmpty()

        HomeSnapshot(
            device = HomeDeviceInfo(
                manufacturer = system.nonBlank("brand") ?: Build.MANUFACTURER.orEmpty(),
                model = system.nonBlank("device_model") ?: Build.MODEL.orEmpty(),
                deviceName = system.nonBlank("device_name") ?: Build.MODEL.orEmpty(),
                codename = system.nonBlank("device_codename") ?: Build.DEVICE.orEmpty(),
                board = system.nonBlank("board") ?: Build.BOARD.orEmpty(),
                kernelVersion = system.nonBlank("kernel_version")
                    ?: System.getProperty("os.version").orEmpty(),
            ),
            processor = HomeProcessorInfo(
                model = cpu?.nonBlank("model")?.takeUnless { it.equals("Unknown", true) }
                    ?: system.nonBlank("soc_model").orEmpty(),
                manufacturer = system.nonBlank("soc_manufacturer").orEmpty(),
                coreCount = cpu?.optJSONArray("cores")?.length()
                    ?.takeIf { it > 0 } ?: Runtime.getRuntime().availableProcessors(),
                gpuModel = gpuModel,
            ),
            display = readDisplay(context, gpuModel),
            operatingSystem = HomeOperatingSystemInfo(
                version = system.nonBlank("os_name") ?: "Android ${Build.VERSION.RELEASE}",
                apiLevel = system.optIntOrNull("api_level") ?: Build.VERSION.SDK_INT,
            ),
            battery = HomeBatteryInfo(
                levelPercent = battery?.optIntOrNull("level_pct")
                    ?.takeIf { it in 1..100 } ?: androidBattery.levelPercent,
                status = battery?.nonBlank("status") ?: androidBattery.status,
                isCharging = battery?.optBoolean("is_charging") ?: androidBattery.isCharging,
                temperatureC = thermal?.optFloatOrNull("battery_temp_c")
                    ?.takeIf { it > 0f } ?: battery?.optFloatOrNull("temp_c")
                    ?.takeIf { it > 0f } ?: androidBattery.temperatureC,
                health = battery?.nonBlank("health")
                    ?.takeUnless { it.equals("Unknown", true) }
                    ?: androidBattery.health,
                voltageV = battery?.optFloatOrNull("voltage_v")
                    ?.takeIf { it > 0f } ?: androidBattery.voltageV,
                capacityMah = battery?.optIntOrNull("capacity_mah"),
            ),
        )
    }

    private fun readDisplay(context: Context, gpuModel: String?): HomeDisplayInfo {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            ?: return HomeDisplayInfo()
        val metrics = context.resources.displayMetrics

        val mode = display.mode
        val width = mode.physicalWidth.takeIf { it > 0 }
        val height = mode.physicalHeight.takeIf { it > 0 }
        val physicalWidthInches = width?.toFloat()?.div(metrics.xdpi)
            ?.takeIf { metrics.xdpi > 0f && it.isFinite() && it > 0f }
        val physicalHeightInches = height?.toFloat()?.div(metrics.ydpi)
            ?.takeIf { metrics.ydpi > 0f && it.isFinite() && it > 0f }
        val diagonalInches = if (physicalWidthInches != null && physicalHeightInches != null) {
            hypot(physicalWidthInches, physicalHeightInches)
        } else {
            null
        }

        return HomeDisplayInfo(
            gpuModel = gpuModel.orEmpty(),
            refreshRateHz = display.refreshRate.takeIf { it.isFinite() && it > 0f },
            widthPixels = width,
            heightPixels = height,
            pixelDensityPpi = diagonalInches?.let {
                (hypot(width!!.toDouble(), height!!.toDouble()) / it).roundToInt()
            },
            physicalDiagonalMm = diagonalInches?.let { (it * MILLIMETERS_PER_INCH).roundToInt() },
        )
    }

    private fun readAndroidBattery(context: Context): AndroidBatteryInfo = runCatching {
        val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return AndroidBatteryInfo()
        val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val levelPercent = if (level >= 0 && scale > 0) (level * 100) / scale else null
        val statusText = when (status.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> ""
        }
        val healthText = when (status.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> ""
        }

        AndroidBatteryInfo(
            levelPercent = levelPercent,
            status = statusText,
            isCharging = status.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ==
                BatteryManager.BATTERY_STATUS_CHARGING,
            temperatureC = status.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
                .takeIf { it >= 0 }?.div(10f),
            health = healthText,
            voltageV = status.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
                .takeIf { it > 0 }?.div(1000f),
        )
    }.getOrDefault(AndroidBatteryInfo())

    private fun JSONObject.nonBlank(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() && it != "null" }
    }

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key).takeIf { it > 0 } else null

    private fun JSONObject?.optFloatOrNull(key: String): Float? {
        if (this == null || !has(key) || isNull(key)) return null
        return optDouble(key).toFloat().takeIf { it.isFinite() }
    }

    private data class AndroidBatteryInfo(
        val levelPercent: Int? = null,
        val status: String = "",
        val isCharging: Boolean = false,
        val temperatureC: Float? = null,
        val health: String = "",
        val voltageV: Float? = null,
    )

    private const val MILLIMETERS_PER_INCH = 25.4f
}
