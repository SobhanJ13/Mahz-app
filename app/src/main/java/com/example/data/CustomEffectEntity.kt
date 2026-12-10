package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.EffectStep
import com.example.model.LightEffect

@Entity(tableName = "custom_effects")
data class CustomEffectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val stepsJson: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): LightEffect {
        val list = stepsJson.split(";").mapNotNull { token ->
            val parts = token.split(",")
            if (parts.size >= 3) {
                val c0 = parts[0].trim() == "1"
                val c1 = parts[1].trim() == "1"
                val dur = parts[2].trim().toIntOrNull()?.coerceIn(20, 10000) ?: 250
                EffectStep(ch0 = c0, ch1 = c1, durationMs = dur)
            } else {
                null
            }
        }
        val safeList = list.ifEmpty {
            listOf(EffectStep(ch0 = true, ch1 = false, durationMs = 250))
        }
        return LightEffect(
            id = id,
            name = name,
            steps = safeList,
            isPreset = false,
            category = "ساخته شده"
        )
    }

    companion object {
        fun fromDomain(effect: LightEffect): CustomEffectEntity {
            val serialized = effect.steps.joinToString(";") { step ->
                val c0 = if (step.ch0) "1" else "0"
                val c1 = if (step.ch1) "1" else "0"
                "$c0,$c1,${step.clampedDuration()}"
            }
            return CustomEffectEntity(
                id = if (effect.id > 0) effect.id else 0,
                name = effect.name.trim(),
                stepsJson = serialized
            )
        }
    }
}
