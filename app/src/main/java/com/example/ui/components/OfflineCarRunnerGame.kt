package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedAmberBright
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedCyanBright
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusOffline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal enum class CarRunnerPhase {
    IDLE,
    RUNNING,
    GAME_OVER
}

internal enum class ObstacleKind(
    val normWidth: Float,
    val normHeight: Float
) {
    SINGLE_CONE(normWidth = 0.045f, normHeight = 0.17f),
    DOUBLE_CONE(normWidth = 0.082f, normHeight = 0.17f),
    BARRIER(normWidth = 0.072f, normHeight = 0.21f),
    PYLON(normWidth = 0.042f, normHeight = 0.24f)
}

internal data class RunnerObstacle(
    val id: Int,
    val x: Float, // normalized horizontal position: 0f = left edge, 1f = right edge
    val kind: ObstacleKind
)

internal data class RunnerParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val color: Color
)

/**
 * Pure simulation state for the offline car runner mini-game.
 * Uses normalized world coordinates so physics feel identical across all screen widths:
 * - X: 0f (left) to 1f (right)
 * - Y: 0f (ground) upward in normalized track-height units (car height ~= 0.19f)
 */
internal class CarRunnerSimulation(
    private val random: Random = Random.Default
) {
    companion object {
        const val CAR_X = 0.14f
        const val CAR_WIDTH = 0.155f
        const val CAR_HEIGHT = 0.185f

        const val JUMP_VELOCITY = 2.55f
        const val GRAVITY = 8.4f
        const val BASE_SPEED = 0.56f
        const val MAX_SPEED = 1.08f
        const val SPEED_RAMP_PER_SEC = 0.012f
        const val JUMP_BUFFER_SEC = 0.11f
        const val GAME_OVER_COOLDOWN_SEC = 0.22f
    }

    var phase by mutableStateOf(CarRunnerPhase.IDLE)
        private set

    var carY: Float = 0f
        private set
    var carVelocityY: Float = 0f
        private set
    var wheelRotationDeg: Float = 0f
        private set
    var roadOffset: Float = 0f
        private set
    var skylineOffset: Float = 0f
        private set

    var speed: Float = BASE_SPEED
        private set
    var distanceScore: Float = 0f
        private set
    var score: Int = 0
        private set
    var highScore: Int = 0
        private set

    var obstacles: List<RunnerObstacle> = emptyList()
        private set
    var particles: List<RunnerParticle> = emptyList()
        private set

    private var nextObstacleId = 1
    private var spawnCooldown = 0.75f
    private var jumpBufferTimer = 0f
    internal var gameOverElapsed = 0f
        private set
    var renderTick by mutableIntStateOf(0)
        private set

    fun seedHighScore(savedHighScore: Int) {
        if (savedHighScore > highScore) {
            highScore = savedHighScore
        }
    }

    fun onTap() {
        when (phase) {
            CarRunnerPhase.IDLE -> {
                startNewRun(jumpImmediately = true)
            }

            CarRunnerPhase.RUNNING -> {
                if (carY <= 0.002f) {
                    triggerJump()
                } else {
                    jumpBufferTimer = JUMP_BUFFER_SEC
                }
            }

            CarRunnerPhase.GAME_OVER -> {
                if (gameOverElapsed >= GAME_OVER_COOLDOWN_SEC) {
                    startNewRun(jumpImmediately = false)
                }
            }
        }
        renderTick++
    }

    fun startNewRun(jumpImmediately: Boolean) {
        phase = CarRunnerPhase.RUNNING
        carY = 0f
        carVelocityY = 0f
        speed = BASE_SPEED
        distanceScore = 0f
        score = 0
        obstacles = emptyList()
        particles = emptyList()
        spawnCooldown = 0.85f
        jumpBufferTimer = 0f
        gameOverElapsed = 0f
        if (jumpImmediately) {
            triggerJump()
        }
    }

    private fun triggerJump() {
        carVelocityY = JUMP_VELOCITY
        jumpBufferTimer = 0f
        // Spawn launch boost sparks behind rear wheel
        val burst = List(6) { idx ->
            RunnerParticle(
                x = CAR_X + 0.02f,
                y = 0.03f + idx * 0.006f,
                vx = -0.25f - random.nextFloat() * 0.25f,
                vy = 0.12f + random.nextFloat() * 0.35f,
                life = 1f,
                color = if (idx % 2 == 0) LedCyanBright else LedAmberBright
            )
        }
        particles = (particles + burst).takeLast(18)
    }

    fun step(rawDtSec: Float) {
        val dt = rawDtSec.coerceIn(0f, 0.05f)
        if (dt <= 0f) return

        // Update particles in all non-idle states
        if (particles.isNotEmpty()) {
            particles = particles.mapNotNull { p ->
                val nextLife = p.life - dt * 2.8f
                if (nextLife <= 0f) null
                else p.copy(
                    x = p.x + p.vx * dt,
                    y = max(0f, p.y + p.vy * dt),
                    vy = p.vy - 1.2f * dt,
                    life = nextLife
                )
            }
        }

        when (phase) {
            CarRunnerPhase.IDLE -> {
                // Gentle idle road shimmer
                wheelRotationDeg = (wheelRotationDeg + 90f * dt) % 360f
                roadOffset = (roadOffset + 0.12f * dt) % 1f
            }

            CarRunnerPhase.GAME_OVER -> {
                gameOverElapsed += dt
            }

            CarRunnerPhase.RUNNING -> {
                speed = min(MAX_SPEED, speed + SPEED_RAMP_PER_SEC * dt)
                roadOffset = (roadOffset + speed * dt) % 1f
                skylineOffset = (skylineOffset + speed * 0.18f * dt) % 1f
                wheelRotationDeg = (wheelRotationDeg + speed * 920f * dt) % 360f

                if (jumpBufferTimer > 0f) {
                    jumpBufferTimer = max(0f, jumpBufferTimer - dt)
                }

                // Vertical physics
                carVelocityY -= GRAVITY * dt
                carY += carVelocityY * dt
                if (carY <= 0f) {
                    carY = 0f
                    carVelocityY = 0f
                    if (jumpBufferTimer > 0f) {
                        triggerJump()
                    }
                }

                // Score calculation (~18 pts/sec scaling with speed)
                distanceScore += speed * 26f * dt
                score = distanceScore.toInt()
                if (score > highScore) {
                    highScore = score
                }

                // Move and prune obstacles
                val moved = obstacles.mapNotNull { obs ->
                    val nextX = obs.x - speed * dt
                    if (nextX + obs.kind.normWidth < -0.05f) null else obs.copy(x = nextX)
                }

                // Spawn new obstacle when cooldown completes
                spawnCooldown -= dt
                val updatedObstacles = if (spawnCooldown <= 0f) {
                    val kind = pickObstacleKind(score)
                    val gapFactor = (0.72f + random.nextFloat() * 0.58f) * (BASE_SPEED / speed).coerceIn(0.62f, 1f)
                    spawnCooldown = gapFactor.coerceAtLeast(0.58f)
                    moved + RunnerObstacle(
                        id = nextObstacleId++,
                        x = 1.04f,
                        kind = kind
                    )
                } else {
                    moved
                }
                obstacles = updatedObstacles

                // Forgiving inset hitbox collision detection
                val carLeft = CAR_X + 0.022f
                val carRight = CAR_X + CAR_WIDTH - 0.022f
                val carBottom = carY + 0.01f
                val carTop = carY + CAR_HEIGHT - 0.03f

                val hit = updatedObstacles.any { obs ->
                    val obsLeft = obs.x + 0.008f
                    val obsRight = obs.x + obs.kind.normWidth - 0.008f
                    val obsBottom = 0f
                    val obsTop = obs.kind.normHeight - 0.022f
                    carRight > obsLeft &&
                        carLeft < obsRight &&
                        carTop > obsBottom &&
                        carBottom < obsTop
                }

                if (hit) {
                    phase = CarRunnerPhase.GAME_OVER
                    gameOverElapsed = 0f
                    val crashSparks = List(10) { idx ->
                        val angle = (idx / 10f) * PI.toFloat()
                        RunnerParticle(
                            x = CAR_X + CAR_WIDTH * 0.78f,
                            y = carY + 0.07f,
                            vx = cos(angle) * (0.28f + random.nextFloat() * 0.25f),
                            vy = sin(angle) * (0.35f + random.nextFloat() * 0.3f),
                            life = 1f,
                            color = if (idx % 2 == 0) StatusOffline else LedAmber
                        )
                    }
                    particles = crashSparks
                }
            }
        }
        renderTick++
    }

    private fun pickObstacleKind(currentScore: Int): ObstacleKind {
        val roll = random.nextFloat()
        return when {
            currentScore < 40 -> if (roll < 0.65f) ObstacleKind.SINGLE_CONE else ObstacleKind.BARRIER
            roll < 0.28f -> ObstacleKind.SINGLE_CONE
            roll < 0.54f -> ObstacleKind.DOUBLE_CONE
            roll < 0.80f -> ObstacleKind.BARRIER
            else -> ObstacleKind.PYLON
        }
    }
}

@Composable
fun OfflineCarRunnerGame(
    modifier: Modifier = Modifier
) {
    val tokens = LocalCockpitTokens.current
    val sim = remember { CarRunnerSimulation() }
    var savedHighScore by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(savedHighScore) {
        sim.seedHighScore(savedHighScore)
    }

    // Run the 60fps frame loop only while actively playing or settling crash particles/cooldown;
    // when idle or settled on Game Over, avoid burning 60fps UI frames while waiting on Wi-Fi.
    val activePhase = sim.phase
    LaunchedEffect(sim, activePhase) {
        if (activePhase == CarRunnerPhase.IDLE) return@LaunchedEffect
        var lastNanos = 0L
        while (
            sim.phase == CarRunnerPhase.RUNNING ||
            (sim.phase == CarRunnerPhase.GAME_OVER &&
                (sim.particles.isNotEmpty() || sim.gameOverElapsed < CarRunnerSimulation.GAME_OVER_COOLDOWN_SEC))
        ) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    sim.step(dt)
                    if (sim.highScore > savedHighScore) {
                        savedHighScore = sim.highScore
                    }
                }
                lastNanos = now
            }
        }
    }

    // Read tick so Canvas invalidates cleanly per simulation step
    val frameTick = sim.renderTick
    val phase = sim.phase
    val score = sim.score
    val highScore = max(sim.highScore, savedHighScore)
    val isMilestoneFlash = phase == CarRunnerPhase.RUNNING && score >= 100 && (score % 100) < 8

    val borderColor = when (phase) {
        CarRunnerPhase.GAME_OVER -> StatusOffline.copy(alpha = 0.72f)
        CarRunnerPhase.RUNNING -> LedCyan.copy(alpha = 0.52f)
        CarRunnerPhase.IDLE -> LedAmber.copy(alpha = 0.48f)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val cardBgBrush = remember(tokens.isDark) {
        Brush.verticalGradient(
            listOf(
                if (tokens.isDark) Color(0xFF0B1322) else Color(0xFF10192A),
                if (tokens.isDark) Color(0xFF060911) else Color(0xFF09101C)
            )
        )
    }
    val scratchPaths = remember { RunnerScratchPaths() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(174.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = LedCyan)
            ) {
                sim.onTap()
            }
            .semantics {
                contentDescription = when (phase) {
                    CarRunnerPhase.IDLE -> "مینی‌بازی آفلاین خودرو، برای پرش و شروع ضربه بزنید"
                    CarRunnerPhase.RUNNING -> "بازی در حال اجرا، امتیاز $score، برای پرش ضربه بزنید"
                    CarRunnerPhase.GAME_OVER -> "پایان بازی، امتیاز $score، برای شروع دوباره ضربه بزنید"
                }
            }
            .testTag("offline_car_game"),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, borderColor),
        tonalElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardBgBrush)
        ) {
            // Game Canvas forced LTR so driving direction matches standard runner flow
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Consume frameTick to bind draw pass to physics ticks
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick

                    val w = size.width
                    val h = size.height
                    val groundY = h * 0.78f
                    val trackHeight = groundY

                    // Subtle horizon glow
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = HorizonGlowColors,
                            startY = groundY - h * 0.34f,
                            endY = groundY
                        ),
                        topLeft = Offset(0f, groundY - h * 0.34f),
                        size = Size(w, h * 0.34f)
                    )

                    // Twinkling cockpit stars
                    drawStars(w = w, h = groundY, parallax = sim.skylineOffset)

                    // Distant skyline silhouettes
                    drawSkyline(w = w, groundY = groundY, parallax = sim.skylineOffset)

                    // Highway strip & neon horizon line
                    drawRoad(
                        w = w,
                        h = h,
                        groundY = groundY,
                        roadOffset = sim.roadOffset,
                        accent = if (phase == CarRunnerPhase.GAME_OVER) StatusOffline else LedCyan
                    )

                    // Obstacles
                    sim.obstacles.forEach { obs ->
                        drawObstacle(
                            obs = obs,
                            w = w,
                            groundY = groundY,
                            trackHeight = trackHeight,
                            paths = scratchPaths
                        )
                    }

                    // Player Car
                    drawPlayerCar(
                        carXNorm = CarRunnerSimulation.CAR_X,
                        carWidthNorm = CarRunnerSimulation.CAR_WIDTH,
                        carHeightNorm = CarRunnerSimulation.CAR_HEIGHT,
                        carYNorm = sim.carY,
                        carVelY = sim.carVelocityY,
                        wheelDeg = sim.wheelRotationDeg,
                        isCrashed = phase == CarRunnerPhase.GAME_OVER,
                        w = w,
                        groundY = groundY,
                        trackHeight = trackHeight,
                        paths = scratchPaths
                    )

                    // Sparks / launch particles
                    sim.particles.forEach { p ->
                        val px = p.x * w
                        val py = groundY - p.y * trackHeight
                        drawCircle(
                            color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                            radius = (2.5.dp.toPx() * p.life).coerceAtLeast(1f),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            // Top HUD bar (score + high score + mini badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xFF0E1828).copy(alpha = 0.85f),
                    border = BorderStroke(
                        0.8.dp,
                        if (phase == CarRunnerPhase.GAME_OVER) StatusOffline.copy(alpha = 0.6f)
                        else LedCyan.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when (phase) {
                                        CarRunnerPhase.IDLE -> LedAmber
                                        CarRunnerPhase.RUNNING -> LedCyan
                                        CarRunnerPhase.GAME_OVER -> StatusOffline
                                    }
                                )
                        )
                        Text(
                            text = "مسیر آفلاین",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD7E3F4),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (highScore > 0) {
                            Text(
                                text = "HI ${highScore.toString().padStart(5, '0')}",
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF93A6C2)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isMilestoneFlash) LedAmber.copy(alpha = 0.25f)
                            else Color(0xFF0D1727).copy(alpha = 0.85f),
                            border = BorderStroke(
                                0.8.dp,
                                if (isMilestoneFlash) LedAmber else LedCyan.copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = score.toString().padStart(5, '0'),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isMilestoneFlash) LedAmberBright else LedCyanBright,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("offline_car_game_score")
                            )
                        }
                    }
                }
            }

            // State prompt overlays (IDLE or GAME OVER)
            when (phase) {
                CarRunnerPhase.IDLE -> {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xFF0C1524).copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, LedAmber.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "برای پرش و شروع ضربه بزنید",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                CarRunnerPhase.GAME_OVER -> {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 12.dp)
                            .testTag("offline_car_game_over"),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF130B12).copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, StatusOffline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = LedAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "برخورد! امتیاز $score",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "برای شروع دوباره ضربه بزنید",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedAmberBright
                            )
                        }
                    }
                }

                CarRunnerPhase.RUNNING -> Unit
            }
        }
    }
}

private class RunnerScratchPaths {
    val conePath = Path()
    val stripePath = Path()
    val beamPath = Path()
    val bodyPath = Path()
    val glassPath = Path()
}

private val HorizonGlowColors = listOf(Color.Transparent, LedCyan.copy(alpha = 0.08f))
private val HeadlightBeamColors = listOf(LedAmber.copy(alpha = 0.32f), Color.Transparent)
private val CarBodyNormalColors = listOf(Color(0xFF253754), Color(0xFF131D30))
private val CarBodyCrashedColors = listOf(Color(0xFF472530), Color(0xFF21131B))

private val RunnerStars = listOf(
    Triple(0.10f, 0.22f, 1.4f),
    Triple(0.24f, 0.14f, 1.1f),
    Triple(0.39f, 0.29f, 1.6f),
    Triple(0.54f, 0.18f, 1.2f),
    Triple(0.68f, 0.26f, 1.5f),
    Triple(0.83f, 0.15f, 1.2f),
    Triple(0.94f, 0.31f, 1.4f)
)

private val RunnerSkylineBuildings = listOf(
    0.04f to 0.16f,
    0.13f to 0.24f,
    0.21f to 0.13f,
    0.33f to 0.20f,
    0.46f to 0.15f,
    0.58f to 0.25f,
    0.69f to 0.14f,
    0.79f to 0.21f,
    0.91f to 0.17f
)

private fun DrawScope.drawStars(w: Float, h: Float, parallax: Float) {
    RunnerStars.forEachIndexed { idx, (sx, sy, r) ->
        val shiftedX = ((sx - parallax * 0.45f) % 1f + 1f) % 1f
        val alpha = if (idx % 2 == 0) 0.42f else 0.24f
        drawCircle(
            color = if (idx % 3 == 0) LedCyanBright.copy(alpha = alpha)
            else Color(0xFFDCE8FA).copy(alpha = alpha),
            radius = r.dp.toPx(),
            center = Offset(shiftedX * w, sy * h)
        )
    }
}

private fun DrawScope.drawSkyline(w: Float, groundY: Float, parallax: Float) {
    val bWidth = w * 0.065f
    RunnerSkylineBuildings.forEach { (bx, bhNorm) ->
        val xPos = (((bx - parallax) % 1.15f + 1.15f) % 1.15f - 0.075f) * w
        val bh = groundY * bhNorm
        drawRoundRect(
            color = Color(0xFF101C30),
            topLeft = Offset(xPos, groundY - bh),
            size = Size(bWidth, bh + 2f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

private fun DrawScope.drawRoad(
    w: Float,
    h: Float,
    groundY: Float,
    roadOffset: Float,
    accent: Color
) {
    // Asphalt fill
    drawRect(
        color = Color(0xFF0A0F1A),
        topLeft = Offset(0f, groundY),
        size = Size(w, h - groundY)
    )
    // Crisp horizon neon line
    drawLine(
        color = accent.copy(alpha = 0.72f),
        start = Offset(0f, groundY),
        end = Offset(w, groundY),
        strokeWidth = 1.6.dp.toPx()
    )
    // Scrolling dashed lane markers
    val dashCount = 8
    val segmentW = w / dashCount
    val dashW = segmentW * 0.45f
    val dashY = groundY + (h - groundY) * 0.48f
    for (i in -1..dashCount) {
        val x = i * segmentW - (roadOffset * segmentW * 2f) % segmentW
        drawRoundRect(
            color = LedAmber.copy(alpha = 0.48f),
            topLeft = Offset(x, dashY),
            size = Size(dashW, 2.5.dp.toPx()),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}

private fun DrawScope.drawObstacle(
    obs: RunnerObstacle,
    w: Float,
    groundY: Float,
    trackHeight: Float,
    paths: RunnerScratchPaths
) {
    val obsW = obs.kind.normWidth * w
    val obsH = obs.kind.normHeight * trackHeight
    val left = obs.x * w
    val top = groundY - obsH

    when (obs.kind) {
        ObstacleKind.SINGLE_CONE -> drawTrafficCone(left, top, obsW, obsH, paths)
        ObstacleKind.DOUBLE_CONE -> {
            val singleW = obsW * 0.47f
            drawTrafficCone(left, top, singleW, obsH, paths)
            drawTrafficCone(left + obsW - singleW, top + obsH * 0.08f, singleW, obsH * 0.92f, paths)
        }

        ObstacleKind.BARRIER -> {
            // Roadwork hazard barrier with amber/red glow strip
            val legW = obsW * 0.14f
            drawRect(
                color = Color(0xFF334155),
                topLeft = Offset(left + obsW * 0.12f, top + obsH * 0.45f),
                size = Size(legW, obsH * 0.55f)
            )
            drawRect(
                color = Color(0xFF334155),
                topLeft = Offset(left + obsW * 0.74f, top + obsH * 0.45f),
                size = Size(legW, obsH * 0.55f)
            )
            // Board
            val boardH = obsH * 0.48f
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(left, top + obsH * 0.12f),
                size = Size(obsW, boardH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            // Diagonal warning stripes (amber & red)
            drawRoundRect(
                color = StatusOffline,
                topLeft = Offset(left + 2.dp.toPx(), top + obsH * 0.22f),
                size = Size(obsW * 0.36f, boardH * 0.55f),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            drawRoundRect(
                color = LedAmber,
                topLeft = Offset(left + obsW * 0.46f, top + obsH * 0.22f),
                size = Size(obsW * 0.44f, boardH * 0.55f),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            // Top amber beacon
            drawCircle(
                color = LedAmberBright,
                radius = 2.6.dp.toPx(),
                center = Offset(left + obsW * 0.5f, top + obsH * 0.08f)
            )
        }

        ObstacleKind.PYLON -> {
            // Tall neon cyan/amber cyber bollard
            drawRoundRect(
                color = Color(0xFF1E2A3E),
                topLeft = Offset(left + obsW * 0.15f, top),
                size = Size(obsW * 0.7f, obsH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = LedCyan,
                topLeft = Offset(left + obsW * 0.22f, top + obsH * 0.14f),
                size = Size(obsW * 0.56f, obsH * 0.16f),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            drawRoundRect(
                color = LedAmber,
                topLeft = Offset(left + obsW * 0.22f, top + obsH * 0.42f),
                size = Size(obsW * 0.56f, obsH * 0.16f),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            // Base plate
            drawRoundRect(
                color = Color(0xFF3A4B66),
                topLeft = Offset(left, groundY - 4.dp.toPx()),
                size = Size(obsW, 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawTrafficCone(
    left: Float,
    top: Float,
    coneW: Float,
    coneH: Float,
    paths: RunnerScratchPaths
) {
    // Base
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(left, top + coneH - 3.5.dp.toPx()),
        size = Size(coneW, 3.5.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
    // Cone body
    val conePath = paths.conePath.apply {
        reset()
        moveTo(left + coneW * 0.36f, top)
        lineTo(left + coneW * 0.64f, top)
        lineTo(left + coneW * 0.86f, top + coneH - 3.dp.toPx())
        lineTo(left + coneW * 0.14f, top + coneH - 3.dp.toPx())
        close()
    }
    drawPath(conePath, color = LedAmberDeepCompat)
    // Reflective white/cyan stripe
    val stripePath = paths.stripePath.apply {
        reset()
        moveTo(left + coneW * 0.29f, top + coneH * 0.38f)
        lineTo(left + coneW * 0.71f, top + coneH * 0.38f)
        lineTo(left + coneW * 0.76f, top + coneH * 0.58f)
        lineTo(left + coneW * 0.24f, top + coneH * 0.58f)
        close()
    }
    drawPath(stripePath, color = LedAmberBright)
}

private val LedAmberDeepCompat = Color(0xFFE07A16)

private fun DrawScope.drawPlayerCar(
    carXNorm: Float,
    carWidthNorm: Float,
    carHeightNorm: Float,
    carYNorm: Float,
    carVelY: Float,
    wheelDeg: Float,
    isCrashed: Boolean,
    w: Float,
    groundY: Float,
    trackHeight: Float,
    paths: RunnerScratchPaths
) {
    val carW = carWidthNorm * w
    val carH = carHeightNorm * trackHeight
    val left = carXNorm * w
    val bottom = groundY - carYNorm * trackHeight
    val top = bottom - carH

    // Ground shadow that shrinks when jumping
    val shadowScale = (1f - carYNorm * 1.4f).coerceIn(0.35f, 1f)
    drawOval(
        color = (if (isCrashed) StatusOffline else LedCyan).copy(alpha = 0.22f * shadowScale),
        topLeft = Offset(
            left + carW * (1f - shadowScale) * 0.5f,
            groundY - 2.dp.toPx()
        ),
        size = Size(carW * shadowScale, 4.dp.toPx())
    )

    val tiltDeg = when {
        isCrashed -> -8f
        carYNorm > 0.005f -> (-carVelY * 4.5f).coerceIn(-12f, 11f)
        else -> 0f
    }

    rotate(
        degrees = tiltDeg,
        pivot = Offset(left + carW * 0.5f, bottom - carH * 0.35f)
    ) {
        // Headlight cone ahead of car
        if (!isCrashed) {
            val beamPath = paths.beamPath.apply {
                reset()
                moveTo(left + carW * 0.96f, top + carH * 0.48f)
                lineTo(left + carW * 1.72f, top + carH * 0.26f)
                lineTo(left + carW * 1.72f, bottom - carH * 0.08f)
                lineTo(left + carW * 0.96f, top + carH * 0.64f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.horizontalGradient(
                    colors = HeadlightBeamColors,
                    startX = left + carW * 0.95f,
                    endX = left + carW * 1.72f
                )
            )
        }

        // Main sporty car body silhouette
        val wheelRadius = (carH * 0.23f).coerceAtLeast(4.5.dp.toPx())
        val chassisBottom = bottom - wheelRadius * 0.62f
        val bodyPath = paths.bodyPath.apply {
            reset()
            moveTo(left + carW * 0.04f, chassisBottom)
            lineTo(left + carW * 0.02f, top + carH * 0.42f) // rear bumper
            lineTo(left + carW * 0.16f, top + carH * 0.34f) // rear deck
            lineTo(left + carW * 0.32f, top + carH * 0.06f) // rear pillar
            lineTo(left + carW * 0.62f, top + carH * 0.06f) // roof
            lineTo(left + carW * 0.78f, top + carH * 0.36f) // windshield
            lineTo(left + carW * 0.96f, top + carH * 0.44f) // hood nose
            lineTo(left + carW * 0.98f, chassisBottom) // front bumper
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = if (isCrashed) CarBodyCrashedColors else CarBodyNormalColors,
                startY = top,
                endY = chassisBottom
            )
        )

        // Cyan side LED belt trim
        drawLine(
            color = if (isCrashed) StatusOffline else LedCyan,
            start = Offset(left + carW * 0.10f, top + carH * 0.56f),
            end = Offset(left + carW * 0.92f, top + carH * 0.56f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Cabin windshield & side window
        val glassPath = paths.glassPath.apply {
            reset()
            moveTo(left + carW * 0.34f, top + carH * 0.13f)
            lineTo(left + carW * 0.60f, top + carH * 0.13f)
            lineTo(left + carW * 0.73f, top + carH * 0.36f)
            lineTo(left + carW * 0.25f, top + carH * 0.36f)
            close()
        }
        drawPath(
            path = glassPath,
            color = LedCyanBright.copy(alpha = if (isCrashed) 0.28f else 0.55f)
        )

        // Amber headlight & Red taillight
        drawCircle(
            color = if (isCrashed) LedAmber.copy(alpha = 0.4f) else LedAmberBright,
            radius = 2.2.dp.toPx(),
            center = Offset(left + carW * 0.95f, top + carH * 0.52f)
        )
        drawCircle(
            color = StatusOffline,
            radius = 2.0.dp.toPx(),
            center = Offset(left + carW * 0.04f, top + carH * 0.48f)
        )

        // Wheels
        val rearWheelCenter = Offset(left + carW * 0.24f, bottom - wheelRadius)
        val frontWheelCenter = Offset(left + carW * 0.78f, bottom - wheelRadius)
        drawCarWheel(rearWheelCenter, wheelRadius, wheelDeg, if (isCrashed) StatusOffline else LedCyan)
        drawCarWheel(frontWheelCenter, wheelRadius, wheelDeg, if (isCrashed) StatusOffline else LedCyan)
    }
}

private fun DrawScope.drawCarWheel(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    rimAccent: Color
) {
    // Tire
    drawCircle(
        color = Color(0xFF0A0E16),
        radius = radius,
        center = center
    )
    // Rim ring
    drawCircle(
        color = rimAccent.copy(alpha = 0.85f),
        radius = radius * 0.56f,
        center = center
    )
    // Rotating spokes
    val spokeLen = radius * 0.50f
    for (i in 0 until 3) {
        val rad = ((rotationDeg + i * 60f) * PI / 180.0).toFloat()
        val dx = cos(rad) * spokeLen
        val dy = sin(rad) * spokeLen
        drawLine(
            color = Color(0xFF0E1726),
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    // Hubcap center
    drawCircle(
        color = Color(0xFF1E293B),
        radius = radius * 0.2f,
        center = center
    )
}
