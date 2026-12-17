package id.xms.xtrakernelmanager.domain.native

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeInfoAndMapperTest {

    @Test
    fun `empty JNI payloads do not fabricate device metrics`() {
        val telemetry = NativeInfoRepository.parseTelemetry("{}")
        val system = NativeInfoRepository.parseSystem("{}")
        val network = NativeInfoRepository.parseNetwork("{}")
        val modules = NativeInfoRepository.parseModules("[]")

        assertEquals(0f, telemetry.cpuLoadPct, 0.001f)
        assertEquals("", telemetry.cpuModel)
        assertTrue(telemetry.clusters.isEmpty())
        assertTrue(telemetry.metrics.isEmpty())

        assertEquals("", system.socModel)
        assertTrue(system.metrics.isEmpty())

        assertEquals("", network.wifiSsid)
        assertTrue(network.metrics.isEmpty())

        assertEquals(0, modules.totalCount)
        assertTrue(modules.topModules.isEmpty())
    }

    @Test
    fun `telemetry parser extracts clusters cores and memory cleanly`() {
        val json = """
            {
              "timestamp_ms": 1700000000000,
              "cpu": {
                "load_pct": 24.5,
                "model": "SM8650",
                "clusters": [
                  {
                    "cluster_number": 0,
                    "cores": [0, 1, 2, 3],
                    "min_freq": 300000,
                    "max_freq": 2000000,
                    "current_min_freq": 300000,
                    "current_max_freq": 1800000,
                    "governor": "walt",
                    "available_governors": ["walt", "schedutil", "performance"],
                    "policy_path": "/sys/devices/system/cpu/cpufreq/policy0"
                  },
                  {
                    "cluster_number": 4,
                    "cores": [4, 5, 6, 7],
                    "min_freq": 500000,
                    "max_freq": 3200000,
                    "current_min_freq": 500000,
                    "current_max_freq": 3200000,
                    "governor": "performance",
                    "available_governors": ["walt", "performance"],
                    "policy_path": "/sys/devices/system/cpu/cpufreq/policy4"
                  }
                ],
                "cores": [
                  {"core": 0, "online": true, "freq": 1200000, "min_freq": 300000, "max_freq": 2000000, "governor": "walt"}
                ]
              },
              "memory": {
                "total_mb": 12000,
                "used_mb": 5000,
                "available_mb": 7000,
                "zram_used_mb": 512,
                "zram_total_mb": 4096,
                "swappiness": 80
              }
            }
        """.trimIndent()

        val parsed = NativeInfoRepository.parseTelemetry(json)

        assertEquals(24.5f, parsed.cpuLoadPct, 0.01f)
        assertEquals("SM8650", parsed.cpuModel)
        assertEquals(2, parsed.clusterCount)
        assertEquals(2, parsed.clusters.size)
        assertEquals(80, parsed.swappiness)
        assertEquals(5000L, parsed.memUsedMb)
        assertEquals(12000L, parsed.memTotalMb)
    }

    @Test
    fun `proc modules converter flags protected modules`() {
        val proc = """
            kernelsu 163840 0 - Live 0x0000000000000000
            wlan 4505600 1 cfg80211, Live 0x0000000000000000
        """.trimIndent()

        val json = NativeInfoRepository.convertProcModulesToJson(proc)
        val parsed = NativeInfoRepository.parseModules(json)

        assertEquals(2, parsed.totalCount)
        assertTrue(parsed.topModules[0].isProtected)
        assertEquals("kernelsu", parsed.topModules[0].name)
        assertFalse(parsed.topModules[1].isProtected)
        assertEquals(listOf("cfg80211"), parsed.topModules[1].usedBy)
    }

    @Test
    fun `processor mapper sorts clusters descending and maps unavailable gracefully`() {
        val telemetry = TelemetryDomainData(
            cpuModel = "SM8650",
            cpuLoadPct = 18.0f,
            coreCount = 8,
            clusterCount = 2,
            clusters = listOf(
                CpuClusterData(0, listOf(0, 1, 2, 3), 2_000_000, 300_000, 300_000, 2_000_000, "walt", listOf("walt"), ""),
                CpuClusterData(4, listOf(4, 5, 6, 7), 3_200_000, 500_000, 500_000, 3_200_000, "performance", listOf("performance"), ""),
            ),
        )
        val system = SystemDomainData(
            socManufacturer = "QTI",
            socModel = "SM8650",
            instructionSets = listOf("arm64-v8a"),
        )

        val spec = LiveSpecMappers.mapProcessorDetail(telemetry, system)

        assertEquals("SM8650", spec.partNumber)
        assertEquals("Qualcomm", spec.vendor)
        assertEquals(2, spec.clusters.size)
        assertTrue(spec.clusters[0].clusterName.startsWith("Performance Cluster"))
        assertEquals("3.20 GHz", spec.clusters[0].maxFrequency)
        assertTrue(spec.clusters[1].clusterName.startsWith("Efficiency Cluster"))
        assertEquals("2.00 GHz", spec.clusters[1].maxFrequency)
    }

    @Test
    fun `tuning snapshot thermal status label maps all binder codes`() {
        assertEquals("Nominal", TuningSnapshot(thermalStatusCode = 0).thermalStatusLabel)
        assertEquals("Moderate", TuningSnapshot(thermalStatusCode = 2).thermalStatusLabel)
        assertEquals("Critical", TuningSnapshot(thermalStatusCode = 4).thermalStatusLabel)
        assertEquals("Unavailable", TuningSnapshot(thermalStatusCode = -1).thermalStatusLabel)
    }
}
