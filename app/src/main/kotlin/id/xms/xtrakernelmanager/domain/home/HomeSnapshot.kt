package id.xms.xtrakernelmanager.domain.home

data class HomeSnapshot(
    val device: HomeDeviceInfo = HomeDeviceInfo(),
    val processor: HomeProcessorInfo = HomeProcessorInfo(),
    val display: HomeDisplayInfo = HomeDisplayInfo(),
    val operatingSystem: HomeOperatingSystemInfo = HomeOperatingSystemInfo(),
    val battery: HomeBatteryInfo = HomeBatteryInfo(),
)

data class HomeDeviceInfo(
    val manufacturer: String = "",
    val model: String = "",
    val deviceName: String = "",
    val codename: String = "",
    val board: String = "",
    val kernelVersion: String = "",
)

data class HomeProcessorInfo(
    val model: String = "",
    val marketingName: String = "",
    val manufacturer: String = "",
    val coreCount: Int? = null,
    val gpuModel: String = "",
)

data class HomeDisplayInfo(
    val gpuModel: String = "",
    val refreshRateHz: Float? = null,
    val widthPixels: Int? = null,
    val heightPixels: Int? = null,
    val pixelDensityPpi: Int? = null,
    val physicalDiagonalMm: Int? = null,
)

data class HomeOperatingSystemInfo(
    val version: String = "",
    val apiLevel: Int? = null,
)

data class HomeBatteryInfo(
    val levelPercent: Int? = null,
    val status: String = "",
    val isCharging: Boolean = false,
    val temperatureC: Float? = null,
    val health: String = "",
    val voltageV: Float? = null,
    val capacityMah: Int? = null,
)
