package com.resqlink.app.domain.repository

import com.resqlink.app.domain.model.SosAlert
import kotlinx.coroutines.flow.Flow

interface SosRepository {
    fun observeAlerts(): Flow<List<SosAlert>>
    /** Persists locally (always works offline). */
    suspend fun triggerSos(alert: SosAlert)
}
