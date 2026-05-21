package com.theunit.tgbot.service

import com.theunit.tgbot.domain.MatchEvent
import com.theunit.tgbot.domain.BotState
import com.theunit.tgbot.repository.BotStateRepository
import com.theunit.tgbot.telegram.TelegramCallbackQuery
import com.theunit.tgbot.telegram.TelegramInlineKeyboardButton
import com.theunit.tgbot.telegram.TelegramInlineKeyboardMarkup
import com.theunit.tgbot.telegram.TelegramKeyboardButton
import com.theunit.tgbot.telegram.TelegramMessage
import com.theunit.tgbot.telegram.TelegramReplyKeyboardMarkup
import org.springframework.stereotype.Service

@Service
class BotCommandService(
    private val bettingService: BettingService,
    private val footballDataService: FootballDataService,
    private val telegramApiClient: TelegramApiClient,
    private val stateRepository: BotStateRepository
) {

    fun handleMessage(message: TelegramMessage) {
        val text = message.text?.trim().orEmpty()
        if (text.isBlank()) {
            return
        }

        val chatId = message.chat.id
        val username = message.from?.username
        val normalizedText = text.lowercase()
        val parts = text.split(Regex("\\s+"))

        val pendingAction = getPendingAction(chatId)
        if (pendingAction != null && !normalizedText.startsWith("/")) {
            val result = try {
                when (pendingAction) {
                    "TOPUP" -> Pair(bettingService.topUpBalance(chatId, username, text), true)
                    "WITHDRAW" -> Pair(bettingService.withdrawBalance(chatId, username, text), true)
                    else -> Pair("Unknown pending action.", true)
                }
            } catch (exception: Exception) {
                Pair(exception.message ?: "Something went wrong", false)
            }
            if (result.second) {
                clearPendingAction(chatId)
            }
            telegramApiClient.sendMessage(chatId, result.first, mainMenuKeyboard())
            return
        }

        val response = try {
            when {
                normalizedText == "/start" -> {
                    bettingService.getOrCreateUser(chatId, username)
                    welcomeMessage()
                }
                normalizedText == "/help" || normalizedText == "help" -> helpMessage()
                normalizedText == "/balance" || normalizedText == "balance" -> bettingService.buildBalanceMessage(chatId, username)
                normalizedText == "/matches" || normalizedText == "matches" -> {
                    if (footballDataService.isConfigured()) {
                        footballDataService.syncMatches()
                    }
                    sendMatches(chatId)
                    null
                }
                normalizedText.startsWith("/bet") -> {
                    if (parts.size < 4) {
                        "Usage: /bet <matchId> <HOME|DRAW|AWAY> <stake>"
                    } else {
                        bettingService.placeBet(chatId, username, parts[1].toLong(), parts[2], parts[3])
                    }
                }
                normalizedText == "/mybets" || normalizedText == "my bets" -> bettingService.buildMyBetsMessage(chatId, username)
                normalizedText == "add funds" -> {
                    savePendingAction(chatId, "TOPUP")
                    "Write the amount you want to add."
                }
                normalizedText == "withdraw" -> {
                    savePendingAction(chatId, "WITHDRAW")
                    "Write the amount you want to withdraw."
                }
                else -> helpMessage()
            }
        } catch (exception: Exception) {
            exception.message ?: "Something went wrong"
        }

        if (!response.isNullOrBlank()) {
            telegramApiClient.sendMessage(chatId, response, mainMenuKeyboard())
        }
    }

    fun handleCallback(callbackQuery: TelegramCallbackQuery) {
        val data = callbackQuery.data ?: return
        val chatId = callbackQuery.message?.chat?.id ?: return
        val messageId = callbackQuery.message.message_id
        val username = callbackQuery.from.username

        try {
            when {
                data == "menu:matches" -> {
                    if (footballDataService.isConfigured()) {
                        footballDataService.syncMatches()
                    }
                    editMatches(chatId, messageId)
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                }
                data == "menu:balance" -> {
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                    telegramApiClient.sendMessage(chatId, bettingService.buildBalanceMessage(chatId, username), mainMenuKeyboard())
                }
                data == "menu:bets" -> {
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                    telegramApiClient.sendMessage(chatId, bettingService.buildMyBetsMessage(chatId, username), mainMenuKeyboard())
                }
                data == "menu:add-funds" -> {
                    savePendingAction(chatId, "TOPUP")
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                    telegramApiClient.sendMessage(chatId, "Write the amount you want to add.", mainMenuKeyboard())
                }
                data == "menu:withdraw" -> {
                    savePendingAction(chatId, "WITHDRAW")
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                    telegramApiClient.sendMessage(chatId, "Write the amount you want to withdraw.", mainMenuKeyboard())
                }
                data.startsWith("match:") -> {
                    val matchId = data.substringAfter("match:").toLong()
                    editMatchDetails(chatId, messageId, matchId)
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                }
                data.startsWith("pick:") -> {
                    val parts = data.split(":")
                    editStakePicker(chatId, messageId, parts[1].toLong(), parts[2])
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                }
                data.startsWith("stake:") -> {
                    val parts = data.split(":")
                    val result = bettingService.placeBet(chatId, username, parts[1].toLong(), parts[2], parts[3])
                    telegramApiClient.answerCallbackQuery(callbackQuery.id, "Bet placed")
                    telegramApiClient.sendMessage(chatId, result, mainMenuKeyboard())
                }
                data == "back:matches" -> {
                    editMatches(chatId, messageId)
                    telegramApiClient.answerCallbackQuery(callbackQuery.id)
                }
            }
        } catch (exception: Exception) {
            telegramApiClient.answerCallbackQuery(callbackQuery.id, exception.message ?: "Something went wrong")
        }
    }

    private fun sendMatches(chatId: Long) {
        val matches = bettingService.listOpenMatches()
        telegramApiClient.sendMessage(chatId, buildMatchesMessage(matches), matchListKeyboard(matches))
    }

    private fun editMatches(chatId: Long, messageId: Long) {
        val matches = bettingService.listOpenMatches()
        telegramApiClient.editMessage(chatId, messageId, buildMatchesMessage(matches), matchListKeyboard(matches))
    }

    private fun editMatchDetails(chatId: Long, messageId: Long, matchId: Long) {
        val match = bettingService.getMatch(matchId)
        telegramApiClient.editMessage(chatId, messageId, buildMatchDetailsMessage(match), selectionKeyboard(match))
    }

    private fun editStakePicker(chatId: Long, messageId: Long, matchId: Long, selection: String) {
        val match = bettingService.getMatch(matchId)
        val label = when (selection) {
            "HOME" -> match.homeTeam
            "DRAW" -> "Draw"
            else -> match.awayTeam
        }
        telegramApiClient.editMessage(
            chatId,
            messageId,
            "${match.homeTeam} vs ${match.awayTeam}\nSelection: $label\nChoose stake:",
            stakeKeyboard(matchId, selection)
        )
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
            append("Tap one of the buttons below to choose a match.")
        }
    }

    private fun buildMatchDetailsMessage(match: MatchEvent): String = buildString {
        appendLine(match.leagueName)
        appendLine("${match.homeTeam} vs ${match.awayTeam}")
        appendLine(match.startTime)
        append("1 ${match.homeWinOdds} | X ${match.drawOdds} | 2 ${match.awayWinOdds}")
    }

    private fun mainMenuKeyboard(): TelegramReplyKeyboardMarkup =
        TelegramReplyKeyboardMarkup(
            keyboard = listOf(
                listOf(TelegramKeyboardButton("Matches"), TelegramKeyboardButton("Balance")),
                listOf(TelegramKeyboardButton("My Bets"), TelegramKeyboardButton("Help")),
                listOf(TelegramKeyboardButton("Add Funds"), TelegramKeyboardButton("Withdraw"))
            )
        )

    private fun matchListKeyboard(matches: List<MatchEvent>): TelegramInlineKeyboardMarkup =
        TelegramInlineKeyboardMarkup(
            inline_keyboard = matches.map { match ->
                listOf(
                    TelegramInlineKeyboardButton(
                        text = "${shortTeam(match.homeTeam)} vs ${shortTeam(match.awayTeam)}",
                        callback_data = "match:${match.id}"
                    )
                )
            } + listOf(
                listOf(
                    TelegramInlineKeyboardButton("Balance", "menu:balance"),
                    TelegramInlineKeyboardButton("My Bets", "menu:bets")
                ),
                listOf(
                    TelegramInlineKeyboardButton("Add Funds", "menu:add-funds"),
                    TelegramInlineKeyboardButton("Withdraw", "menu:withdraw")
                )
            )
        )

    private fun selectionKeyboard(match: MatchEvent): TelegramInlineKeyboardMarkup =
        TelegramInlineKeyboardMarkup(
            inline_keyboard = listOf(
                listOf(
                    TelegramInlineKeyboardButton("1 ${match.homeWinOdds}", "pick:${match.id}:HOME"),
                    TelegramInlineKeyboardButton("X ${match.drawOdds}", "pick:${match.id}:DRAW"),
                    TelegramInlineKeyboardButton("2 ${match.awayWinOdds}", "pick:${match.id}:AWAY")
                ),
                listOf(TelegramInlineKeyboardButton("Back to matches", "back:matches"))
            )
        )

    private fun stakeKeyboard(matchId: Long, selection: String): TelegramInlineKeyboardMarkup =
        TelegramInlineKeyboardMarkup(
            inline_keyboard = listOf(
                listOf(
                    TelegramInlineKeyboardButton("5", "stake:$matchId:$selection:5"),
                    TelegramInlineKeyboardButton("10", "stake:$matchId:$selection:10"),
                    TelegramInlineKeyboardButton("20", "stake:$matchId:$selection:20")
                ),
                listOf(
                    TelegramInlineKeyboardButton("50", "stake:$matchId:$selection:50"),
                    TelegramInlineKeyboardButton("100", "stake:$matchId:$selection:100")
                ),
                listOf(TelegramInlineKeyboardButton("Back to matches", "back:matches"))
            )
        )

    private fun shortTeam(value: String): String =
        value.replace(" FC", "")
            .replace(" AFC", "")
            .replace(" CF", "")
            .replace(" Calcio", "")
            .take(18)

    private fun helpMessage(): String = """
        Commands:
        /start
        /help
        /balance
        /matches
        /bet <matchId> <HOME|DRAW|AWAY> <stake>
        /mybets
        
        You can also use the menu buttons below the chat.
    """.trimIndent()

    private fun welcomeMessage(): String = """
        Welcome.
        
        This bot gives you a fake balance and lets you place simple football bets.
        Use the menu buttons below or type commands if you want.
    """.trimIndent()

    private fun getPendingAction(chatId: Long): String? =
        stateRepository.findById(pendingActionKey(chatId)).orElse(null)?.value

    private fun savePendingAction(chatId: Long, action: String) {
        stateRepository.save(BotState(pendingActionKey(chatId), action))
    }

    private fun clearPendingAction(chatId: Long) {
        stateRepository.deleteById(pendingActionKey(chatId))
    }

    private fun pendingActionKey(chatId: Long): String = "pending:$chatId"
}
