package com.theunit.tgbot.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("football-data")
data class FootballDataProperties(
    val baseUrl: String = "https://api.football-data.org/v4",
    val apiToken: String = "",
    val competitionCodes: List<String> = listOf("PL", "PD", "SA"),
    val daysBack: Long = 1,
    val daysAhead: Long = 10,
    val syncDelayMs: Long = 300000
)
