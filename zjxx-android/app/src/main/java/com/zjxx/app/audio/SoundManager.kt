package com.zjxx.app.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/**
 * 音效管理器
 *
 * 使用 ToneGenerator 生成简单的音效反馈，无需外部音频文件。
 */
class SoundManager(context: Context) {

    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    var soundEnabled = true

    /** 正确输入音效：短促高音 */
    fun playCorrect() {
        if (!soundEnabled) return
        toneGenerator.startTone(ToneGenerator.TONE_CDMA_KEYPAD_VOLUME_KEY_LITE, 80)
    }

    /** 错误输入音效：低沉提示音 */
    fun playWrong() {
        if (!soundEnabled) return
        toneGenerator.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 150)
    }

    /** 升级音效：连续三个上升音 */
    fun playLevelUp() {
        if (!soundEnabled) return
        Thread {
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_KEYPAD_VOLUME_KEY_LITE, 150)
            Thread.sleep(180)
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_KEYPAD_VOLUME_KEY_LITE, 150)
            Thread.sleep(180)
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_KEYPAD_VOLUME_KEY_LITE, 200)
        }.start()
    }

    /** 游戏结束音效：连续下降音 */
    fun playGameOver() {
        if (!soundEnabled) return
        Thread {
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 200)
            Thread.sleep(250)
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 300)
        }.start()
    }

    /** 释放资源 */
    fun release() {
        toneGenerator.release()
    }
}
