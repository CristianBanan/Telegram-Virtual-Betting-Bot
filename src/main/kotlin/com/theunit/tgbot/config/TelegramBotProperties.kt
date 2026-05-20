package com.theunit.tgbot.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.math.BigDecimal

@ConfigurationProperties("telegram.bot")
data class TelegramBotProperties(
    val token: String = "",
    val username: String = "footballvirtualbet_bot",
    val startingBalance: BigDecimal = BigDecimal("250.00"),
    val pollDelayMs: Long = 3000
)
