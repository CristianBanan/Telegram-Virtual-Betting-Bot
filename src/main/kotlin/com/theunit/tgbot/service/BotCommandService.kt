package com.theunit.tgbot.service

import com.theunit.tgbot.domain.MatchEvent
import com.theunit.tgbot.telegram.TelegramMessage
import org.springframework.stereotype.Service

@Service
class BotCommandService(
    private val bettingService: BettingService,
    private val footballDataService: FootballDataService,
    private val telegramApiClient: TelegramApiClient
) {

    fun handleMessage(message: TelegramMessage) {
        val text = message.text?.trim().orEmpty()
        if (text.isBlank()) {
            return
        }

        val chatId = message.chat.id
        val username = message.from?.username
        val parts = text.split(Regex("\\s+"))

        val response = try {
            when (parts.first().lowercase()) {
                "/start" -> {
                    bettingService.getOrCreateUser(chatId, username)
                    helpMessage()
                }
                "/help" -> helpMessage()
                "/balance" -> bettingService.buildBalanceMessage(chatId, username)
                "/matches" -> {
                    if (!footballDataService.isConfigured()) {
                        "Football-data API token is not configured in this running bot process. Restart the bot from a terminal where FOOTBALL_DATA_API_TOKEN is set."
                    } else {
                    footballDataService.syncMatches()
                    buildMatchesMessage(bettingService.listOpenMatches())
                    }
                }
                "/bet" -> {
                    if (parts.size < 4) {
                        "Usage: /bet <matchId> <HOME|DRAW|AWAY> <stake>"
                    } else {
                        bettingService.placeBet(chatId, username, parts[1].toLong(), parts[2], parts[3])
                    }
                }
                "/mybets" -> bettingService.buildMyBetsMessage(chatId, username)
                else -> helpMessage()
            }
        } catch (exception: Exception) {
            exception.message ?: "Something went wrong"
        }

        telegramApiClient.sendMessage(chatId, response)
    }

    private fun buildMatchesMessage(matches: List<MatchEvent>): String {
        if (matches.isEmpty()) {
            return "No open matches found right now."
        }

        return buildString {
            appendLine("Upcoming matches:")
            matches.forEach { match ->
                appendLine("#${match.id} ${match.leagueName}")
                appendLine("${match.homeTeam} vs ${match.awayTeam}")
                appendLine("${match.startTime}")
                appendLine("1 ${match.homeWinOdds} | X ${match.drawOdds} | 2 ${match.awayWinOdds}")
                appendLine()
            }
            append("Place bet with: /bet <matchId> <HOME|DRAW|AWAY> <stake>")
        }
    }

    private fun helpMessage(): String = """
        Commands:
        /start
        /help
        /balance
        /matches
        /bet <matchId> <HOME|DRAW|AWAY> <stake>
        /mybets
    """.trimIndent()
}
