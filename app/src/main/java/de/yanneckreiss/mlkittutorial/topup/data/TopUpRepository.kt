package de.yanneckreiss.mlkittutorial.topup.data

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Local store of electricity top-ups (progress 2.9). Moves behind the sync outbox later (9.3). */
@Singleton
class TopUpRepository @Inject constructor(private val dao: TopUpDao) {
    val topUps: Flow<List<TopUp>> = dao.getAll()

    suspend fun add(topUp: TopUp): Int = dao.insert(topUp).toInt()

    suspend fun delete(id: Int) = dao.deleteById(id)
}
