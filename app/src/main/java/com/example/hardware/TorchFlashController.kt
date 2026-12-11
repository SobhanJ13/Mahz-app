package com.example.hardware

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import com.example.model.TorchSyncMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TorchFlashController(context: Context) {
    private val cameraManager =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val flashCameraId: String? = findBackFlashCameraId()

    val hasFlashHardware: Boolean
        get() = flashCameraId != null

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    @Volatile
    private var lastAppliedTorch: Boolean = false

    private fun findBackFlashCameraId(): String? {
        val cm = cameraManager ?: return null
        return runCatching {
            val ids = cm.cameraIdList
            // Prefer back-facing camera with flash
            ids.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: ids.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    fun updateForLamps(ch0: Boolean, ch1: Boolean, mode: TorchSyncMode) {
        val desired = when (mode) {
            TorchSyncMode.OFF -> false
            TorchSyncMode.BOTH -> ch0 || ch1
            TorchSyncMode.CH0_ONLY -> ch0
            TorchSyncMode.CH1_ONLY -> ch1
            TorchSyncMode.SIMULTANEOUS -> ch0 && ch1
        }
        setTorch(desired)
    }

    fun setTorch(on: Boolean) {
        if (on == lastAppliedTorch) return
        lastAppliedTorch = on
        _isTorchOn.value = on

        val camId = flashCameraId ?: return
        val cm = cameraManager ?: return
        runCatching {
            cm.setTorchMode(camId, on)
        }
    }

    fun turnOff() {
        setTorch(false)
    }
}
