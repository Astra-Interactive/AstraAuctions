package ru.astrainteractive.astramarket.core.settings.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class ItemsAdderId(
    @SerialName("value")
    val value: String
)
