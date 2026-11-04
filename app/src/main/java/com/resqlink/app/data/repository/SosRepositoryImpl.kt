package com.resqlink.app.data.repository

import com.resqlink.app.data.local.dao.SosDao
import com.resqlink.app.data.local.entity.SosEntity
import com.resqlink.app.domain.model.SosAlert
import com.resqlink.app.domain.model.SosStatus
import com.resqlink.app.domain.repository.SosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Offline-first SOS repository backed entirely by Room.
 * [triggerSos] returns as soon as the alert is safely persisted locally.
 */
class SosRepositoryImpl @Inject constructor(
    private val dao: SosDao
) : SosRepository {

    override fun observeAlerts(): Flow<List<SosAlert>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun triggerSos(alert: SosAlert) {
        dao.upsert(alert.toEntity())
    }
}

private fun SosEntity.toDomain() = SosAlert(
    id = id, userId = userId, latitude = latitude, longitude = longitude,
    message = message, severity = com.resqlink.app.domain.model.SosSeverity.valueOf(severity),
    status = SosStatus.valueOf(status), createdAtEpochMillis = createdAtEpochMillis,
    isMeshRelayed = isMeshRelayed, hopCount = hopCount
)

private fun SosAlert.toEntity() = SosEntity(
    id = id, userId = userId, latitude = latitude, longitude = longitude,
    message = message, severity = severity.name, status = status.name,
    createdAtEpochMillis = createdAtEpochMillis, isMeshRelayed = isMeshRelayed,
    isSyncedToServer = true, hopCount = hopCount
)
