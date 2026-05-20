package com.theunit.tgbot.service

import com.fasterxml.jackson.databind.JsonNode
import com.theunit.tgbot.config.FootballDataProperties
import com.theunit.tgbot.domain.MatchEvent
import com.theunit.tgbot.domain.MatchResult
import com.theunit.tgbot.domain.MatchStatus
import com.theunit.tgbot.repository.MatchEventRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.util.StringUtils
import org.springframework.web.client.RestClient
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime

@Service
class FootballDataService(
    private val properties: FootballDataProperties,
    private val footballDataRestClient: RestClient,
    private val matchRepository: MatchEventRepository,
    private val bettingService: BettingService
) {

    fun isConfigured(): Boolean = StringUtils.hasText(properties.apiToken)

    @Transactional
    fun syncMatches(): Int {
        if (!isConfigured()) {
            return 0
        }

        val dateFrom = LocalDate.now().minusDays(properties.daysBack)
        val dateTo = LocalDate.now().plusDays(properties.daysAhead)
        var count = 0

        properties.competitionCodes.forEach { code ->
            val body = footballDataRestClient.get()
                .uri("/competitions/{code}/matches?dateFrom={from}&dateTo={to}", code, dateFrom, dateTo)
                .header("X-Auth-Token", properties.apiToken)
                .retrieve()
                .body(JsonNode::class.java) ?: return@forEach

            body.path("matches").forEach { node ->
                upsertMatch(node)
                count++
            }
        }

        return count
    }

    private fun upsertMatch(node: JsonNode) {
        val externalId = node.path("id").asLong()
        val match = matchRepository.findByExternalId(externalId) ?: MatchEvent(externalId = externalId)

        val status = when (node.path("status").asText()) {
            "FINISHED" -> MatchStatus.FINISHED
            else -> MatchStatus.OPEN
        }

        match.leagueName = node.path("competition").path("name").asText("Unknown league")
        match.homeTeam = node.path("homeTeam").path("name").asText("Home")
        match.awayTeam = node.path("awayTeam").path("name").asText("Away")
        match.startTime = OffsetDateTime.parse(node.path("utcDate").asText()).toLocalDateTime()
        match.status = status
        match.result = parseResult(node)
        match.source = "FOOTBALL_DATA"
        match.homeWinOdds = demoOdds(externalId, 0)
        match.drawOdds = demoOdds(externalId, 1)
        match.awayWinOdds = demoOdds(externalId, 2)

        val saved = matchRepository.save(match)
        if (saved.status == MatchStatus.FINISHED && saved.result != null) {
            bettingService.settleOpenBetsForMatch(saved)
        }
    }

    private fun parseResult(node: JsonNode): MatchResult? =
        when (node.path("score").path("winner").asText()) {
            "HOME_TEAM" -> MatchResult.HOME
            "DRAW" -> MatchResult.DRAW
            "AWAY_TEAM" -> MatchResult.AWAY
            else -> null
        }

    private fun demoOdds(externalId: Long, offset: Int): BigDecimal {
        val seed = Math.floorMod(externalId.toInt() + offset * 37, 100)
        return BigDecimal.valueOf(1.55 + (seed / 100.0) * 2.25).setScale(2, RoundingMode.HALF_UP)
    }
}
