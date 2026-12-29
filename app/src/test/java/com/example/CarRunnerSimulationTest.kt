package com.example

import com.example.ui.components.CarRunnerPhase
import com.example.ui.components.CarRunnerSimulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CarRunnerSimulationTest {
    @Test
    fun tapFromIdleStartsRunAndLaunchesJump() {
        val sim = CarRunnerSimulation(Random(42))
        assertEquals(CarRunnerPhase.IDLE, sim.phase)

        sim.onTap()
        assertEquals(CarRunnerPhase.RUNNING, sim.phase)
        assertTrue(sim.carVelocityY > 0f)

        // Advance simulation to reach airborne height, then land cleanly
        var maxHeight = 0f
        repeat(40) {
            sim.step(0.02f)
            if (sim.carY > maxHeight) maxHeight = sim.carY
        }
        assertTrue("Car should clear obstacle height cleanly, maxHeight=$maxHeight", maxHeight > 0.30f)
        assertEquals(0f, sim.carY, 0.0001f)
        assertTrue("Score should advance during run", sim.score > 0)
    }

    @Test
    fun obstacleCollisionEndsGameAndTapRestartsWithHighScorePreserved() {
        val sim = CarRunnerSimulation(Random(7))
        sim.startNewRun(jumpImmediately = false)
        assertEquals(CarRunnerPhase.RUNNING, sim.phase)

        // Run without jumping until an obstacle hits the car
        var steps = 0
        while (sim.phase == CarRunnerPhase.RUNNING && steps < 400) {
            sim.step(0.02f)
            steps++
        }
        assertEquals("Car should collide with first obstacle when not jumping", CarRunnerPhase.GAME_OVER, sim.phase)
        val achievedScore = sim.score
        assertTrue(achievedScore > 0)
        assertEquals(achievedScore, sim.highScore)

        // Immediate accidental tap inside cooldown should not dismiss game over
        sim.onTap()
        assertEquals(CarRunnerPhase.GAME_OVER, sim.phase)

        // After cooldown elapses, tap restarts cleanly while retaining highScore
        repeat(15) { sim.step(0.02f) }
        sim.onTap()
        assertEquals(CarRunnerPhase.RUNNING, sim.phase)
        assertEquals(0, sim.score)
        assertEquals(achievedScore, sim.highScore)
        assertTrue(sim.obstacles.isEmpty())
    }
}
