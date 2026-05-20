package com.theunit.tgbot.repository

import com.theunit.tgbot.domain.BotState
import org.springframework.data.jpa.repository.JpaRepository

interface BotStateRepository : JpaRepository<BotState, String>
