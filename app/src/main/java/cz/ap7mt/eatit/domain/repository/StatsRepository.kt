package cz.ap7mt.eatit.domain.repository

import cz.ap7mt.eatit.domain.model.Stats
import cz.ap7mt.eatit.domain.model.StatsPeriod
import kotlinx.coroutines.flow.Flow

interface StatsRepository {

    /** Statistics for [period]; emits again after every consumption. */
    fun observeStats(period: StatsPeriod): Flow<Stats>
}
