package id.xms.xtrakernelmanager.domain.native

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import id.xms.xtrakernelmanager.R
import id.xms.xtrakernelmanager.domain.device.CpuClusterSpec
import id.xms.xtrakernelmanager.domain.device.DisplayDetailSpec
import id.xms.xtrakernelmanager.domain.device.DisplayModeSpec
import id.xms.xtrakernelmanager.domain.device.ProcessorDetailSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Maps live JNI subsystem payloads and Android OS display/hardware APIs into UI detail specs.
 * Missing fields remain explicitly labeled "Unavailable" instead of fabricated numbers.
 */
object LiveSpecMappers {

    suspend fun loadProcessorDetail(): Pair<ProcessorDetailSpec, TelemetryDomainData> =
        withContext(Dispatchers.IO) {
            val telemetry = NativeInfoRepository.parseTelemetry(NativeLib.safeGetTelemetry())
            val system = NativeInfoRepository.parseSystem(NativeLib.safeGetSystemInfo())
            val spec = mapProcessorDetail(telemetry, system)
            spec to telemetry
        }

    suspend fun loadDisplayDetail(context: Context): DisplayDetailSpec =
        withContext(Dispatchers.IO) {
            val drm = NativeInfoRepository.parseDrm(NativeLib.safeGetDrmSecurity())
            val gpu = NativeInfoRepository.parseGpu(NativeLib.safeGetGpuCapabilities())
            val npu = NativeInfoRepository.parseNpu(NativeLib.safeGetNpuInfo())
            val activeRate = NativeLib.safeGetActiveDisplayRefreshRate()
            mapDisplayDetail(context, drm, gpu, npu, activeRate)
        }

    internal fun mapProcessorDetail(
        telemetry: TelemetryDomainData,
        system: SystemDomainData,
    ): ProcessorDetailSpec {
        val partNumber = system.socModel.ifBlank { telemetry.cpuModel }.ifBlank { "Unavailable" }
        val vendor = system.socManufacturer.displayVendorName().ifBlank { "System SoC" }

        // Sort clusters descending by max frequency so Prime/Big appear first, Little last.
        val sortedClusters = telemetry.clusters.sortedByDescending { it.maxFreqKhz }
        val clusterSpecs = sortedClusters.mapIndexed { idx, c ->
            val label = when {
                sortedClusters.size >= 3 && idx == 0 -> "Prime Cluster"
                sortedClusters.size >= 2 && idx == sortedClusters.lastIndex -> "Efficiency Cluster"
                idx == 0 -> "Performance Cluster"
                else -> "Big Cluster"
            }
            CpuClusterSpec(
                clusterName = "$label (Policy ${c.clusterNumber})",
                coreCount = c.cores.size.coerceAtLeast(1),
                architecture = if (c.cores.isNotEmpty()) "CPU ${c.cores.joinToString(",")}" else "Policy ${c.clusterNumber}",
                maxFrequency = formatFreqKhz(c.maxFreqKhz),
                minFrequency = formatFreqKhz(c.minFreqKhz),
                l2Cache = "Governor: ${c.governor.ifBlank { "unknown" }}",
            )
        }

        val topologySummary = if (sortedClusters.isNotEmpty()) {
            val counts = sortedClusters.map { it.cores.size.coerceAtLeast(1) }.reversed().joinToString(" + ")
            "${telemetry.coreCount} Cores ($counts)"
        } else if (telemetry.coreCount > 0) {
            "${telemetry.coreCount} Cores"
        } else {
            "Unavailable"
        }

        val minAll = sortedClusters.minOfOrNull { it.minFreqKhz } ?: 0
        val maxAll = sortedClusters.maxOfOrNull { it.maxFreqKhz } ?: 0
        val freqRange = if (minAll > 0 && maxAll > 0) {
            "${minAll / 1000} MHz - ${maxAll / 1000} MHz"
        } else {
            "Unavailable"
        }

        val activeGov = sortedClusters.firstOrNull()?.governor?.ifBlank { "unknown" } ?: "Unavailable"
        val availableGovs = sortedClusters.flatMap { it.availableGovernors }.distinct()
        val abis = system.instructionSets.joinToString(", ").ifBlank {
            Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "arm64-v8a" }
        }

        return ProcessorDetailSpec(
            commercialName = partNumber,
            partNumber = partNumber,
            vendor = vendor,
            fabrication = system.hardware.ifBlank { "Unavailable" },
            instructionSet = abis,
            cpuTopology = topologySummary,
            clusters = clusterSpecs,
            l1CacheText = "Kernel Load: ${"%.1f".format(Locale.ROOT, telemetry.cpuLoadPct)}%",
            l2CacheTotal = "${telemetry.clusterCount} Frequency Domains",
            l3SharedCache = if (telemetry.cpuTempC > 0f) {
                "${"%.1f".format(Locale.ROOT, telemetry.cpuTempC)} °C CPU Thermal"
            } else {
                "Thermal sensor unavailable"
            },
            systemLevelCache = system.kernelVersion.ifBlank { "Linux Kernel" },
            activeGovernor = activeGov,
            availableGovernors = availableGovs,
            energyModel = "EAS / cpufreq (${activeGov})",
            frequencyRange = freqRange,
            idleStates = listOfNotNull(
                system.board.takeIf { it.isNotBlank() }?.let { "Board: $it" },
                system.hardware.takeIf { it.isNotBlank() }?.let { "HAL: $it" },
            ),
            supportedAbis = abis,
            vectorExtensions = emptyList(),
            cryptoExtensions = emptyList(),
            logoRes = resolveSocLogo(vendor, partNumber),
        )
    }

    internal fun mapDisplayDetail(
        context: Context,
        drm: DrmDomainData,
        gpu: GpuDomainData,
        npu: NpuDomainData,
        nativeRefreshRateHz: Float,
    ): DisplayDetailSpec {
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = context.resources.displayMetrics

        val activeMode = display?.mode
        val width = activeMode?.physicalWidth?.takeIf { it > 0 } ?: metrics.widthPixels
        val height = activeMode?.physicalHeight?.takeIf { it > 0 } ?: metrics.heightPixels
        val resolutionText = if (width > 0 && height > 0) "$width x $height" else "Unavailable"

        val activeRefresh = when {
            nativeRefreshRateHz > 0f -> nativeRefreshRateHz.roundToInt()
            display != null && display.refreshRate > 0f -> display.refreshRate.roundToInt()
            else -> 0
        }

        val physWInches = if (width > 0 && metrics.xdpi > 0f) width / metrics.xdpi else 0f
        val physHInches = if (height > 0 && metrics.ydpi > 0f) height / metrics.ydpi else 0f
        val diagInches = if (physWInches > 0f && physHInches > 0f) hypot(physWInches, physHInches) else 0f
        val ppi = if (diagInches > 0f) (hypot(width.toDouble(), height.toDouble()) / diagInches).roundToInt() else 0

        val modes = buildList {
            val supported = display?.supportedModes.orEmpty()
            supported
                .sortedByDescending { it.refreshRate }
                .forEach { m ->
                    val rate = m.refreshRate.roundToInt()
                    add(
                        DisplayModeSpec(
                            resolutionText = "${m.physicalWidth} x ${m.physicalHeight}",
                            refreshRateText = "$rate Hz",
                            isActive = activeMode != null && m.modeId == activeMode.modeId,
                        ),
                    )
                }
            if (isEmpty() && drm.supportedRefreshRates.isNotEmpty()) {
                drm.supportedRefreshRates.sortedDescending().forEach { rate ->
                    add(
                        DisplayModeSpec(
                            resolutionText = resolutionText,
                            refreshRateText = "$rate Hz",
                            isActive = rate == activeRefresh,
                        ),
                    )
                }
            }
        }

        val gpuVendorUpper = gpu.vendor.uppercase(Locale.ROOT)
        val gpuPill = when {
            gpuVendorUpper.contains("QUALCOMM") || gpu.model.contains("Adreno", ignoreCase = true) -> "ADRENO"
            gpuVendorUpper.contains("ARM") || gpu.model.contains("Mali", ignoreCase = true) -> "MALI"
            gpu.vendor.isNotBlank() -> gpuVendorUpper
            else -> "GPU"
        }

        return DisplayDetailSpec(
            resolutionText = resolutionText,
            resolutionClass = when {
                width >= 1440 -> "QHD+"
                width >= 1080 -> "FHD+"
                width >= 720 -> "HD+"
                else -> "Panel"
            },
            panelTechnology = if (drm.wideColorGamut) "WCG Panel" else "Display",
            aspectRatioText = computeAspectRatio(width, height),
            activeRefreshRateText = if (activeRefresh > 0) "$activeRefresh Hz" else "Unavailable",
            screenDiagonalText = if (diagInches > 0f) "${"%.2f".format(Locale.ROOT, diagInches)}\"" else "Unavailable",
            physicalSizeText = if (diagInches > 0f) {
                "${"%.2f".format(Locale.ROOT, diagInches)}\" / ${(diagInches * 25.4f).roundToInt()} mm"
            } else {
                "Unavailable"
            },
            ppiText = if (ppi > 0) "$ppi ppi" else "Unavailable",
            densityDpiText = if (metrics.densityDpi > 0) "${metrics.densityDpi} dpi" else "Unavailable",
            gpuModelText = gpu.model.ifBlank { "Unavailable" },
            npuModelText = if (npu.isAvailable) {
                npu.vendorFamily.substringBefore(" (").ifBlank { "NPU Active" }
            } else {
                "Not detected"
            },
            hdrTypes = drm.hdrTypes.ifEmpty { listOf("SDR") },
            wideColorGamutText = if (drm.wideColorGamut) "Supported (DCI-P3)" else "Standard sRGB",
            colorDepthText = if (drm.hdrTypes.isNotEmpty()) "HDR Capable" else "8-bit",
            connectorText = drm.displayConnector.ifBlank { "Unavailable" },
            connectionStatus = drm.displayStatus.replaceFirstChar { it.uppercase() }.ifBlank { "Active" },
            gpuPillText = gpuPill,
            modes = modes,
        )
    }

    internal fun formatFreqKhz(khz: Int): String = when {
        khz <= 0 -> "Unavailable"
        khz >= 1_000_000 -> "${"%.2f".format(Locale.ROOT, khz / 1_000_000f)} GHz"
        else -> "${khz / 1000} MHz"
    }

    private fun computeAspectRatio(w: Int, h: Int): String {
        if (w <= 0 || h <= 0) return "—"
        val minDim = minOf(w, h)
        val maxDim = maxOf(w, h)
        val ratio = maxDim.toFloat() / minDim.toFloat()
        val normalized = (ratio * 9f).roundToInt()
        return "$normalized:9"
    }

    private fun String.displayVendorName(): String = when {
        equals("qti", ignoreCase = true) || contains("qualcomm", ignoreCase = true) -> "Qualcomm"
        contains("mediatek", ignoreCase = true) || equals("mtk", ignoreCase = true) -> "MediaTek"
        contains("samsung", ignoreCase = true) -> "Samsung"
        contains("google", ignoreCase = true) -> "Google"
        else -> this
    }

    private fun resolveSocLogo(vendor: String, model: String): Int {
        val id = "$vendor $model".lowercase(Locale.ROOT)
        return when {
            listOf("qualcomm", "qti", "snapdragon", "sm").any { id.contains(it) } -> R.drawable.ic_snapdragon
            listOf("exynos", "samsung").any { id.contains(it) } -> R.drawable.ic_exynos
            listOf("kirin", "hisilicon").any { id.contains(it) } -> R.drawable.ic_kirin
            listOf("mediatek", "mtk", "dimensity", "helio", "mt6").any { id.contains(it) } -> R.drawable.ic_mediatek
            listOf("tensor", "google").any { id.contains(it) } -> R.drawable.ic_tensor
            else -> R.drawable.ic_tech_android
        }
    }
}
