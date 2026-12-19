package io.github.arseniishub.kanjidojo.core

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import org.koin.core.module.Module

interface NetworkClients {

    val unauthenticatedClient: HttpClient

}

fun Module.addNetworkClientsDefinitions() {

    factory<HttpClientEngineFactory<*>> { CIO }

    single<NetworkClients> {
        DefaultNetworkClients(
            engineFactory = get()
        )
    }

}

class DefaultNetworkClients(
    engineFactory: HttpClientEngineFactory<*>
) : NetworkClients {

    override val unauthenticatedClient: HttpClient = HttpClient(engineFactory) {
        applyCommonTimeouts()
    }

    // Connect/socket timeouts only; requestTimeout must stay unlimited because sync streams large payloads.
    private fun HttpClientConfig<*>.applyCommonTimeouts() {
        install(HttpTimeout) {
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 30_000
        }
    }

}