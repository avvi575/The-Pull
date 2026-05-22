package com.example.thepull.data

import java.util.UUID
import kotlin.math.sin
import kotlin.random.Random

enum class TargetType {
    STATIC,
    DYNAMIC,
    SPECIAL_GOLD,
    SPECIAL_EXPLOSIVE
}

data class Projectile(
    val id: String = UUID.randomUUID().toString(),
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val radius: Float = 3f
)

// Renamed from Target to GameTarget to avoid conflict with kotlin.annotation.Target
data class GameTarget(
    val id: String = UUID.randomUUID().toString(),
    var x: Float,
    var y: Float,
    var z: Float,
    val radius: Float,
    val type: TargetType,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val coinReward: Int,
    var isDead: Boolean = false,
    var angleOffset: Float = Random.nextFloat() * 6.28f,
    var speedScale: Float = Random.nextFloat() * 0.5f + 0.8f
)

data class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var alpha: Float = 1f,
    val color: Long,
    val size: Float
)

data class TextPopup(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    var x: Float,
    var y: Float,
    var z: Float,
    var alpha: Float = 1f,
    val color: Long,
    var age: Int = 0,
    val maxAge: Int = 30
)

class GameEngine(
    var theme: String = GameSaveState.THEME_MEDIEVAL,
    var tensionPower: Float = 12f,
    var guideDotsCount: Int = 5,
    var projectileCount: Int = 1
) {
    val projectiles = mutableListOf<Projectile>()
    val targets = mutableListOf<GameTarget>()
    val particles = mutableListOf<Particle>()
    val popups = mutableListOf<TextPopup>()

    var score = 0
    var coinsEarned = 0
    var combo = 0
    var wind = 0f
    private var timeElapsed = 0f

    private val gravity = 9.8f
    private val windChangeChance = 0.02f

    init {
        resetGame()
    }

    fun resetGame() {
        projectiles.clear()
        targets.clear()
        particles.clear()
        popups.clear()
        score = 0
        coinsEarned = 0
        combo = 0
        wind = Random.nextFloat() * 4f - 2f
        timeElapsed = 0f
        spawnInitialTargets()
    }

    private fun spawnInitialTargets() {
        targets.add(createTarget(x = -40f, y = 20f, z = 100f, type = TargetType.STATIC))
        targets.add(createTarget(x = 0f, y = 35f, z = 140f, type = TargetType.DYNAMIC))
        targets.add(createTarget(x = 40f, y = 15f, z = 170f, type = TargetType.SPECIAL_GOLD))
    }

    private fun createTarget(x: Float, y: Float, z: Float, type: TargetType): GameTarget {
        val radius = when (type) {
            TargetType.STATIC -> 8f
            TargetType.DYNAMIC -> 6f
            TargetType.SPECIAL_GOLD -> 5f
            TargetType.SPECIAL_EXPLOSIVE -> 7f
        }
        val reward = when (type) {
            TargetType.STATIC -> 10
            TargetType.DYNAMIC -> 25
            TargetType.SPECIAL_GOLD -> 75
            TargetType.SPECIAL_EXPLOSIVE -> 15
        }
        val vx = if (type == TargetType.DYNAMIC) {
            if (Random.nextBoolean()) 15f else -15f
        } else 0f

        return GameTarget(
            x = x, y = y, z = z,
            radius = radius, type = type,
            vx = vx, coinReward = reward
        )
    }

    fun fireProjectile(pullX: Float, pullY: Float) {
        val launchSpeedMultiplier = tensionPower * 1.5f
        val vx = -pullX * 0.15f * launchSpeedMultiplier
        val vy = maxOf(5f, pullY * 0.2f * launchSpeedMultiplier)
        val vz = maxOf(10f, pullY * 0.35f * launchSpeedMultiplier)

        if (projectileCount == 1) {
            projectiles.add(Projectile(x = 0f, y = 5f, z = 10f, vx = vx, vy = vy, vz = vz))
        } else {
            val angleSpread = 4f
            for (i in 0 until projectileCount) {
                val offset = (i - (projectileCount - 1) / 2.0f) * angleSpread
                projectiles.add(Projectile(
                    x = offset, y = 5f, z = 10f,
                    vx = vx + offset * 0.5f, vy = vy, vz = vz
                ))
            }
        }
    }

    fun update(dt: Float) {
        timeElapsed += dt

        if (Random.nextFloat() < windChangeChance) {
            wind += Random.nextFloat() * 1f - 0.5f
            wind = wind.coerceIn(-4f, 4f)
        }

        if (targets.count { !it.isDead } < 3) spawnRandomTarget()

        targets.forEach { target ->
            if (target.isDead) return@forEach
            if (target.type == TargetType.DYNAMIC) {
                target.x += target.vx * dt * target.speedScale
                target.y += sin(timeElapsed * 3f + target.angleOffset) * 8f * dt
                if (target.x > 100f && target.vx > 0) target.vx = -target.vx
                else if (target.x < -100f && target.vx < 0) target.vx = -target.vx
            } else if (target.type == TargetType.SPECIAL_GOLD) {
                target.x += sin(timeElapsed * 1.5f + target.angleOffset) * 3f * dt
                target.y += sin(timeElapsed * 2f + target.angleOffset) * 2f * dt
            }
        }

        val projectilesToRemove = mutableListOf<Projectile>()
        projectiles.forEach { proj ->
            proj.x += proj.vx * dt
            proj.y += proj.vy * dt
            proj.z += proj.vz * dt
            proj.vy -= gravity * dt
            proj.vx += wind * dt * 2.5f

            if (proj.y < 0f || proj.z > 220f || proj.x < -150f || proj.x > 150f) {
                projectilesToRemove.add(proj)
                if (proj.y < 2f && proj.z > 20f) {
                    spawnSplashParticles(proj.x, 0f, proj.z, count = 10, color = 0xFF8B5A2B)
                }
                combo = 0
                return@forEach
            }

            targets.forEach { target ->
                if (target.isDead) return@forEach
                val dx = proj.x - target.x
                val dy = proj.y - target.y
                val dz = proj.z - target.z
                val distSq = dx * dx + dy * dy + dz * dz
                val collRad = target.radius + proj.radius
                if (distSq < collRad * collRad) {
                    handleTargetHit(target, proj)
                    projectilesToRemove.add(proj)
                }
            }
        }
        projectiles.removeAll(projectilesToRemove)

        val particlesToRemove = mutableListOf<Particle>()
        particles.forEach { part ->
            part.x += part.vx * dt; part.y += part.vy * dt; part.z += part.vz * dt
            part.vy -= gravity * dt * 0.4f
            part.alpha -= dt * 1.2f
            if (part.alpha <= 0f || part.y < 0f) particlesToRemove.add(part)
        }
        particles.removeAll(particlesToRemove)

        val popupsToRemove = mutableListOf<TextPopup>()
        popups.forEach { pop ->
            pop.y += 10f * dt
            pop.age++
            pop.alpha = 1f - (pop.age.toFloat() / pop.maxAge.toFloat())
            if (pop.age >= pop.maxAge) popupsToRemove.add(pop)
        }
        popups.removeAll(popupsToRemove)
    }

    private fun spawnRandomTarget() {
        val rand = Random.nextFloat()
        val type = when {
            rand < 0.1f -> TargetType.SPECIAL_GOLD
            rand > 0.85f -> TargetType.SPECIAL_EXPLOSIVE
            rand > 0.5f -> TargetType.DYNAMIC
            else -> TargetType.STATIC
        }
        val rx = Random.nextFloat() * 100f - 50f
        val ry = Random.nextFloat() * 30f + 10f
        val rz = Random.nextFloat() * 100f + 80f
        targets.add(createTarget(rx, ry, rz, type))
    }

    private fun handleTargetHit(target: GameTarget, projectile: Projectile) {
        target.isDead = true
        combo++
        val comboMultiplier = if (combo > 1) combo else 1
        val points = when (target.type) {
            TargetType.STATIC -> 100
            TargetType.DYNAMIC -> 250
            TargetType.SPECIAL_GOLD -> 500
            TargetType.SPECIAL_EXPLOSIVE -> 150
        } * comboMultiplier
        val goldReward = target.coinReward * comboMultiplier
        score += points
        coinsEarned += goldReward

        val displayColor = when (target.type) {
            TargetType.STATIC -> 0xFF4CAF50
            TargetType.DYNAMIC -> 0xFFFFC107
            TargetType.SPECIAL_GOLD -> 0xFFFF5722
            TargetType.SPECIAL_EXPLOSIVE -> 0xFFE91E63
        }
        val textMsg = if (combo > 1) "+$goldReward Gold (${combo}x Combo!)" else "+$goldReward Gold"
        popups.add(TextPopup(text = textMsg, x = target.x, y = target.y + 5f, z = target.z, color = displayColor))

        val particleColor = when (theme) {
            GameSaveState.THEME_MEDIEVAL -> 0xFFD2B48C
            GameSaveState.THEME_MODERN -> 0xFFFF6347
            GameSaveState.THEME_FUTURISTIC -> 0xFF00FFFF
            else -> 0xFFFFFFFF
        }
        spawnExplosionParticles(target.x, target.y, target.z, count = 25, color = particleColor)

        if (target.type == TargetType.SPECIAL_EXPLOSIVE) triggerExplosiveChain(target)
    }

    private fun triggerExplosiveChain(barrel: GameTarget) {
        val explosionRange = 45f
        popups.add(TextPopup(text = "BOOM!", x = barrel.x, y = barrel.y + 10f, z = barrel.z, color = 0xFFFF3333))
        spawnExplosionParticles(barrel.x, barrel.y, barrel.z, count = 50, color = 0xFFFF5511)

        targets.forEach { target ->
            if (target.isDead || target.id == barrel.id) return@forEach
            val dx = target.x - barrel.x
            val dy = target.y - barrel.y
            val dz = target.z - barrel.z
            val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
            if (dist < explosionRange) {
                target.isDead = true
                val comboBonus = if (combo > 1) combo else 1
                val chainReward = (target.coinReward * 1.5f).toInt() * comboBonus
                score += 300 * comboBonus
                coinsEarned += chainReward
                popups.add(TextPopup(text = "Chain +$chainReward Gold", x = target.x, y = target.y + 5f, z = target.z, color = 0xFFFF9800))
                spawnExplosionParticles(target.x, target.y, target.z, count = 20, color = 0xFFFFAA00)
                if (target.type == TargetType.SPECIAL_EXPLOSIVE) triggerExplosiveChain(target)
            }
        }
    }

    private fun spawnExplosionParticles(x: Float, y: Float, z: Float, count: Int, color: Long) {
        for (i in 0 until count) {
            val vx = Random.nextFloat() * 40f - 20f
            val vy = Random.nextFloat() * 40f - 10f
            val vz = Random.nextFloat() * 40f - 20f
            particles.add(Particle(x, y, z, vx, vy, vz, color = color, size = Random.nextFloat() * 4f + 2f))
        }
    }

    private fun spawnSplashParticles(x: Float, y: Float, z: Float, count: Int, color: Long) {
        for (i in 0 until count) {
            val vx = Random.nextFloat() * 16f - 8f
            val vy = Random.nextFloat() * 12f + 2f
            val vz = Random.nextFloat() * 16f - 8f
            particles.add(Particle(x, y, z, vx, vy, vz, color = color, size = Random.nextFloat() * 3f + 1f))
        }
    }

    fun getTrajectoryPoints(pullX: Float, pullY: Float): List<Triple<Float, Float, Float>> {
        val points = mutableListOf<Triple<Float, Float, Float>>()
        val launchSpeedMultiplier = tensionPower * 1.5f
        var vx = -pullX * 0.15f * launchSpeedMultiplier
        var vy = maxOf(5f, pullY * 0.2f * launchSpeedMultiplier)
        var vz = maxOf(10f, pullY * 0.35f * launchSpeedMultiplier)
        var x = 0f; var y = 5f; var z = 10f
        val dt = 0.12f
        for (i in 0 until guideDotsCount) {
            x += vx * dt; y += vy * dt; z += vz * dt
            vy -= gravity * dt
            vx += wind * dt * 2.5f
            if (y < 0f || z > 220f) break
            points.add(Triple(x, y, z))
        }
        return points
    }
}
