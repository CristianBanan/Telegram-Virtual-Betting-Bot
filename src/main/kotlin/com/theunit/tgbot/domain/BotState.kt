package com.theunit.tgbot.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "bot_state")
class BotState(
    @Id
    @Column(name = "state_key", nullable = false, length = 100)
    var key: String = "",

    @Column(name = "state_value", nullable = false, length = 255)
    var value: String = ""
)
