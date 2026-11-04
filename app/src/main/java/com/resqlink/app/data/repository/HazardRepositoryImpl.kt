package com.resqlink.app.data.repository

import com.resqlink.app.data.local.dao.HazardDao
import com.resqlink.app.data.local.entity.HazardEntity
import com.resqlink.app.domain.model.HazardSeverity
import com.resqlink.app.domain.model.HazardType
import com.resqlink.app.domain.model.HazardZone
import com.resqlink.app.domain.repository.HazardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Hazard zones served entirely from the local Room cache (seeded by DatabaseSeeder). */
class HazardRepositoryImpl @Inject constructor(
    private val dao: HazardDao
) : HazardRepository {

    override fun observeHazards(): Flow<List<HazardZone>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }
}

private fun HazardEntity.toDomain() = HazardZone(
    id = id, type = HazardType.valueOf(type), severity = HazardSeverity.valueOf(severity),
    title = title, description = description, latitude = latitude, longitude = longitude,
    radiusMeters = radiusMeters, issuedAtEpochMillis = issuedAtEpochMillis, source = source
)
