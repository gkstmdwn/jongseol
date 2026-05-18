package com.example.privacygalleryscanner.core

import kotlinx.serialization.json.Json

object JsonProvider {
    val json: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
}
