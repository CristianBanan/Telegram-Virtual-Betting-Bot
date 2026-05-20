package com.theunit.tgbot.telegram

data class TelegramResponse<T>(
    val ok: Boolean,
    val result: T
)

data class TelegramUpdate(
    val update_id: Long,
    val message: TelegramMessage? = null
)

data class TelegramMessage(
    val message_id: Long,
    val text: String? = null,
    val chat: TelegramChat,
    val from: TelegramUserPayload? = null
)

data class TelegramChat(
    val id: Long
)

data class TelegramUserPayload(
    val id: Long,
    val username: String? = null
)
