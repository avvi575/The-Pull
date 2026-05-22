package com.example.thepull

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.thepull.data.GameEngine
import com.example.thepull.data.GameSaveState
import com.example.thepull.ui.game.*

@Composable
fun MainNavigation() {
  val context = LocalContext.current
  val saveState = remember { GameSaveState(context) }
  val gameEngine = remember { GameEngine() }

  val backStack = rememberNavBackStack(MainMenu)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        // 1. MAIN MENU
        entry<MainMenu> {
          var coins by remember { mutableStateOf(saveState.coins) }
          var highScore by remember { mutableStateOf(saveState.highScore) }

          // Sync save state data on navigate-back trigger
          LaunchedEffect(backStack.size) {
            coins = saveState.coins
            highScore = saveState.highScore
          }

          MainMenuScreen(
            highScore = highScore,
            coins = coins,
            onPlayClick = { backStack.add(GamePlay) },
            onThemeClick = { backStack.add(ThemeSelection) },
            onShopClick = { backStack.add(UpgradeShop) },
            onResetClick = {
              saveState.resetProgress()
              coins = saveState.coins
              highScore = saveState.highScore
            }
          )
        }

        // 2. THEME SELECTION
        entry<ThemeSelection> {
          var currentTheme by remember { mutableStateOf(saveState.currentTheme) }
          ThemeSelectionScreen(
            currentTheme = currentTheme,
            onThemeSelect = { theme ->
              saveState.currentTheme = theme
              currentTheme = theme
            },
            onBack = { backStack.removeLastOrNull() }
          )
        }

        // 3. UPGRADE SHOP
        entry<UpgradeShop> {
          var coins by remember { mutableStateOf(saveState.coins) }
          var tensionLvl by remember { mutableStateOf(saveState.tensionLevel) }
          var guideLvl by remember { mutableStateOf(saveState.guideLevel) }
          var reloadLvl by remember { mutableStateOf(saveState.reloadLevel) }
          var multishotLvl by remember { mutableStateOf(saveState.multishotLevel) }

          val shopItems = listOf(
            ShopItem("tension", "Tension Power", "Launches projectiles faster and further.", tensionLvl, 5, tensionLvl * 150, Icons.Default.Build),
            ShopItem("guide", "Trajectory Guide", "Increases flight path prediction dots.", guideLvl, 5, guideLvl * 100, Icons.Default.Info),
            ShopItem("reload", "Elastic Reload", "Decreases reloading speed cooldown.", reloadLvl, 5, reloadLvl * 200, Icons.Default.Refresh),
            ShopItem("multishot", "Multi-Shot", "Launches multiple projectiles in parallel.", multishotLvl, 3, multishotLvl * 450, Icons.Default.List)
          )

          UpgradeShopScreen(
            coins = coins,
            items = shopItems,
            onBuyUpgrade = { id ->
              val item = shopItems.first { it.id == id }
              if (coins >= item.cost) {
                saveState.coins -= item.cost
                coins = saveState.coins
                when (id) {
                  "tension" -> {
                    saveState.tensionLevel++
                    tensionLvl = saveState.tensionLevel
                  }
                  "guide" -> {
                    saveState.guideLevel++
                    guideLvl = saveState.guideLevel
                  }
                  "reload" -> {
                    saveState.reloadLevel++
                    reloadLvl = saveState.reloadLevel
                  }
                  "multishot" -> {
                    saveState.multishotLevel++
                    multishotLvl = saveState.multishotLevel
                  }
                }
              }
            },
            onBack = { backStack.removeLastOrNull() }
          )
        }

        // 4. GAME PLAY
        entry<GamePlay> {
          // Initialize/Configure active game engine states from upgrades
          LaunchedEffect(Unit) {
            gameEngine.theme = saveState.currentTheme
            gameEngine.tensionPower = saveState.tensionPower
            gameEngine.guideDotsCount = saveState.guideDotsCount
            gameEngine.projectileCount = saveState.projectileCount
            gameEngine.resetGame()
          }

          GamePlayScreen(
            engine = gameEngine,
            reloadDelayMs = saveState.reloadDelayMs,
            onBack = {
              // Commit coins and check high scores
              saveState.coins += gameEngine.coinsEarned
              if (gameEngine.score > saveState.highScore) {
                saveState.highScore = gameEngine.score
              }
              backStack.removeLastOrNull()
            }
          )
        }
      },
  )
}
