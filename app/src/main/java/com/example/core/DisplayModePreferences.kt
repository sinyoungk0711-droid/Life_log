package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class DisplayViewMode(val labelKo: String, val subtitleKo: String) {
    AUTO("자동 (반응형)", "화면 크기에 맞춰 모바일·PC 자동 전환"),
    MOBILE("모바일 모드", "1단 세로 피드와 하단 내비게이션"),
    PC("PC 화면 모드", "사이드바 · 다단 워크스페이스 · 실시간 연동");

    companion object {
        fun fromRaw(raw: String?): DisplayViewMode {
            return entries.firstOrNull { it.name == raw } ?: AUTO
        }
    }
}

private val Context.displayModeDataStore by preferencesDataStore(name = "lifelog_display_prefs")

class DisplayModePreferences(context: Context) {
    private val appContext = context.applicationContext
    private val keyDisplayMode = stringPreferencesKey("display_view_mode")

    val displayModeFlow: Flow<DisplayViewMode> =
        appContext.displayModeDataStore.data.map { prefs ->
            DisplayViewMode.fromRaw(prefs[keyDisplayMode])
        }

    suspend fun setDisplayMode(mode: DisplayViewMode) {
        appContext.displayModeDataStore.edit { prefs ->
            prefs[keyDisplayMode] = mode.name
        }
    }
}
