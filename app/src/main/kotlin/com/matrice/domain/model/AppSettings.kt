package com.matrice.domain.model

enum class ThemeMode { DARK, LIGHT, SYSTEM, DYNAMIC }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** Only matters while the theme is dark. */
    val pureBlack: Boolean = true,
    val haptics: Boolean = true,
    val soundOnScan: Boolean = false,
    val keepScreenOn: Boolean = false,
    /** Copies the content of a code when it is saved or shared. */
    val autoCopy: Boolean = false,
)
