package com.theunit.tgbot.telegram

data class TelegramResponse<T>(
    val ok: Boolean,
    val result: T
)

data class TelegramUpdate(
    val update_id: Long,
    val message: TelegramMessage? = null,
    val callback_query: TelegramCallbackQuery? = null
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

data class TelegramCallbackQuery(
    val id: String,
    val from: TelegramUserPayload,
    val data: String? = null,
    val message: TelegramMessage? = null
)

data class TelegramReplyKeyboardMarkup(
    val keyboard: List<List<TelegramKeyboardButton>>,
    val resize_keyboard: Boolean = true
)

data class TelegramKeyboardButton(
    val text: String
)

data class TelegramInlineKeyboardMarkup(
    val inline_keyboard: List<List<TelegramInlineKeyboardButton>>
)

data class TelegramInlineKeyboardButton(
    val text: String,
    val callback_data: String
)
