package id.xms.xtrakernelmanager.domain.native

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.media.MediaCodecList
import android.os.BatteryManager
import id.xms.xtrakernelmanager.domain.root.RootManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Repository for polling and assembling hardware and kernel subsystem data
 * exposed through the XKM native JNI bridge.
 * Missing kernel/HAL values remain empty or explicitly marked unavailable.
 */
object NativeInfoRepository {

    suspend fun loadAllDomains(context: Context? = null): AllNativeDomainsSnapshot = withContext(Dispatchers.IO) {
        val isLoaded = NativeLib.isLoaded

        val telemetryRaw = NativeLib.safeGetTelemetry()
        val systemRaw = NativeLib.safeGetSystemInfo()
        val gpuRaw = NativeLib.safeGetGpuCapabilities()
        val drmRaw = NativeLib.safeGetDrmSecurity()
        val sensorsRaw = NativeLib.safeGetSensorInfo()
        val npuRaw = NativeLib.safeGetNpuInfo()
        val mediaRaw = NativeLib.safeGetMediaCodecInfo()
        val networkRaw = NativeLib.safeGetNetworkInfo()
        val nativeModulesRaw = NativeLib.safeListLoadedModules()
        val modulesRaw = if (nativeModulesRaw.isNotBlank() && nativeModulesRaw != "[]") {
            nativeModulesRaw
        } else {
            val rootProc = runCatching { RootManager.readFile("/proc/modules").getOrNull() }.getOrNull()
            if (!rootProc.isNullOrBlank()) {
                convertProcModulesToJson(rootProc)
            } else {
                nativeModulesRaw
            }
        }
        val fpsRaw = NativeLib.safeReadFpsInfo()
        val fpsVal = NativeLib.safeReadFps()
        val isEbpf = NativeLib.safeIsFpsEbpfAttached()
        val dropCause = NativeLib.safeGetFpsDropCause()

        val sysBattery = readBatteryFromAndroidSystem(context)
        val sysSensors = readSensorsFromSensorManager(context)
        val sysMedia = readMediaCodecsFromSystem()

        AllNativeDomainsSnapshot(
            isNativeLoaded = isLoaded,
            telemetry = parseTelemetry(telemetryRaw, sysBattery, readSwapFromMeminfo()),
            system = parseSystem(systemRaw),
            gpu = parseGpu(gpuRaw),
            drm = parseDrm(drmRaw),
            sensors = parseSensors(sensorsRaw, sysSensors),
            npu = parseNpu(npuRaw),
            media = parseMedia(mediaRaw, sysMedia),
            network = parseNetwork(networkRaw),
            modules = parseModules(modulesRaw),
            fps = parseFps(fpsRaw, fpsVal, isEbpf, dropCause),
        )
    }

    internal data class AndroidBatteryFallback(
        val level: Int? = null,
        val tempC: Float? = null,
        val status: String = "",
        val voltageMv: Int? = null,
        val health: String = "",
        val isCharging: Boolean = false,
    )

    internal data class AndroidSensorsFallback(
        val totalCount: Int = 0,
        val namesByType: Map<String, String> = emptyMap(),
    )

    internal data class AndroidMediaFallback(
        val hwDecoderCount: Int = 0,
        val summaries: List<String> = emptyList(),
    )

    internal fun convertProcModulesToJson(content: String): String {
        val protectedSet = setOf("kernelsu", "ksud", "magisk", "apatch", "kgsl", "adreno", "mali", "pvr")
        val arr = JSONArray()
        content.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val parts = trimmed.split("\\s+".toRegex())
            if (parts.isEmpty()) return@forEach
            val name = parts[0]
            val size = parts.getOrNull(1)?.toLongOrNull() ?: 0L
            val instances = parts.getOrNull(2)?.toIntOrNull() ?: 0
            val usedByStr = parts.getOrNull(3) ?: "-"
            val state = parts.getOrNull(4) ?: "Live"

            val usedByArr = JSONArray()
            if (usedByStr != "-") {
                usedByStr.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it != "-" }
                    .forEach { usedByArr.put(it) }
            }
            val isProtected = protectedSet.any { p -> name.lowercase(Locale.ROOT).contains(p) }
            arr.put(
                JSONObject().apply {
                    put("name", name)
                    put("size_bytes", size)
                    put("instances", instances)
                    put("used_by", usedByArr)
                    put("state", state)
                    put("is_protected", isProtected)
                },
            )
        }
        return arr.toString()
    }

    internal fun parseTelemetry(
        raw: String,
        sysBattery: AndroidBatteryFallback = AndroidBatteryFallback(),
        swapFallback: Pair<Long, Long> = Pair(0L, 0L),
    ): TelemetryDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0 && sysBattery.level == null) {
            return@runCatching TelemetryDomainData(rawJson = raw.ifBlank { "{}" })
        }

        val cpu = json.optJSONObject("cpu")
        val gpu = json.optJSONObject("gpu")
        val memory = json.optJSONObject("memory")
        val battery = json.optJSONObject("battery")
        val thermal = json.optJSONObject("thermal")

        val cpuLoad = cpu?.optDouble("load_pct", -1.0)?.toFloat()?.takeIf { it >= 0f } ?: 0f
        val cpuModel = cpu?.optSafeString("model", "").orEmpty()

        val clustersArr = cpu?.optJSONArray("clusters")
        val clusters = buildList {
            if (clustersArr != null) {
                for (i in 0 until clustersArr.length()) {
                    val obj = clustersArr.optJSONObject(i) ?: continue
                    val coresArr = obj.optJSONArray("cores")
                    val coreNums = buildList {
                        if (coresArr != null) {
                            for (j in 0 until coresArr.length()) {
                                add(coresArr.optInt(j))
                            }
                        }
                    }
                    val govsArr = obj.optJSONArray("available_governors")
                    val govs = buildList {
                        if (govsArr != null) {
                            for (j in 0 until govsArr.length()) {
                                val g = govsArr.optString(j)
                                if (g.isNotBlank() && g != "null") add(g)
                            }
                        }
                    }
                    add(
                        CpuClusterData(
                            clusterNumber = obj.optInt("cluster_number", i),
                            cores = coreNums,
                            maxFreqKhz = obj.optInt("max_freq", 0),
                            minFreqKhz = obj.optInt("min_freq", 0),
                            curMinFreqKhz = obj.optInt("current_min_freq", 0),
                            curMaxFreqKhz = obj.optInt("current_max_freq", 0),
                            governor = obj.optSafeString("governor", ""),
                            availableGovernors = govs,
                            policyPath = obj.optSafeString("policy_path", ""),
                        ),
                    )
                }
            }
        }

        val coresArr = cpu?.optJSONArray("cores")
        val cores = buildList {
            if (coresArr != null) {
                for (i in 0 until coresArr.length()) {
                    val obj = coresArr.optJSONObject(i) ?: continue
                    add(
                        CpuCoreData(
                            coreNumber = obj.optInt("core", i),
                            online = obj.optBoolean("online", true),
                            currentFreqKhz = obj.optInt("freq", 0),
                            minFreqKhz = obj.optInt("min_freq", 0),
                            maxFreqKhz = obj.optInt("max_freq", 0),
                            governor = obj.optSafeString("governor", ""),
                        ),
                    )
                }
            }
        }

        val coreCount = cores.size.takeIf { it > 0 }
            ?: clusters.sumOf { it.cores.size }
        val clusterCount = clusters.size

        val gpuModel = gpu?.optSafeString("model", "").orEmpty()
        val gpuVendor = gpu?.optSafeString("vendor", "").orEmpty()
        val gpuFreq = gpu?.optInt("freq_mhz", 0)?.coerceAtLeast(0) ?: 0
        val gpuLoad = gpu?.optInt("load_pct", 0)?.coerceAtLeast(0) ?: 0

        val memUsed = memory?.optLong("used_mb", 0L)?.coerceAtLeast(0L) ?: 0L
        val memTotal = memory?.optLong("total_mb", 0L)?.coerceAtLeast(0L) ?: 0L
        val memAvail = memory?.optLong("available_mb", 0L)?.coerceAtLeast(0L) ?: 0L
        var zramUsed = memory?.optLong("zram_used_mb", 0L)?.coerceAtLeast(0L) ?: 0L
        var zramTotal = memory?.optLong("zram_total_mb", 0L)?.coerceAtLeast(0L) ?: 0L
        val swappiness = memory?.optInt("swappiness", -1) ?: -1

        if (zramTotal <= 0L && swapFallback.first > 0L) {
            zramTotal = swapFallback.first
            zramUsed = swapFallback.second
        }

        val batLevel = battery?.optInt("level_pct", -1)?.takeIf { it in 0..100 }
            ?: sysBattery.level ?: 0
        val batTemp = battery?.optDouble("temp_c", Double.NaN)?.toFloat()?.takeIf { it.isFinite() && it > -40f }
            ?: sysBattery.tempC ?: 0f
        val batStatus = battery?.optSafeString("status", "")?.takeIf { it.isNotBlank() }
            ?: sysBattery.status
        val batVoltMv = battery?.optDouble("voltage_v", Double.NaN)?.toFloat()
            ?.takeIf { it.isFinite() && it > 0f }?.let { (it * 1000f).toInt() }
            ?: battery?.optInt("voltage_mv", -1)?.takeIf { it > 0 }
            ?: sysBattery.voltageMv ?: 0
        val batHealth = battery?.optSafeString("health", "")?.takeIf { it.isNotBlank() }
            ?: sysBattery.health
        val batCurr = battery?.optInt("current_ma", 0) ?: 0
        val isCharging = batStatus.equals("Charging", ignoreCase = true) || sysBattery.isCharging

        val cpuTemp = thermal?.optDouble("cpu_temp_c", 0.0)?.toFloat()?.takeIf { it.isFinite() && it > 0f } ?: 0f
        val gpuTemp = thermal?.optDouble("gpu_temp_c", 0.0)?.toFloat()?.takeIf { it.isFinite() && it > 0f } ?: 0f
        val zonesArr = thermal?.optJSONArray("zones")
        val zones = buildList {
            if (zonesArr != null) {
                for (i in 0 until zonesArr.length()) {
                    val z = zonesArr.optJSONObject(i) ?: continue
                    val zType = z.optSafeString("zone_type", z.optSafeString("name", ""))
                    val zTemp = z.optDouble("temp_c", Double.NaN).toFloat()
                    if (zType.isNotBlank() && zTemp.isFinite()) {
                        add(ThermalZoneData(zoneType = zType, tempC = zTemp))
                    }
                }
            }
        }
        val fgApp = json.optSafeString("foreground_app", "").takeIf { it.isNotBlank() }

        val metrics = buildList {
            if (cpu != null) {
                add(
                    MetricItem(
                        label = "CPU Load",
                        value = "${"%.1f".format(Locale.ROOT, cpuLoad)}%",
                        badge = if (coreCount > 0) "$coreCount Cores" else null,
                    ),
                )
            }
            if (cpuModel.isNotBlank() || clusterCount > 0) {
                add(
                    MetricItem(
                        label = "CPU Architecture",
                        value = cpuModel.ifBlank { "SoC" },
                        badge = if (clusterCount > 0) "$clusterCount Clusters" else null,
                    ),
                )
            }
            if (gpuModel.isNotBlank() || gpuVendor.isNotBlank() || gpuFreq > 0) {
                add(
                    MetricItem(
                        label = "GPU",
                        value = listOf(gpuVendor, gpuModel).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "GPU" },
                        badge = if (gpuFreq > 0) "$gpuFreq MHz ($gpuLoad%)" else null,
                    ),
                )
            }
            if (memTotal > 0L) {
                add(
                    MetricItem(
                        label = "RAM Usage",
                        value = "$memUsed MB / $memTotal MB",
                        badge = "$memAvail MB free",
                    ),
                )
            }
            if (zramTotal > 0L || swappiness >= 0) {
                val zramValue = if (zramTotal > 0L) "$zramUsed MB / $zramTotal MB" else "Not configured"
                add(
                    MetricItem(
                        label = "zRAM Swap",
                        value = zramValue,
                        badge = if (swappiness >= 0) "swappiness $swappiness" else null,
                    ),
                )
            }
            if (batLevel > 0 || batStatus.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Battery",
                        value = listOfNotNull(
                            batLevel.takeIf { it > 0 }?.let { "$it%" },
                            batStatus.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        badge = batCurr.takeIf { it != 0 }?.let { "$it mA" },
                    ),
                )
            }
            if (batTemp > 0f || batVoltMv > 0 || batHealth.isNotBlank()) {
                val voltBadge = buildList {
                    if (batHealth.isNotBlank()) add(batHealth)
                    if (batVoltMv > 0) add("${"%.3f".format(Locale.ROOT, batVoltMv / 1000f)} V")
                }.joinToString(" · ").takeIf { it.isNotBlank() }
                add(
                    MetricItem(
                        label = "Battery Thermal",
                        value = if (batTemp > 0f) "${"%.1f".format(Locale.ROOT, batTemp)} °C" else "Unavailable",
                        badge = voltBadge,
                    ),
                )
            }
            if (cpuTemp > 0f || gpuTemp > 0f || zones.isNotEmpty()) {
                val tempParts = buildList {
                    if (cpuTemp > 0f) add("CPU ${"%.1f".format(Locale.ROOT, cpuTemp)} °C")
                    if (gpuTemp > 0f) add("GPU ${"%.1f".format(Locale.ROOT, gpuTemp)} °C")
                }
                add(
                    MetricItem(
                        label = "Thermal Envelope",
                        value = tempParts.joinToString(" | ").ifBlank { "${zones.size} zones active" },
                        badge = if (zones.isNotEmpty()) "${zones.size} zones" else null,
                    ),
                )
            }
            if (!fgApp.isNullOrBlank()) {
                add(MetricItem("Foreground App", fgApp, isMonospace = true))
            }
        }

        TelemetryDomainData(
            rawJson = raw,
            timestampMs = json.optLong("timestamp_ms", 0L),
            cpuModel = cpuModel,
            cpuLoadPct = cpuLoad,
            coreCount = coreCount,
            clusterCount = clusterCount,
            clusters = clusters,
            cores = cores,
            gpuModel = gpuModel,
            gpuVendor = gpuVendor,
            gpuFreqMhz = gpuFreq,
            gpuLoadPct = gpuLoad,
            memUsedMb = memUsed,
            memTotalMb = memTotal,
            memAvailableMb = memAvail,
            zramUsedMb = zramUsed,
            zramTotalMb = zramTotal,
            swappiness = swappiness.coerceAtLeast(0),
            batteryLevel = batLevel,
            batteryTempC = batTemp,
            batteryVoltageMv = batVoltMv,
            batteryCurrentMa = batCurr,
            isCharging = isCharging,
            cpuTempC = cpuTemp,
            gpuTempC = gpuTemp,
            thermalZonesCount = zones.size,
            thermalZones = zones,
            foregroundApp = fgApp,
            metrics = metrics,
        )
    }.getOrDefault(TelemetryDomainData(rawJson = raw))

    internal fun parseSystem(raw: String): SystemDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0) return@runCatching SystemDomainData(rawJson = raw.ifBlank { "{}" })

        val brand = json.optSafeString("brand", "")
        val deviceModel = json.optSafeString("device_model", "")
        val deviceName = json.optSafeString("device_name", "")
        val deviceCodename = json.optSafeString("device_codename", "")
        val board = json.optSafeString("board", "")
        val hardware = json.optSafeString("hardware", "")
        val socMfr = json.optSafeString("soc_manufacturer", "")
        val socModel = json.optSafeString("soc_model", "")
        val osName = json.optSafeString("os_name", "")
        val osCodename = json.optSafeString("os_codename", "")
        val apiLevel = json.optLong("api_level", 0L).coerceAtLeast(0L)
        val secPatch = json.optSafeString("security_patch", "")
        val buildId = json.optSafeString("build_id", "")
        val kernelVer = json.optSafeString("kernel_version", "")
        val activeSlot = json.optSafeString("active_slot", "")
        val verifiedBoot = json.optSafeString("verified_boot_state", "")
        val verifiedBootVer = json.optSafeString("verified_boot_version", "")
        val bootloader = json.optSafeString("bootloader_status", "")
        val dmVerity = json.optSafeString("dm_verity", "")
        val treble = json.optBoolean("project_treble", false)
        val mainline = json.optBoolean("project_mainline", false)
        val dynamicPartitions = json.optBoolean("dynamic_partitions", false)
        val seamless = json.optBoolean("seamless_updates", false)
        val toybox = json.optSafeString("toybox_version", "")
        val javaVm = json.optSafeString("java_vm", "")
        val abiArr = json.optJSONArray("instruction_sets")
        val instructionSets = buildList {
            if (abiArr != null) {
                for (i in 0 until abiArr.length()) {
                    val v = abiArr.optString(i)
                    if (v.isNotBlank() && v != "null") add(v)
                }
            }
        }

        val metrics = buildList {
            if (brand.isNotBlank() || hardware.isNotBlank()) {
                add(MetricItem("Device / Hardware", listOf(brand, hardware).filter { it.isNotBlank() }.joinToString(" · ")))
            }
            if (socMfr.isNotBlank() || socModel.isNotBlank()) {
                add(MetricItem("SoC Platform", listOf(socMfr, socModel).filter { it.isNotBlank() }.joinToString(" ")))
            }
            if (osName.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Operating System",
                        value = if (apiLevel > 0) "$osName (API $apiLevel)" else osName,
                        badge = osCodename.takeIf { it.isNotBlank() },
                    ),
                )
            }
            if (secPatch.isNotBlank()) add(MetricItem("Security Patch", secPatch))
            if (buildId.isNotBlank()) add(MetricItem("Build ID", buildId, isMonospace = true))
            if (kernelVer.isNotBlank()) add(MetricItem("Kernel Release", kernelVer, isMonospace = true))
            if (activeSlot.isNotBlank() || verifiedBoot.isNotBlank()) {
                val avbParts = buildList {
                    if (activeSlot.isNotBlank()) add("Slot $activeSlot")
                    if (verifiedBoot.isNotBlank()) {
                        add(if (verifiedBootVer.isNotBlank()) "AVB $verifiedBootVer ($verifiedBoot)" else "AVB $verifiedBoot")
                    }
                }
                add(
                    MetricItem(
                        label = "Slot & Verified Boot",
                        value = avbParts.joinToString(" · "),
                        badge = dmVerity.takeIf { it.isNotBlank() }?.let { "dm-verity: $it" },
                    ),
                )
            }
            if (bootloader.isNotBlank()) add(MetricItem("Bootloader", bootloader))
            add(MetricItem("Stack", "Treble: $treble · Mainline: $mainline · Dynamic: $dynamicPartitions"))
            if (toybox.isNotBlank() || javaVm.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Runtime & Toolchain",
                        value = listOfNotNull(
                            toybox.takeIf { it.isNotBlank() }?.let { "Toybox $it" },
                            javaVm.takeIf { it.isNotBlank() }?.let { "VM $it" },
                        ).joinToString(" · "),
                    ),
                )
            }
        }

        SystemDomainData(
            rawJson = raw,
            brand = brand,
            deviceModel = deviceModel,
            deviceName = deviceName,
            deviceCodename = deviceCodename,
            board = board,
            hardware = hardware,
            socManufacturer = socMfr,
            socModel = socModel,
            osName = osName,
            osCodename = osCodename,
            apiLevel = apiLevel,
            securityPatch = secPatch,
            buildId = buildId,
            kernelVersion = kernelVer,
            activeSlot = activeSlot,
            verifiedBootState = verifiedBoot,
            bootloaderStatus = bootloader,
            instructionSets = instructionSets,
            projectTreble = treble,
            projectMainline = mainline,
            dynamicPartitions = dynamicPartitions,
            seamlessUpdates = seamless,
            metrics = metrics,
        )
    }.getOrDefault(SystemDomainData(rawJson = raw))

    internal fun parseGpu(raw: String): GpuDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0) return@runCatching GpuDomainData(rawJson = raw.ifBlank { "{}" })

        val vendor = json.optSafeString("vendor", "")
        val renderer = json.optSafeString("renderer", "")
        val chip = json.optSafeString("chip", "")
        val computeUnits = json.optInt("compute_units", 0).coerceAtLeast(0)
        val onChipMemory = json.optSafeString("on_chip_memory", "")
        val vulkanApiVersion = json.optSafeString("vulkan_api_version", "")
        val openglEs = json.optSafeString("opengl_es_version", "")

        val vulkan = json.optJSONObject("vulkan")
        val driverVer = vulkan?.optSafeString("driver_version", "").orEmpty()
        val driverConformance = vulkan?.optSafeString("driver_conformance", "").orEmpty()
        val instanceApi = vulkan?.optSafeString("instance_api", "").orEmpty()
        val deviceApi = vulkan?.optSafeString("device_api", vulkanApiVersion).orEmpty()
        val rt = vulkan?.optBoolean("ray_tracing", false) ?: false
        val mesh = vulkan?.optBoolean("mesh_shaders", false) ?: false
        val vrs = vulkan?.optBoolean("variable_rate_shading", false) ?: false
        val memLocal = vulkan?.optSafeString("memory_device_local", "").orEmpty()
        val heap0 = vulkan?.optSafeString("memory_heap_0", "").orEmpty()
        val devExtCount = vulkan?.optInt("device_extensions_count", 0)?.coerceAtLeast(0) ?: 0
        val instExtCount = vulkan?.optInt("instance_extensions_count", 0)?.coerceAtLeast(0) ?: 0
        val subgroupSize = vulkan?.optInt("subgroup_size", 0)?.coerceAtLeast(0) ?: 0

        val model = renderer.ifBlank { chip }

        val metrics = buildList {
            if (vendor.isNotBlank() || model.isNotBlank()) {
                val badge = buildList {
                    if (computeUnits > 0) add("$computeUnits CUs")
                    if (onChipMemory.isNotBlank()) add(onChipMemory)
                }.joinToString(" · ").takeIf { it.isNotBlank() }
                add(MetricItem("Graphics Hardware", listOf(vendor, model).filter { it.isNotBlank() }.joinToString(" "), badge = badge))
            }
            if (instanceApi.isNotBlank() || deviceApi.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Vulkan APIs",
                        value = listOfNotNull(
                            instanceApi.takeIf { it.isNotBlank() }?.let { "Instance $it" },
                            deviceApi.takeIf { it.isNotBlank() }?.let { "Device $it" },
                        ).joinToString(" · "),
                    ),
                )
            }
            if (driverVer.isNotBlank()) {
                add(MetricItem("Vulkan Driver", driverVer, badge = driverConformance.takeIf { it.isNotBlank() }))
            }
            if (openglEs.isNotBlank()) add(MetricItem("OpenGL ES", openglEs, isMonospace = true))
            if (memLocal.isNotBlank()) {
                add(MetricItem("Local Video Memory", memLocal, badge = heap0.takeIf { it.isNotBlank() }?.let { "Heap 0: $it" }))
            }
            if (vulkan != null) {
                add(
                    MetricItem(
                        label = "Variable Rate Shading",
                        value = if (vrs) "Supported (Hardware)" else "Not reported",
                        badge = if (vrs) "VK_KHR_vrs" else null,
                    ),
                )
            }
            if (subgroupSize > 0) add(MetricItem("Subgroup Size", "$subgroupSize Threads"))
            if (devExtCount > 0 || instExtCount > 0) {
                add(MetricItem("Vulkan Extensions", "$devExtCount Device · $instExtCount Instance"))
            }
            if (rt) add(MetricItem("Ray Tracing", "Supported"))
            if (mesh) add(MetricItem("Mesh Shaders", "Supported"))
        }

        GpuDomainData(
            rawJson = raw,
            vendor = vendor,
            model = model,
            driverVersion = driverVer,
            driverInfo = driverConformance,
            vulkanApiVersion = instanceApi.ifBlank { vulkanApiVersion },
            openglEsVersion = openglEs,
            computeUnits = computeUnits,
            onChipMemory = onChipMemory,
            rayTracing = rt,
            meshShaders = mesh,
            variableRateShading = vrs,
            deviceMemoryLocal = memLocal,
            deviceExtensionsCount = devExtCount,
            metrics = metrics,
        )
    }.getOrDefault(GpuDomainData(rawJson = raw))

    internal fun parseDrm(raw: String): DrmDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0) return@runCatching DrmDomainData(rawJson = raw.ifBlank { "{}" })

        val wvAvail = json.optBoolean("widevine_available", false)
        val wvSecLevel = json.optSafeString("widevine_security_level", "")
        val wvService = json.optSafeString("widevine_service", "")
        val ckAvail = json.optBoolean("clearkey_available", false)
        val ckService = json.optSafeString("clearkey_service", "")
        val tee = json.optSafeString("tee_interface", "")
        val crypto = json.optSafeString("crypto_engine", "")
        val keymint = json.optSafeString("keymint_service", "")
        val dispConn = json.optSafeString("display_connector", "")
        val dispStatus = json.optSafeString("display_status", "")
        val wcg = json.optBoolean("wide_color_gamut", false)

        val widevineCdm = json.optJSONObject("widevine_cdm")
        val wvVendor = widevineCdm?.optSafeString("vendor", "").orEmpty()
        val wvVer = widevineCdm?.optSafeString("version", "").orEmpty()
        val wvSysId = widevineCdm?.optSafeString("system_id", "").orEmpty()
        val wvHdcp = widevineCdm?.optSafeString("max_hdcp_level", "").orEmpty()
        val wvSessions = widevineCdm?.optSafeString("max_sessions", "").orEmpty()

        val ratesArr = json.optJSONArray("supported_refresh_rates")
        val refreshRates = buildList {
            if (ratesArr != null) {
                for (i in 0 until ratesArr.length()) {
                    val r = ratesArr.optInt(i)
                    if (r > 0) add(r)
                }
            }
        }

        val hdrArr = json.optJSONArray("hdr_types")
        val hdrList = buildList {
            if (hdrArr != null) {
                for (i in 0 until hdrArr.length()) {
                    val h = hdrArr.optString(i)
                    if (h.isNotBlank() && h != "null") add(h)
                }
            }
        }

        val ckBadge = ckService.substringAfterLast('/').takeIf { it.isNotBlank() }
        val keymintName = keymint.substringAfterLast('/').takeIf { it.isNotBlank() }.orEmpty()

        val metrics = buildList {
            if (wvSecLevel.isNotBlank() || wvAvail) {
                add(
                    MetricItem(
                        label = "Widevine DRM",
                        value = wvSecLevel.ifBlank { "Available" },
                        badge = if (wvAvail) "Available" else "Unavailable",
                    ),
                )
            }
            if (widevineCdm != null && (wvVendor.isNotBlank() || wvVer.isNotBlank())) {
                val badge = buildList {
                    if (wvHdcp.isNotBlank()) add(wvHdcp)
                    if (wvSessions.isNotBlank()) add("$wvSessions sessions")
                }.joinToString(" · ").takeIf { it.isNotBlank() }
                add(
                    MetricItem(
                        label = "Widevine CDM",
                        value = listOfNotNull(
                            wvVendor.takeIf { it.isNotBlank() },
                            wvVer.takeIf { it.isNotBlank() }?.let { "v$it" },
                            wvSysId.takeIf { it.isNotBlank() }?.let { "ID $it" },
                        ).joinToString(" · "),
                        badge = badge,
                    ),
                )
            }
            add(MetricItem("ClearKey DRM", if (ckAvail) "Available" else "Not found", badge = ckBadge))
            if (tee.isNotBlank()) add(MetricItem("TEE Interface", tee))
            if (crypto.isNotBlank()) add(MetricItem("Crypto Engine", crypto))
            if (keymintName.isNotBlank()) add(MetricItem("KeyMint Service", keymintName, isMonospace = true))
            if (dispConn.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Display Connector",
                        value = if (dispStatus.isNotBlank()) "$dispConn ($dispStatus)" else dispConn,
                        badge = if (wcg) "WCG" else null,
                    ),
                )
            }
            if (refreshRates.isNotEmpty()) {
                add(MetricItem("Panel Refresh Rates", refreshRates.joinToString(", ") { "$it Hz" }))
            }
            if (hdrList.isNotEmpty()) {
                add(MetricItem("HDR Pipelines", hdrList.joinToString(", ")))
            }
        }

        DrmDomainData(
            rawJson = raw,
            widevineAvailable = wvAvail,
            widevineSecurityLevel = wvSecLevel,
            widevineService = wvService,
            clearkeyAvailable = ckAvail,
            clearkeyService = ckService,
            teeInterface = tee,
            cryptoEngine = crypto,
            keymintService = keymint,
            displayConnector = dispConn,
            displayStatus = dispStatus,
            supportedRefreshRates = refreshRates,
            hdrTypes = hdrList,
            wideColorGamut = wcg,
            metrics = metrics,
        )
    }.getOrDefault(DrmDomainData(rawJson = raw))

    internal fun parseSensors(
        raw: String,
        sysSensors: AndroidSensorsFallback = AndroidSensorsFallback(),
    ): SensorsDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        val summary = json.optJSONObject("summary")
        if (json.length() == 0 && sysSensors.totalCount == 0) {
            return@runCatching SensorsDomainData(rawJson = raw.ifBlank { "{}" })
        }

        val count = summary?.optInt("total_sensors_count", 0)?.takeIf { it > 0 } ?: sysSensors.totalCount
        val accel = summary?.optSafeString("accelerometer", sysSensors.namesByType["accel"].orEmpty()).orEmpty()
        val gyro = summary?.optSafeString("gyroscope", sysSensors.namesByType["gyro"].orEmpty()).orEmpty()
        val light = summary?.optSafeString("light", sysSensors.namesByType["light"].orEmpty()).orEmpty()
        val prox = summary?.optSafeString("proximity", sysSensors.namesByType["prox"].orEmpty()).orEmpty()
        val mag = summary?.optSafeString("magnetic_field", sysSensors.namesByType["mag"].orEmpty()).orEmpty()

        val inputDevices = json.optJSONArray("input_devices")?.length() ?: 0
        val cameraSensors = json.optJSONObject("camera_sensors")
        val rearCam = cameraSensors?.optSafeString("rear_camera", "").orEmpty()
        val ultrawide = cameraSensors?.optSafeString("ultra_wide_lens", "").orEmpty()
        val frontCam = cameraSensors?.optSafeString("front_camera", "").orEmpty()
        val macroCam = cameraSensors?.optSafeString("macro_lens", "").orEmpty()
        val cameraDevicesCount = json.optJSONArray("camera_devices")?.length() ?: 0

        val metrics = buildList {
            if (count > 0) add(MetricItem("Physical Sensors", "$count sensors registered"))
            if (accel.isNotBlank() || gyro.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Motion & IMU",
                        value = listOfNotNull(
                            accel.takeIf { it.isNotBlank() }?.let { "Accel: $it" },
                            gyro.takeIf { it.isNotBlank() }?.let { "Gyro: $it" },
                        ).joinToString(" · "),
                    ),
                )
            }
            if (light.isNotBlank() || prox.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Environment & Optical",
                        value = listOfNotNull(
                            light.takeIf { it.isNotBlank() }?.let { "Light: $it" },
                            prox.takeIf { it.isNotBlank() }?.let { "Prox: $it" },
                        ).joinToString(" · "),
                    ),
                )
            }
            if (mag.isNotBlank()) add(MetricItem("Magnetometer", mag))
            if (inputDevices > 0) add(MetricItem("Input Controllers", "$inputDevices devices"))
            if (rearCam.isNotBlank()) add(MetricItem("Rear Camera Sensor", rearCam))
            val auxCams = listOfNotNull(
                ultrawide.takeIf { it.isNotBlank() }?.let { "UW: $it" },
                frontCam.takeIf { it.isNotBlank() }?.let { "Front: $it" },
                macroCam.takeIf { it.isNotBlank() }?.let { "Macro: $it" },
            )
            if (auxCams.isNotEmpty()) add(MetricItem("Auxiliary Cameras", auxCams.joinToString(" · ")))
        }

        SensorsDomainData(
            rawJson = raw,
            hardwareSensorsCount = count,
            activeSensorsSummary = if (count > 0) "$count sensors active" else "Unavailable",
            inputDevicesCount = inputDevices,
            cameraSensorsCount = cameraDevicesCount,
            sensorNames = listOf(accel, gyro, light, prox).filter { it.isNotBlank() },
            metrics = metrics,
        )
    }.getOrDefault(SensorsDomainData(rawJson = raw))

    internal fun parseNpu(raw: String): NpuDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0) return@runCatching NpuDomainData(rawJson = raw.ifBlank { "{}" })

        val avail = json.optBoolean("is_available", false)
        val vendor = json.optSafeString("vendor_family", "")
        val state = json.optSafeString("hardware_state", "")

        val coprocArr = json.optJSONArray("coprocessors")
        val coprocList = buildList {
            if (coprocArr != null) {
                for (i in 0 until coprocArr.length()) {
                    val item = coprocArr.optJSONObject(i) ?: continue
                    val n = item.optSafeString("name", "")
                    val st = item.optSafeString("subsystem_type", "")
                    val s = item.optSafeString("state", "")
                    if (n.isNotBlank()) add("$n [$st]: $s")
                }
            }
        }

        val devNodes = json.optJSONArray("dev_nodes").toNonBlankStringList()
        val daemons = json.optJSONArray("active_daemons").toNonBlankStringList()
        val runtimes = json.optJSONArray("ai_runtimes").toNonBlankStringList()
        val halServices = json.optJSONArray("hal_services").toNonBlankStringList()

        val metrics = buildList {
            if (vendor.isNotBlank() || state.isNotBlank()) {
                add(
                    MetricItem(
                        label = "NPU Accelerator",
                        value = vendor.ifBlank { if (avail) "Available" else "Not detected" },
                        badge = state.takeIf { it.isNotBlank() },
                    ),
                )
            }
            if (coprocList.isNotEmpty()) add(MetricItem("Remoteproc Coprocessors", coprocList.joinToString("\n")))
            if (devNodes.isNotEmpty()) add(MetricItem("Compute Device Nodes", devNodes.joinToString(", "), isMonospace = true))
            if (daemons.isNotEmpty()) add(MetricItem("Active DSP Daemons", daemons.joinToString(", ")))
            if (runtimes.isNotEmpty()) add(MetricItem("AI Runtimes", runtimes.joinToString(", ")))
            if (halServices.isNotEmpty()) add(MetricItem("HAL Services", halServices.joinToString(", ")))
        }

        NpuDomainData(
            rawJson = raw,
            isAvailable = avail,
            vendorFamily = vendor,
            hardwareState = state,
            coprocessors = coprocList,
            devNodes = devNodes,
            activeDaemons = daemons,
            aiRuntimes = runtimes,
            metrics = metrics,
        )
    }.getOrDefault(NpuDomainData(rawJson = raw))

    internal fun parseMedia(
        raw: String,
        sysMedia: AndroidMediaFallback = AndroidMediaFallback(),
    ): MediaDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0 && sysMedia.summaries.isEmpty()) {
            return@runCatching MediaDomainData(rawJson = raw.ifBlank { "{}" })
        }

        val audio = json.optJSONObject("audio")
        val sampleRate = audio?.optSafeString("sample_rate", "").orEmpty()
        val bufferSize = audio?.optSafeString("buffer_size", "").orEmpty()
        val bitDepth = audio?.optSafeString("bit_depth", "").orEmpty()
        val lowLatencyAudio = audio?.optBoolean("low_latency_audio", false) ?: false
        val proAudio = audio?.optBoolean("pro_audio_support", false) ?: false
        val midi = audio?.optBoolean("midi_support", false) ?: false

        val audioCodecsList = audio?.optJSONArray("audio_codecs").toNonBlankStringList()
        val hwDecodersArr = json.optJSONArray("supported_hardware_decoders")
        val hwCount = hwDecodersArr?.length()?.takeIf { it > 0 } ?: sysMedia.hwDecoderCount

        val videoCodecsArr = json.optJSONArray("video_codecs")
        val videoSummaries = buildList {
            if (videoCodecsArr != null && videoCodecsArr.length() > 0) {
                for (i in 0 until minOf(videoCodecsArr.length(), 8)) {
                    val item = videoCodecsArr.optJSONObject(i) ?: continue
                    val name = item.optSafeString("name", "")
                    val dec = item.optSafeString("decode", "")
                    val enc = item.optSafeString("encode", "")
                    if (name.isNotBlank()) add("$name ($dec / $enc)")
                }
            } else {
                addAll(sysMedia.summaries)
            }
        }

        val metrics = buildList {
            if (hwCount > 0) {
                add(MetricItem("Hardware Video Decoders", "$hwCount decoders available", badge = "Codec2 / OMX"))
            }
            if (videoSummaries.isNotEmpty()) {
                add(MetricItem("Video Codecs", videoSummaries.joinToString("\n")))
            }
            if (sampleRate.isNotBlank() || bufferSize.isNotBlank()) {
                val detail = listOfNotNull(
                    bufferSize.takeIf { it.isNotBlank() }?.let { "Buffer $it" },
                    bitDepth.takeIf { it.isNotBlank() },
                ).joinToString(", ")
                add(
                    MetricItem(
                        label = "Audio Output Engine",
                        value = if (detail.isNotBlank()) "$sampleRate ($detail)" else sampleRate,
                    ),
                )
            }
            if (audio != null) {
                add(MetricItem("Audio Features", "Low Latency: $lowLatencyAudio · Pro Audio: $proAudio · MIDI: $midi"))
            }
            if (audioCodecsList.isNotEmpty()) {
                add(MetricItem("Audio Codecs", audioCodecsList.take(10).joinToString(", ")))
            }
        }

        MediaDomainData(
            rawJson = raw,
            videoDecodersCount = hwCount,
            videoEncodersCount = videoSummaries.size,
            topDecoders = videoSummaries,
            audioCodecs = audioCodecsList,
            metrics = metrics,
        )
    }.getOrDefault(MediaDomainData(rawJson = raw))

    internal fun parseNetwork(raw: String): NetworkDomainData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0) return@runCatching NetworkDomainData(rawJson = raw.ifBlank { "{}" })

        val wifi = json.optJSONObject("wifi")
        val telephony = json.optJSONObject("telephony")

        val wifiStatus = wifi?.optSafeString("status", "").orEmpty()
        val ssid = wifi?.optSafeString("ssid", "").orEmpty()
        val bssid = wifi?.optSafeString("bssid", "").orEmpty()
        val standard = wifi?.optSafeString("standard", "").orEmpty()
        val linkSpeed = wifi?.optSafeString("link_speed", "").orEmpty()
        val signalStrength = wifi?.optSafeString("signal_strength", "").orEmpty()
        val frequency = wifi?.optSafeString("frequency", "").orEmpty()
        val ip = wifi?.optSafeString("ip_address", "").orEmpty()

        val dualSim = telephony?.optBoolean("dual_sim", false) ?: false
        val sim1 = telephony?.optJSONObject("sim1")
        val sim2 = telephony?.optJSONObject("sim2")
        val sim1Carrier = sim1?.optSafeString("carrier", "").orEmpty()
        val sim1NetType = sim1?.optSafeString("network_type", "").orEmpty()
        val sim2Carrier = sim2?.optSafeString("carrier", "").orEmpty()
        val sim2NetType = sim2?.optSafeString("network_type", "").orEmpty()
        val tcpAlgo = json.optSafeString("tcp_congestion", "")

        val metrics = buildList {
            if (ssid.isNotBlank() || wifiStatus.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Wi-Fi Interface",
                        value = listOf(ssid, wifiStatus).filter { it.isNotBlank() }.joinToString(" · "),
                        badge = standard.takeIf { it.isNotBlank() },
                    ),
                )
            }
            if (linkSpeed.isNotBlank() || frequency.isNotBlank()) {
                add(
                    MetricItem(
                        label = "Wi-Fi Link & Signal",
                        value = listOf(linkSpeed, frequency).filter { it.isNotBlank() }.joinToString(" · "),
                        badge = signalStrength.takeIf { it.isNotBlank() },
                    ),
                )
            }
            if (ip.isNotBlank() || bssid.isNotBlank()) {
                add(MetricItem("IP / BSSID", listOf(ip, bssid).filter { it.isNotBlank() }.joinToString(" · "), isMonospace = true))
            }
            if (sim1Carrier.isNotBlank()) add(MetricItem("SIM Slot 1", sim1Carrier, badge = sim1NetType.takeIf { it.isNotBlank() }))
            if (sim2Carrier.isNotBlank()) add(MetricItem("SIM Slot 2", sim2Carrier, badge = sim2NetType.takeIf { it.isNotBlank() }))
            if (telephony != null) {
                add(MetricItem("SIM Mode", if (dualSim) "Dual SIM (DSDS)" else "Single SIM"))
            }
            if (tcpAlgo.isNotBlank()) add(MetricItem("TCP Congestion", tcpAlgo, isMonospace = true))
        }

        NetworkDomainData(
            rawJson = raw,
            wifiSsid = ssid,
            wifiLinkSpeed = linkSpeed,
            wifiFreq = frequency,
            wifiState = wifiStatus,
            simState = if (sim1Carrier.isNotBlank() || sim2Carrier.isNotBlank()) "Active" else "",
            simOperator = listOf(sim1Carrier, sim2Carrier).filter { it.isNotBlank() }.joinToString(" / "),
            telephonyNetworkType = listOf(sim1NetType, sim2NetType).filter { it.isNotBlank() }.joinToString(" / "),
            metrics = metrics,
        )
    }.getOrDefault(NetworkDomainData(rawJson = raw))

    internal fun parseModules(raw: String): ModulesDomainData = runCatching {
        val arr = JSONArray(raw.ifBlank { "[]" })
        if (arr.length() == 0) return@runCatching ModulesDomainData(rawJson = raw.ifBlank { "[]" })

        var totalBytes = 0L
        val list = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optSafeString("name", "")
                val size = obj.optLong("size_bytes", 0L).coerceAtLeast(0L)
                val inst = obj.optInt("instances", 0).coerceAtLeast(0)
                val st = obj.optSafeString("state", "Live")
                val isProt = obj.optBoolean("is_protected", false)
                val usedBy = obj.optJSONArray("used_by").toNonBlankStringList()
                totalBytes += size
                if (name.isNotBlank()) {
                    add(LoadedModuleItem(name, size, inst, st, isProt, usedBy))
                }
            }
        }

        val totalCount = list.size
        val memLabel = if (totalBytes >= 1024 * 1024) {
            "${totalBytes / (1024 * 1024)} MB Memory"
        } else {
            "${totalBytes / 1024} KB Memory"
        }
        val metrics = if (totalCount > 0) {
            listOf(
                MetricItem("Loaded Kernel Modules", "$totalCount modules active", badge = memLabel),
                MetricItem("Module Source", "/proc/modules", isMonospace = true),
            )
        } else {
            emptyList()
        }

        ModulesDomainData(
            rawJson = raw,
            totalCount = totalCount,
            totalMemoryBytes = totalBytes,
            topModules = list,
            metrics = metrics,
        )
    }.getOrDefault(ModulesDomainData(rawJson = raw))

    internal fun parseFps(
        raw: String,
        fpsVal: Float,
        isEbpf: Boolean,
        dropCause: String,
    ): FpsDomainData {
        val json = runCatching { JSONObject(raw.ifBlank { "{}" }) }.getOrDefault(JSONObject())
        val fps = if (fpsVal > 0f) fpsVal else json.optDouble("fps", -1.0).toFloat()
        val frameTime = json.optDouble("frametime_ms", 0.0).toFloat().takeIf { it.isFinite() && it > 0f } ?: 0f
        val jank = json.optInt("jank_count", 0).coerceAtLeast(0)
        val cleanDropCause = dropCause.takeIf { it.isNotBlank() && it != "Unavailable" && it != "null" && it != "None" }.orEmpty()

        val metrics = buildList {
            if (fps > 0f) {
                add(
                    MetricItem(
                        label = "Measured Display FPS",
                        value = "${"%.1f".format(Locale.ROOT, fps)} FPS",
                        badge = if (frameTime > 0f) "${"%.1f".format(Locale.ROOT, frameTime)} ms" else null,
                    ),
                )
            }
            add(
                MetricItem(
                    label = "Frame Timing Pipeline",
                    value = if (isEbpf) "eBPF Kernel Tracepoints Attached" else "Sysfs / SurfaceFlinger Fallback",
                ),
            )
            if (cleanDropCause.isNotBlank()) {
                add(MetricItem("Frame Drop Diagnostics", cleanDropCause))
            }
            if (jank > 0 || fps > 0f) {
                add(MetricItem("Jank Counter", "$jank frame drops"))
            }
        }

        return FpsDomainData(
            rawJson = raw.ifBlank { "{}" },
            currentFps = fps,
            frameTimeMs = frameTime,
            jankCount = jank,
            isEbpfAttached = isEbpf,
            dropCause = cleanDropCause,
            metrics = metrics,
        )
    }

    internal fun parseStorageHealth(raw: String): StorageHealthData = runCatching {
        val json = JSONObject(raw.ifBlank { "{}" })
        if (json.length() == 0) return@runCatching StorageHealthData()
        val typeA = json.optInt("lifetime_type_a_pct", -1)
        val typeB = json.optInt("lifetime_type_b_pct", -1)
        val eol = json.optSafeString("eol_status", "")
        StorageHealthData(
            isSupported = typeA >= 0 || typeB >= 0 || eol.isNotBlank(),
            lifetimeTypeAPct = typeA,
            lifetimeTypeBPct = typeB,
            eolStatus = eol,
        )
    }.getOrDefault(StorageHealthData())

    internal fun parseKernelCrashes(raw: String): List<KernelCrashData> = runCatching {
        val arr = JSONArray(raw.ifBlank { "[]" })
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val tag = obj.optSafeString("tag", "")
                val ts = obj.optLong("timestamp_ms", 0L)
                val summary = obj.optSafeString("summary", "")
                val source = obj.optSafeString("source", "")
                if (tag.isNotBlank() || summary.isNotBlank()) {
                    add(KernelCrashData(tag = tag, timestampMs = ts, summary = summary, source = source))
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun JSONObject.optSafeString(key: String, fallback: String): String {
        if (!has(key) || isNull(key)) return fallback
        val v = optString(key)
        return if (v.isEmpty() || v == "null") fallback else v
    }

    private fun JSONArray?.toNonBlankStringList(): List<String> = buildList {
        if (this@toNonBlankStringList != null) {
            for (i in 0 until length()) {
                val v = optString(i)
                if (v.isNotBlank() && v != "null") add(v)
            }
        }
    }

    private fun readSwapFromMeminfo(): Pair<Long, Long> {
        var totalKb = 0L
        var freeKb = 0L
        runCatching {
            File("/proc/meminfo").forEachLine { line ->
                if (line.startsWith("SwapTotal:")) {
                    totalKb = line.substringAfter(":").trim().split(" ").firstOrNull()?.toLongOrNull() ?: 0L
                } else if (line.startsWith("SwapFree:")) {
                    freeKb = line.substringAfter(":").trim().split(" ").firstOrNull()?.toLongOrNull() ?: 0L
                }
            }
        }
        val totalMb = totalKb / 1024
        val usedMb = ((totalKb - freeKb).coerceAtLeast(0L)) / 1024
        return Pair(totalMb, usedMb)
    }

    private fun readBatteryFromAndroidSystem(context: Context?): AndroidBatteryFallback {
        if (context == null) return AndroidBatteryFallback()
        return runCatching {
            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return@runCatching AndroidBatteryFallback()
            val level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else null
            val tempRaw = batteryStatus.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            val tempC = if (tempRaw != Int.MIN_VALUE) tempRaw / 10f else null
            val voltMv = batteryStatus.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1).takeIf { it > 0 }
            val statusInt = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val statusStr = when (statusInt) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
                else -> ""
            }
            val healthStr = when (batteryStatus.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> ""
            }
            AndroidBatteryFallback(
                level = pct,
                tempC = tempC,
                status = statusStr,
                voltageMv = voltMv,
                health = healthStr,
                isCharging = statusInt == BatteryManager.BATTERY_STATUS_CHARGING,
            )
        }.getOrDefault(AndroidBatteryFallback())
    }

    private fun readSensorsFromSensorManager(context: Context?): AndroidSensorsFallback {
        if (context == null) return AndroidSensorsFallback()
        return runCatching {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val list = sm?.getSensorList(Sensor.TYPE_ALL) ?: emptyList()
            val map = mutableMapOf<String, String>()
            for (s in list) {
                when (s.type) {
                    Sensor.TYPE_ACCELEROMETER -> map.putIfAbsent("accel", s.name)
                    Sensor.TYPE_GYROSCOPE -> map.putIfAbsent("gyro", s.name)
                    Sensor.TYPE_LIGHT -> map.putIfAbsent("light", s.name)
                    Sensor.TYPE_PROXIMITY -> map.putIfAbsent("prox", s.name)
                    Sensor.TYPE_MAGNETIC_FIELD -> map.putIfAbsent("mag", s.name)
                }
            }
            AndroidSensorsFallback(totalCount = list.size, namesByType = map)
        }.getOrDefault(AndroidSensorsFallback())
    }

    private fun readMediaCodecsFromSystem(): AndroidMediaFallback {
        return runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            val decoders = mutableSetOf<String>()
            val codecMap = mutableMapOf<String, Pair<Boolean, Boolean>>()

            for (info in list.codecInfos) {
                val isHw = info.isHardwareAccelerated
                val isDec = !info.isEncoder
                if (isHw && isDec) decoders.add(info.name)
                for (type in info.supportedTypes) {
                    val key = when {
                        type.contains("hevc", ignoreCase = true) -> "H.265 / HEVC"
                        type.contains("avc", ignoreCase = true) -> "H.264 / AVC"
                        type.contains("vp9", ignoreCase = true) -> "VP9"
                        type.contains("av01", ignoreCase = true) || type.contains("av1", ignoreCase = true) -> "AV1"
                        type.contains("dolby-vision", ignoreCase = true) -> "Dolby Vision"
                        else -> null
                    }
                    if (key != null) {
                        val current = codecMap.getOrDefault(key, Pair(false, false))
                        codecMap[key] = Pair(current.first || (isHw && isDec), current.second || (isHw && !isDec))
                    }
                }
            }
            val summaries = codecMap.map { (name, p) ->
                val decStr = if (p.first) "HW" else "SW"
                val encStr = if (p.second) "HW" else "SW"
                "$name ($decStr / $encStr)"
            }
            AndroidMediaFallback(hwDecoderCount = decoders.size, summaries = summaries)
        }.getOrDefault(AndroidMediaFallback())
    }
}
