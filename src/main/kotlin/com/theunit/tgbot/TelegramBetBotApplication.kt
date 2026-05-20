package com.theunit.tgbot

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@EnableScheduling
@SpringBootApplication
class TelegramBetBotApplication

fun main(args: Array<String>) {
    runApplication<TelegramBetBotApplication>(*args)
}
