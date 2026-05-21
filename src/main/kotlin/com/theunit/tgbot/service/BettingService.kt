package com.theunit.tgbot.service

import com.theunit.tgbot.config.TelegramBotProperties
import com.theunit.tgbot.domain.*
import com.theunit.tgbot.repository.BetRepository
import com.theunit.tgbot.repository.MatchEventRepository
import com.theunit.tgbot.repository.TelegramUserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime

@Service
class BettingService(
    private val userRepository: TelegramUserRepository,
    private val matchRepository: MatchEventRepository,
    private val betRepository: BetRepository,
    private val telegramApiClient: TelegramApiClient,
    private val properties: TelegramBotProperties
) {

    @Transactional
    fun getOrCreateUser(telegramId: Long, username: String?): TelegramUser {
        val existing = userRepository.findByTelegramId(telegramId)
        if (existing != null) {
            existing.username = username ?: existing.username
            return userRepository.save(existing)
        }

        return userRepository.save(
            TelegramUser(
                telegramId = telegramId,
                username = username,
                balance = scale(properties.startingBalance),
                createdAt = LocalDateTime.now()
            )
        )
    }

    @Transactional(readOnly = true)
    fun listOpenMatches(): List<MatchEvent> =
        matchRepository.findTop10ByStatusOrderByStartTimeAsc(MatchStatus.OPEN)
            .filter { it.startTime.isAfter(LocalDateTime.now()) }

    @Transactional
    fun placeBet(telegramId: Long, username: String?, matchId: Long, selectionRaw: String, stakeRaw: String): String {
        val user = getOrCreateUser(telegramId, username)
        val match = matchRepository.findById(matchId).orElseThrow { IllegalArgumentException("Match not found") }

        if (match.status != MatchStatus.OPEN || !match.startTime.isAfter(LocalDateTime.now())) {
            throw IllegalArgumentException("That match is not available for betting")
        }

        val selection = parseSelection(selectionRaw)
        val stake = scale(stakeRaw.toBigDecimalOrNull() ?: throw IllegalArgumentException("Stake must be a number"))

        if (stake <= BigDecimal.ZERO) {
            throw IllegalArgumentException("Stake must be greater than zero")
        }
        if (user.balance < stake) {
            throw IllegalArgumentException("Insufficient virtual balance")
        }

        val odds = when (selection) {
            BetSelection.HOME -> match.homeWinOdds
            BetSelection.DRAW -> match.drawOdds
            BetSelection.AWAY -> match.awayWinOdds
        }

        user.balance = scale(user.balance.subtract(stake))
        userRepository.save(user)

        val bet = betRepository.save(
            Bet(
                user = user,
                match = match,
                selection = selection,
                odds = odds,
                stake = stake,
                potentialPayout = scale(stake.multiply(odds)),
                status = BetStatus.OPEN,
                placedAt = LocalDateTime.now()
            )
        )

        return "Bet placed on ${match.homeTeam} vs ${match.awayTeam}\nSelection: ${selection.name}\nStake: EUR $stake\nPotential payout: EUR ${bet.potentialPayout}\nBalance: EUR ${user.balance}"
    }

    @Transactional(readOnly = true)
    fun buildBalanceMessage(telegramId: Long, username: String?): String {
        val user = getOrCreateUser(telegramId, username)
        return "Balance: EUR ${scale(user.balance)}"
    }

    @Transactional
    fun topUpBalance(telegramId: Long, username: String?, amountRaw: String): String {
        val user = getOrCreateUser(telegramId, username)
        val amount = scale(amountRaw.toBigDecimalOrNull() ?: throw IllegalArgumentException("Amount must be a number"))

        if (amount <= BigDecimal.ZERO) {
            throw IllegalArgumentException("Amount must be greater than zero")
        }

        user.balance = scale(user.balance.add(amount))
        userRepository.save(user)
        return "Added EUR $amount to your balance.\nNew balance: EUR ${user.balance}"
    }

    @Transactional
    fun withdrawBalance(telegramId: Long, username: String?, amountRaw: String): String {
        val user = getOrCreateUser(telegramId, username)
        val amount = scale(amountRaw.toBigDecimalOrNull() ?: throw IllegalArgumentException("Amount must be a number"))

        if (amount <= BigDecimal.ZERO) {
            throw IllegalArgumentException("Amount must be greater than zero")
        }
        if (user.balance < amount) {
            throw IllegalArgumentException("Insufficient virtual balance")
        }

        user.balance = scale(user.balance.subtract(amount))
        userRepository.save(user)
        return "Withdrawn EUR $amount from your balance.\nNew balance: EUR ${user.balance}"
    }

    @Transactional(readOnly = true)
    fun getMatch(matchId: Long): MatchEvent =
        matchRepository.findById(matchId).orElseThrow { IllegalArgumentException("Match not found") }

    @Transactional(readOnly = true)
    fun buildMyBetsMessage(telegramId: Long, username: String?): String {
        val user = getOrCreateUser(telegramId, username)
        val bets = betRepository.findTop10ByUser_IdOrderByPlacedAtDesc(user.id ?: 0)

        if (bets.isEmpty()) {
            return "No bets yet."
        }

        return buildString {
            appendLine("Your recent bets:")
            bets.forEach { bet ->
                appendLine("#${bet.id} ${bet.match?.homeTeam} vs ${bet.match?.awayTeam}")
                appendLine("${bet.selection} | stake EUR ${bet.stake} | payout EUR ${bet.potentialPayout} | ${bet.status}")
                if (bet.settledAt != null) {
                    appendLine("Settled at ${bet.settledAt}")
                }
                appendLine()
            }
        }.trim()
    }

    @Transactional
    fun settleOpenBetsForMatch(match: MatchEvent) {
        if (match.status != MatchStatus.FINISHED || match.result == null) {
            return
        }

        val openBets = betRepository.findByMatch_IdAndStatus(match.id ?: return, BetStatus.OPEN)
        val settledAt = LocalDateTime.now()

        openBets.forEach { bet ->
            val user = bet.user ?: return@forEach
            val won = bet.selection?.name == match.result?.name
            bet.status = if (won) BetStatus.WON else BetStatus.LOST
            bet.settledAt = settledAt

            if (won) {
                user.balance = scale(user.balance.add(bet.potentialPayout))
                userRepository.save(user)
                telegramApiClient.sendMessage(
                    user.telegramId,
                    "You won your bet on ${match.homeTeam} vs ${match.awayTeam}.\nPayout: EUR ${bet.potentialPayout}\nBalance: EUR ${user.balance}"
                )
            } else {
                telegramApiClient.sendMessage(
                    user.telegramId,
                    "You lost your bet on ${match.homeTeam} vs ${match.awayTeam}."
                )
            }

            betRepository.save(bet)
        }
    }

    private fun parseSelection(raw: String): BetSelection =
        try {
            BetSelection.valueOf(raw.trim().uppercase())
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Selection must be HOME, DRAW or AWAY")
        }

    private fun scale(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)
}
