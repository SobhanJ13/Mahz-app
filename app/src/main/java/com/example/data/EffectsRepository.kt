package com.example.data

import com.example.model.LightEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class EffectsRepository(private val dao: CustomEffectDao) {
    val customEffects: Flow<List<LightEffect>> =
        dao.getAllEffects()
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    suspend fun saveEffect(effect: LightEffect): Long {
        return dao.insertEffect(CustomEffectEntity.fromDomain(effect))
    }

    suspend fun deleteEffect(id: Long) {
        dao.deleteEffectById(id)
    }
}
