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
        val nativeSnapshot = JSONObject(NativeLib.safeGetHomeSnapshot())
        val device = nativeSnapshot.optJSONObject("device")
        val processor = nativeSnapshot.optJSONObject("processor")
        val operatingSystem = nativeSnapshot.optJSONObject("operating_system")
        val battery = nativeSnapshot.optJSONObject("battery")
        val androidBattery = readAndroidBattery(context)
        val gpuModel = processor?.nonBlank("gpu_model")?.takeUnless {
            it.equals("Unknown", true) || it.equals("Generic GPU", true)
        }.orEmpty()

        HomeSnapshot(
            device = HomeDeviceInfo(
                manufacturer = device?.nonBlank("manufacturer") ?: Build.MANUFACTURER.orEmpty(),
                model = device?.nonBlank("model") ?: Build.MODEL.orEmpty(),
                deviceName = device?.nonBlank("device_name") ?: Build.MODEL.orEmpty(),
                codename = device?.nonBlank("codename") ?: Build.DEVICE.orEmpty(),
                board = device?.nonBlank("board") ?: Build.BOARD.orEmpty(),
                kernelVersion = device?.nonBlank("kernel_version")
                    ?: System.getProperty("os.version").orEmpty(),
            ),
            processor = HomeProcessorInfo(
                model = processor?.nonBlank("model")
                    ?.takeUnless { it.equals("Unknown", true) }.orEmpty(),
                marketingName = processor?.nonBlank("marketing_name").orEmpty(),
                manufacturer = processor?.nonBlank("manufacturer").orEmpty(),
                coreCount = processor?.optIntOrNull("core_count")
                    ?: Runtime.getRuntime().availableProcessors().takeIf { it > 0 },
                gpuModel = gpuModel,
            ),
            display = readDisplay(context, gpuModel),
            operatingSystem = HomeOperatingSystemInfo(
                version = operatingSystem?.nonBlank("version")
                    ?: "Android ${Build.VERSION.RELEASE}",
                apiLevel = operatingSystem?.optIntOrNull("api_level") ?: Build.VERSION.SDK_INT,
            ),
            battery = HomeBatteryInfo(
                levelPercent = battery?.optIntValueOrNull("level_percent")
                    ?.takeIf { it in 0..100 } ?: androidBattery.levelPercent,
                status = battery?.nonBlank("status") ?: androidBattery.status,
                isCharging = battery?.optBooleanOrNull("is_charging") ?: androidBattery.isCharging,
                temperatureC = battery?.optFloatOrNull("temperature_c")
                    ?: androidBattery.temperatureC,
                health = battery?.nonBlank("health")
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

    private fun JSONObject.optIntValueOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    private fun JSONObject.optBooleanOrNull(key: String): Boolean? =
        if (has(key) && !isNull(key)) optBoolean(key) else null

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
