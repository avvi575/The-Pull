package com.example.thepull

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object MainMenu : NavKey
@Serializable data object GamePlay : NavKey
@Serializable data object ThemeSelection : NavKey
@Serializable data object UpgradeShop : NavKey
