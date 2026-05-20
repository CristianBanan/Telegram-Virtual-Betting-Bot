package com.theunit.tgbot.repository

import com.theunit.tgbot.domain.TelegramUser
import org.springframework.data.jpa.repository.JpaRepository

interface TelegramUserRepository : JpaRepository<TelegramUser, Long> {
    fun findByTelegramId(telegramId: Long): TelegramUser?
}
