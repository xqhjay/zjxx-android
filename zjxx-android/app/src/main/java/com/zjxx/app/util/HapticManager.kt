package com.zjxx.app.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * 触觉反馈管理器
 */
object HapticManager {

    private var vibrator: Vibrator? = null
    var hapticEnabled = true

    private fun getVibrator(context: Context): Vibrator? {
        if (vibrator == null) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
        }
        return vibrator
    }

    /** 正确输入：轻短震动 30ms */
    fun correctHaptic(context: Context) {
        if (!hapticEnabled) return
        val vib = getVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(30)
        }
    }

    /** 错误输入：中等震动 80ms */
    fun wrongHaptic(context: Context) {
        if (!hapticEnabled) return
        val vib = getVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(80)
        }
    }

    /** 升级：双次震动 */
    fun levelUpHaptic(context: Context) {
        if (!hapticEnabled) return
        val vib = getVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 100, 60), -1))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(longArrayOf(0, 60, 100, 60), -1)
        }
    }
}
