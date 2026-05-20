package com.theunit.tgbot.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "bot_match_event")
class MatchEvent(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "external_id", unique = true)
    var externalId: Long? = null,

    @Column(name = "league_name", nullable = false, length = 120)
    var leagueName: String = "",

    @Column(name = "home_team", nullable = false, length = 120)
    var homeTeam: String = "",

    @Column(name = "away_team", nullable = false, length = 120)
    var awayTeam: String = "",

    @Column(name = "start_time", nullable = false)
    var startTime: LocalDateTime = LocalDateTime.now(),

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: MatchStatus = MatchStatus.OPEN,

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    var result: MatchResult? = null,

    @Column(nullable = false, length = 30)
    var source: String = "FOOTBALL_DATA",

    @Column(name = "home_win_odds", nullable = false, precision = 6, scale = 2)
    var homeWinOdds: BigDecimal = BigDecimal.ZERO,

    @Column(name = "draw_odds", nullable = false, precision = 6, scale = 2)
    var drawOdds: BigDecimal = BigDecimal.ZERO,

    @Column(name = "away_win_odds", nullable = false, precision = 6, scale = 2)
    var awayWinOdds: BigDecimal = BigDecimal.ZERO
)
