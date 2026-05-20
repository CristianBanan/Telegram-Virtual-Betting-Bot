package com.theunit.tgbot.repository

import com.theunit.tgbot.domain.Bet
import com.theunit.tgbot.domain.BetStatus
import org.springframework.data.jpa.repository.JpaRepository

interface BetRepository : JpaRepository<Bet, Long> {
    fun findTop10ByUser_IdOrderByPlacedAtDesc(userId: Long): List<Bet>
    fun findByMatch_IdAndStatus(matchId: Long, status: BetStatus): List<Bet>
}
