package com.theunit.tgbot.repository

import com.theunit.tgbot.domain.MatchEvent
import com.theunit.tgbot.domain.MatchStatus
import org.springframework.data.jpa.repository.JpaRepository

interface MatchEventRepository : JpaRepository<MatchEvent, Long> {
    fun findByExternalId(externalId: Long): MatchEvent?
    fun findTop10ByStatusOrderByStartTimeAsc(status: MatchStatus): List<MatchEvent>
}
