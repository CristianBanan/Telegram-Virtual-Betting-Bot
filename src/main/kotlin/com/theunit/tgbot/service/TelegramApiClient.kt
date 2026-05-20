package com.theunit.tgbot.service

import com.theunit.tgbot.config.TelegramBotProperties
import com.theunit.tgbot.telegram.TelegramResponse
import com.theunit.tgbot.telegram.TelegramUpdate
import org.springframework.stereotype.Service
import org.springframework.core.ParameterizedTypeReference
import org.springframework.util.StringUtils
import org.springframework.web.client.RestClient

@Service
class TelegramApiClient(
    private val telegramRestClient: RestClient,
    private val properties: TelegramBotProperties
) {

    fun isConfigured(): Boolean = StringUtils.hasText(properties.token)

    fun getUpdates(offset: Long): List<TelegramUpdate> {
        if (!isConfigured()) {
            return emptyList()
        }

        val response = telegramRestClient.get()
            .uri("/bot${properties.token}/getUpdates?timeout=25&offset=$offset")
            .retrieve()
            .body(object : ParameterizedTypeReference<TelegramResponse<List<TelegramUpdate>>>() {}) ?: return emptyList()

        return response.result
    }

    fun sendMessage(chatId: Long, text: String) {
        if (!isConfigured()) {
            return
        }

        telegramRestClient.post()
            .uri("/bot${properties.token}/sendMessage")
            .body(mapOf("chat_id" to chatId, "text" to text))
            .retrieve()
            .toBodilessEntity()
    }
}
