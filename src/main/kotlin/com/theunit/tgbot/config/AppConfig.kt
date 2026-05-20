package com.theunit.tgbot.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

@Configuration
@EnableConfigurationProperties(TelegramBotProperties::class, FootballDataProperties::class)
class AppConfig {

    @Bean
    fun telegramRestClient(): RestClient = RestClient.builder()
        .baseUrl("https://api.telegram.org")
        .build()

    @Bean
    fun footballDataRestClient(properties: FootballDataProperties): RestClient = RestClient.builder()
        .baseUrl(properties.baseUrl)
        .build()
}
