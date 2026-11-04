package com.resqlink.app.data.repository

import com.resqlink.app.data.local.dao.FirstAidDao
import com.resqlink.app.data.local.entity.FirstAidEntity
import com.resqlink.app.domain.model.FirstAidGuide
import com.resqlink.app.domain.repository.FirstAidRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** First-aid guides served entirely from the local Room cache (seeded by DatabaseSeeder). */
class FirstAidRepositoryImpl @Inject constructor(
    private val dao: FirstAidDao
) : FirstAidRepository {

    override fun observeGuides(): Flow<List<FirstAidGuide>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun search(query: String): Flow<List<FirstAidGuide>> =
        dao.search(query).map { list -> list.map { it.toDomain() } }
}

private fun FirstAidEntity.toDomain() = FirstAidGuide(
    id = id, title = title, category = category, summary = summary,
    steps = steps, criticalWarning = criticalWarning, imageUrl = imageUrl
)
