package com.theunit.tgbot.service

import com.theunit.tgbot.config.TelegramBotProperties
import com.theunit.tgbot.telegram.TelegramInlineKeyboardMarkup
import com.theunit.tgbot.telegram.TelegramResponse
import com.theunit.tgbot.telegram.TelegramUpdate
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service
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

    fun sendMessage(chatId: Long, text: String, replyMarkup: Any? = null) {
        if (!isConfigured()) {
            return
        }

        val body = linkedMapOf<String, Any>(
            "chat_id" to chatId,
            "text" to text
        )
        if (replyMarkup != null) {
            body["reply_markup"] = replyMarkup
        }

        telegramRestClient.post()
            .uri("/bot${properties.token}/sendMessage")
            .body(body)
            .retrieve()
            .toBodilessEntity()
    }

    fun editMessage(chatId: Long, messageId: Long, text: String, replyMarkup: TelegramInlineKeyboardMarkup? = null) {
        if (!isConfigured()) {
            return
        }

        val body = linkedMapOf<String, Any>(
            "chat_id" to chatId,
            "message_id" to messageId,
            "text" to text
        )
        if (replyMarkup != null) {
            body["reply_markup"] = replyMarkup
        }

        telegramRestClient.post()
            .uri("/bot${properties.token}/editMessageText")
            .body(body)
            .retrieve()
            .toBodilessEntity()
    }

    fun answerCallbackQuery(callbackQueryId: String, text: String? = null) {
        if (!isConfigured()) {
            return
        }

        val body = linkedMapOf<String, Any>("callback_query_id" to callbackQueryId)
        if (!text.isNullOrBlank()) {
            body["text"] = text
        }

        telegramRestClient.post()
            .uri("/bot${properties.token}/answerCallbackQuery")
            .body(body)
            .retrieve()
            .toBodilessEntity()
    }
}
