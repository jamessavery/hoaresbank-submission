package com.quilter.bookapplication.data.service

import kotlinx.serialization.json.Json

object NetworkConfig {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
}
