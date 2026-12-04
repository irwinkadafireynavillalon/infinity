package com.kdf.studio.data

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.websocket.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KdfNetworkClient @Inject constructor() {
    val client = HttpClient(CIO) {
        install(WebSockets)
    }
}
