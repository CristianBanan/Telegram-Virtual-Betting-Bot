package com.theunit.tgbot.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "bot_bet")
class Bet(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    var user: TelegramUser? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    var match: MatchEvent? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    var selection: BetSelection? = null,

    @Column(nullable = false, precision = 6, scale = 2)
    var odds: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2)
    var stake: BigDecimal = BigDecimal.ZERO,

    @Column(name = "potential_payout", nullable = false, precision = 12, scale = 2)
    var potentialPayout: BigDecimal = BigDecimal.ZERO,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: BetStatus = BetStatus.OPEN,

    @Column(name = "placed_at", nullable = false)
    var placedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "settled_at")
    var settledAt: LocalDateTime? = null
)
