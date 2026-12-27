package com.gramophone.app.data.preferences

enum class ThemeMode(val storageKey: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromStorageKey(value: String?): ThemeMode =
            entries.firstOrNull { it.storageKey.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}
