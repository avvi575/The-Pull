package com.example.thepull.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.thepull.data.GameEngine
import com.example.thepull.data.GameSaveState
import com.example.thepull.data.TargetType
import kotlinx.coroutines.delay

// Global dark theme gradients for premium aesthetics
val DarkBgGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF0F0C20), Color(0xFF151026), Color(0xFF1E1430))
)

val AccentGold = Color(0xFFFFC107)
val AccentCyan = Color(0xFF00E5FF)
val AccentPink = Color(0xFFFF007F)

@Composable
fun MainMenuScreen(
    highScore: Int,
    coins: Int,
    onPlayClick: () -> Unit,
    onThemeClick: () -> Unit,
    onShopClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Pulse animation for Title
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val titleScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBgGradient),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Title
            Text(
                text = "THE PULL",
                fontSize = 58.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .scale(titleScale)
                    .shadow(16.dp, clip = false)
            )
            
            Text(
                text = "First-Person Epoch Catapults",
                fontSize = 16.sp,
                fontWeight = FontWeight.Light,
                color = AccentCyan,
                modifier = Modifier.padding(top = 8.dp, bottom = 48.dp)
            )

            // High score & Coin counter card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF261D3A)),
                border = BorderStroke(1.dp, Color(0xFF3D2D5A)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 36.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Star, contentDescription = "Score", tint = AccentGold, modifier = Modifier.size(28.dp))
                        Text("HIGH SCORE", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                        Text("$highScore", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    
                    Divider(modifier = Modifier.height(40.dp).width(1.dp), color = Color(0xFF3D2D5A))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "Gold", tint = AccentGold, modifier = Modifier.size(28.dp))
                        Text("GOLD COINS", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                        Text("$coins", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Navigation Buttons
            MenuButton(text = "LAUNCH PLAY", icon = Icons.Default.PlayArrow, brush = Brush.linearGradient(listOf(Color(0xFFE040FB), Color(0xFF00E5FF))), onClick = onPlayClick)
            Spacer(modifier = Modifier.height(16.dp))
            MenuButton(text = "SELECT EPOCH", icon = Icons.Default.LocationOn, brush = Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF00FF87))), onClick = onThemeClick)
            Spacer(modifier = Modifier.height(16.dp))
            MenuButton(text = "UPGRADE SHOP", icon = Icons.Default.ShoppingCart, brush = Brush.linearGradient(listOf(Color(0xFFFFB300), Color(0xFFFF3D00))), onClick = onShopClick)
            
            Spacer(modifier = Modifier.height(48.dp))

            // Reset
            Text(
                text = "Reset Progress",
                fontSize = 13.sp,
                color = Color.Red.copy(alpha = 0.7f),
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable { onResetClick() }
                    .padding(8.dp)
            )
        }
    }
}

@Composable
fun MenuButton(
    text: String,
    icon: ImageVector,
    brush: Brush,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(brush)
            .clickable { onClick() }
            .padding(1.dp), // Outlined border look
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1E1430).copy(alpha = 0.9f))
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
}

@Composable
fun ThemeSelectionScreen(
    currentTheme: String,
    onThemeSelect: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBgGradient)
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "SELECT THEME",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            // Cards list
            ThemeCard(
                title = "Medieval Age",
                desc = "Wooden trebuchets and ropes. Fire heavy boulders at castles and wild crows.",
                epochCode = GameSaveState.THEME_MEDIEVAL,
                isSelected = currentTheme == GameSaveState.THEME_MEDIEVAL,
                brush = Brush.linearGradient(colors = listOf(Color(0xFF8B5A2B), Color(0xFFCD853F))),
                onClick = { onThemeSelect(GameSaveState.THEME_MEDIEVAL) }
            )
            
            Spacer(modifier = Modifier.height(20.dp))

            ThemeCard(
                title = "Modern Age",
                desc = "Steel elastic slingshot mechanics. Fire chrome balls at targets and eagles.",
                epochCode = GameSaveState.THEME_MODERN,
                isSelected = currentTheme == GameSaveState.THEME_MODERN,
                brush = Brush.linearGradient(colors = listOf(Color(0xFF7F8C8D), Color(0xFFBDC3C7))),
                onClick = { onThemeSelect(GameSaveState.THEME_MODERN) }
            )
            
            Spacer(modifier = Modifier.height(20.dp))

            ThemeCard(
                title = "Futuristic Age",
                desc = "Magnetic plasma rails. Launch glowing fusion orbs at hovering cyber drones.",
                epochCode = GameSaveState.THEME_FUTURISTIC,
                isSelected = currentTheme == GameSaveState.THEME_FUTURISTIC,
                brush = Brush.linearGradient(colors = listOf(Color(0xFF00FFFF), Color(0xFFFF00FF))),
                onClick = { onThemeSelect(GameSaveState.THEME_FUTURISTIC) }
            )
        }
    }
}

@Composable
fun ThemeCard(
    title: String,
    desc: String,
    epochCode: String,
    isSelected: Boolean,
    brush: Brush,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF33254E) else Color(0xFF211931)
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) AccentCyan else Color(0xFF35294C)
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Theme Visual indicator
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = desc,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = AccentCyan,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

data class ShopItem(
    val id: String,
    val title: String,
    val description: String,
    val currentLevel: Int,
    val maxLevel: Int,
    val cost: Int,
    val icon: ImageVector
)

@Composable
fun UpgradeShopScreen(
    coins: Int,
    items: List<ShopItem>,
    onBuyUpgrade: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBgGradient)
            .padding(24.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "UPGRADES",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // Balance
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFF2A1C3C), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "Coins", tint = AccentGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$coins G",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Shop List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items) { item ->
                    UpgradeCard(item = item, userCoins = coins, onUpgradeClick = { onBuyUpgrade(item.id) })
                }
            }
        }
    }
}

@Composable
fun UpgradeCard(
    item: ShopItem,
    userCoins: Int,
    onUpgradeClick: () -> Unit
) {
    val isMaxLevel = item.currentLevel >= item.maxLevel
    val canAfford = userCoins >= item.cost && !isMaxLevel

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF211931)),
        border = BorderStroke(1.dp, Color(0xFF35294C)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Icon
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFF33254E), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = item.icon, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(24.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = item.description,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }

                // Level indicator
                Text(
                    text = "Lvl ${item.currentLevel}/${item.maxLevel}",
                    color = AccentCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cost or Max level label
                if (isMaxLevel) {
                    Text(
                        text = "MAX LEVEL",
                        color = Color.Green,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Cost: ",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${item.cost} Gold",
                            color = AccentGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                // Upgrade button
                Button(
                    onClick = onUpgradeClick,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) Color(0xFFE040FB) else Color(0xFF4A356A),
                        disabledContainerColor = Color(0xFF2C223C)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (isMaxLevel) "MAXED" else "UPGRADE",
                        color = if (canAfford) Color.White else Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun GamePlayScreen(
    engine: GameEngine,
    reloadDelayMs: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // HUD overlay state
    var score by remember { mutableStateOf(0) }
    var coinsEarned by remember { mutableStateOf(0) }
    var combo by remember { mutableStateOf(0) }
    var windForce by remember { mutableStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }

    // Sound effect trigger placeholder or haptic pulse trigger placeholder
    var shotCounter by remember { mutableStateOf(0) }

    // Regularly tick state from Engine to update Compose HUD
    LaunchedEffect(Unit) {
        while (true) {
            score = engine.score
            coinsEarned = engine.coinsEarned
            combo = engine.combo
            windForce = engine.wind
            delay(100) // update HUD every 100ms
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Main Game Canvas
        GameCanvas(
            engine = engine,
            reloadDelayMs = reloadDelayMs,
            onShoot = { shotCounter++ },
            modifier = Modifier.fillMaxSize()
        )

        // HUD overlay elements
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            // Row 1: Back/Pause + Score + Coins
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pause button
                IconButton(
                    onClick = { isPaused = true },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50.dp))
                ) {
                    Icon(imageVector = Icons.Default.Menu, contentDescription = "Pause", tint = Color.White)
                }

                // Score Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Score: ",
                            color = Color.LightGray,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "$score",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                }

                // Coins Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "Gold", tint = AccentGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+$coinsEarned G",
                            color = AccentGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Combo notification overlay
            AnimatedVisibility(
                visible = combo > 1,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFF5722).copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.scale(if (combo > 3) 1.15f else 1.0f)
                ) {
                    Text(
                        text = "$combo COMBO!",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Pause Modal Dialog Overlay
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f))
                    .clickable { /* Block clicks */ },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1430)),
                    border = BorderStroke(1.dp, Color(0xFF3D2D5A)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .width(300.dp)
                        .padding(16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "PAUSED",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "Current Session",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = "Gold Earned: $coinsEarned",
                            fontSize = 16.sp,
                            color = AccentGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                        )

                        // Dialog Buttons
                        Button(
                            onClick = { isPaused = false },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("RESUME", color = Color(0xFF0F0C20), fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = {
                                isPaused = false
                                onBack() // Exit to Main Menu, which triggers saving in MainActivity/ViewModel
                            },
                            border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("QUIT TO MENU", color = Color.Red.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
