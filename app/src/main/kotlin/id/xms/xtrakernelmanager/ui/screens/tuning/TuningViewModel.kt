package id.xms.xtrakernelmanager.ui.screens.tuning

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.xms.xtrakernelmanager.domain.native.TuningPreset
import id.xms.xtrakernelmanager.domain.native.TuningRepository
import id.xms.xtrakernelmanager.domain.native.TuningSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class TuningUiState(
    val snapshot: TuningSnapshot = TuningSnapshot(),
    val selectedPreset: TuningPreset? = null,
    val swappinessDraft: Float = 60f,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isApplying: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

class TuningViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(TuningUiState())
    val uiState: StateFlow<TuningUiState> = _uiState.asStateFlow()

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isInitialLoading = initial && it.snapshot.telemetry.rawJson == "{}",
                    isRefreshing = !initial,
                    errorMessage = null,
                )
            }
            try {
                val snap = TuningRepository.loadSnapshot(getApplication())
                _uiState.update {
                    it.copy(
                        snapshot = snap,
                        swappinessDraft = snap.telemetry.swappiness.coerceIn(0, 200).toFloat(),
                        isInitialLoading = false,
                        isRefreshing = false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        errorMessage = err.message ?: "Unable to read kernel tuning state",
                    )
                }
            }
        }
    }

    fun applyPreset(preset: TuningPreset) {
        runAction("Applied ${preset.label} preset") {
            val ok = TuningRepository.applyPreset(preset)
            if (ok) {
                _uiState.update { it.copy(selectedPreset = preset) }
            }
            ok
        }
    }

    fun restoreDefaults() {
        runAction("Restored default kernel tuning") {
            val ok = TuningRepository.restoreDefaults()
            if (ok) {
                _uiState.update { it.copy(selectedPreset = TuningPreset.BALANCED) }
            }
            ok
        }
    }

    fun setGovernor(cluster: Int, governor: String) {
        runAction("Cluster $cluster governor set to $governor") {
            TuningRepository.setGovernor(cluster, governor)
        }
    }

    fun lockClusterMaxFreq(cluster: Int, freqKhz: Long) {
        runAction("Locked cluster $cluster max to ${freqKhz / 1000} MHz") {
            TuningRepository.lockClusterMaxFreq(cluster, freqKhz)
        }
    }

    fun unlockClusterFreq(cluster: Int) {
        runAction("Unlocked cluster $cluster frequency ceiling") {
            TuningRepository.unlockClusterFreq(cluster)
        }
    }

    fun updateSwappinessDraft(value: Float) {
        _uiState.update { it.copy(swappinessDraft = value.coerceIn(0f, 200f)) }
    }

    fun commitSwappiness() {
        val target = _uiState.value.swappinessDraft.toInt().coerceIn(0, 200)
        runAction("Swappiness set to $target") {
            TuningRepository.setSwappiness(target)
        }
    }

    fun applyRefreshRate(rateHz: Int) {
        runAction("Refresh rate set to $rateHz Hz") {
            TuningRepository.applyRefreshRate(rateHz)
        }
    }

    fun setHighTouchPolling(enabled: Boolean) {
        runAction(if (enabled) "High touch polling enabled" else "High touch polling disabled") {
            TuningRepository.setHighTouchPolling(enabled)
        }
    }

    fun setPowerSaveMode(enabled: Boolean) {
        runAction(if (enabled) "Power save mode enabled" else "Power save mode disabled") {
            TuningRepository.setPowerSaveMode(enabled)
        }
    }

    fun setWifiLowLatency(enabled: Boolean) {
        runAction(if (enabled) "Wi-Fi low-latency lock enabled" else "Wi-Fi low-latency lock disabled") {
            TuningRepository.setWifiLowLatency(enabled)
        }
    }

    fun setChargingEnabled(enabled: Boolean) {
        runAction(if (enabled) "Charging enabled" else "Charging paused") {
            TuningRepository.setChargingEnabled(enabled)
        }
    }

    fun runFstrim() {
        runAction("Filesystem TRIM completed") {
            TuningRepository.runFstrim()
        }
    }

    fun killBackgroundProcesses() {
        runAction("Cleared background cached processes") {
            TuningRepository.killBackgroundProcesses()
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun runAction(
        successMessage: String,
        action: suspend () -> Boolean,
    ) {
        if (_uiState.value.isApplying) return
        viewModelScope.launch {
            _uiState.update { it.copy(isApplying = true, statusMessage = null) }
            val ok = runCatching { action() }.getOrDefault(false)
            val snap = runCatching { TuningRepository.loadSnapshot(getApplication()) }
                .getOrDefault(_uiState.value.snapshot)
            _uiState.update {
                it.copy(
                    snapshot = snap,
                    swappinessDraft = snap.telemetry.swappiness.coerceIn(0, 200).toFloat(),
                    isApplying = false,
                    statusMessage = if (ok) {
                        successMessage
                    } else {
                        "Kernel or Binder rejected the change (check root & device support)"
                    },
                )
            }
        }
    }
}
