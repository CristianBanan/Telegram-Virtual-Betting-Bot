package com.theunit.tgbot.service

import com.theunit.tgbot.config.TelegramBotProperties
import com.theunit.tgbot.domain.BotState
import com.theunit.tgbot.repository.BotStateRepository
import jakarta.annotation.PostConstruct
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service

@Service
class BotPollingService(
    private val stateRepository: BotStateRepository,
    private val telegramApiClient: TelegramApiClient,
    private val commandService: BotCommandService,
    private val footballDataService: FootballDataService,
    private val telegramBotProperties: TelegramBotProperties
) {

    @PostConstruct
    fun init() {
        footballDataService.syncMatches()
    }

    @Scheduled(fixedDelayString = "\${telegram.bot.poll-delay-ms:3000}")
    fun poll() {
        if (!telegramApiClient.isConfigured()) {
            return
        }

        val lastUpdateId = stateRepository.findById(LAST_UPDATE_KEY).orElse(BotState(LAST_UPDATE_KEY, "0")).value.toLong()
        val updates = telegramApiClient.getUpdates(lastUpdateId + 1).sortedBy { it.update_id }
        var latest = lastUpdateId

        updates.forEach { update ->
            update.message?.let(commandService::handleMessage)
            update.callback_query?.let(commandService::handleCallback)
            latest = maxOf(latest, update.update_id)
        }

        if (latest > lastUpdateId) {
            stateRepository.save(BotState(LAST_UPDATE_KEY, latest.toString()))
        }
    }

    @Scheduled(fixedDelayString = "\${football-data.sync-delay-ms:300000}")
    fun syncMatches() {
        if (telegramBotProperties.token.isBlank()) {
            return
        }
        footballDataService.syncMatches()
    }

    companion object {
        private const val LAST_UPDATE_KEY = "last_update_id"
    }
}
