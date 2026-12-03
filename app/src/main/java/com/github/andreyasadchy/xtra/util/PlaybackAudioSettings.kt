package com.github.andreyasadchy.xtra.util

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

data class PlaybackAudioOptions(
    val backgroundPlaybackEnabled: Boolean,
    val continueAfterClosingEnabled: Boolean,
    val mixAudioWithOtherApps: Boolean,
)

object PlaybackAudioSettings {
    private val headphoneProfileKeys = setOf(
        C.SETTINGS_BACKGROUND_PLAYBACK,
        C.PLAYER_KEEP_PLAYING_AFTER_TASK_REMOVED,
        C.PLAYER_AUDIO_FOCUS,
        C.PLAYER_HEADPHONE_OVERRIDES_ENABLED,
        C.PLAYER_HEADPHONE_BACKGROUND_PLAYBACK,
        C.PLAYER_HEADPHONE_KEEP_PLAYING_AFTER_TASK_REMOVED,
        C.PLAYER_HEADPHONE_AUDIO_FOCUS,
    )

    fun affectsPlayback(key: String?): Boolean = key == null || key in headphoneProfileKeys

    fun hasHeadphoneOrBluetoothAudio(context: Context): Boolean {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return false
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .any { isHeadphoneOrBluetoothAudioType(it.type, Build.VERSION.SDK_INT) }
    }

    fun isHeadphoneOrBluetoothAudioType(type: Int, apiLevel: Int = Build.VERSION.SDK_INT): Boolean =
        when (type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_USB_HEADSET -> true
            else -> apiLevel >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }

    fun current(context: Context): PlaybackAudioOptions =
        resolve(context.prefs(), hasHeadphoneOrBluetoothAudio(context))

    internal fun resolve(
        preferences: SharedPreferences,
        headphoneOrBluetoothAudioConnected: Boolean,
    ): PlaybackAudioOptions {
        val speakerOptions = speakerProfile(preferences)
        if (!headphoneOrBluetoothAudioConnected ||
            !preferences.getBoolean(C.PLAYER_HEADPHONE_OVERRIDES_ENABLED, false)
        ) {
            return speakerOptions
        }
        return headphoneProfile(preferences)
    }

    internal fun speakerProfile(preferences: SharedPreferences): PlaybackAudioOptions = PlaybackAudioOptions(
        backgroundPlaybackEnabled = preferences.getBoolean(C.SETTINGS_BACKGROUND_PLAYBACK, true),
        continueAfterClosingEnabled = preferences.getBoolean(C.PLAYER_KEEP_PLAYING_AFTER_TASK_REMOVED, true),
        mixAudioWithOtherApps = !preferences.getBoolean(C.PLAYER_AUDIO_FOCUS, false),
    )

    internal fun headphoneProfile(preferences: SharedPreferences): PlaybackAudioOptions {
        val speakerOptions = speakerProfile(preferences)
        return PlaybackAudioOptions(
            backgroundPlaybackEnabled = preferences.getBoolean(
                C.PLAYER_HEADPHONE_BACKGROUND_PLAYBACK,
                speakerOptions.backgroundPlaybackEnabled,
            ),
            continueAfterClosingEnabled = preferences.getBoolean(
                C.PLAYER_HEADPHONE_KEEP_PLAYING_AFTER_TASK_REMOVED,
                speakerOptions.continueAfterClosingEnabled,
            ),
            mixAudioWithOtherApps = !preferences.getBoolean(
                C.PLAYER_HEADPHONE_AUDIO_FOCUS,
                !speakerOptions.mixAudioWithOtherApps,
            ),
        )
    }
}
