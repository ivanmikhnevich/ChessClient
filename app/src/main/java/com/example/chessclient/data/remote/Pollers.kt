package com.example.chessclient.data.remote

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameEventsPoller @Inject constructor(
    private val gameApi: GameApi,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    val connectionLost = MutableStateFlow(false)

    fun start(
        gameId: String,
        initialVersion: Long,
        onEvents: suspend (com.example.chessclient.data.remote.dto.EventsResponse) -> Unit,
        onResyncNeeded: suspend (String) -> Unit
    ) {
        stop()
        job = scope.launch {
            var version = initialVersion
            var fails = 0
            while (isActive) {
                try {
                    val resp = gameApi.events(gameId, version)
                    when {
                        resp.code() == 204 -> { fails = 0; connectionLost.value = false }
                        resp.isSuccessful && resp.body() != null -> {
                            fails = 0
                            connectionLost.value = false
                            val body = resp.body()!!
                            version = body.version
                            onEvents(body)
                        }
                        else -> throw HttpException(resp)
                    }
                } catch (e: CancellationException) { throw e
                } catch (_: IOException) {
                    fails++
                    connectionLost.value = true
                    delay((1L shl minOf(fails - 1, 4)) * 1000) // 1..16 c
                    onResyncNeeded(gameId)
                } catch (e: HttpException) {
                    if (e.code() == 404 || e.code() == 403) { stop(); return@launch }
                    fails++
                    connectionLost.value = true
                    delay((1L shl minOf(fails - 1, 4)) * 1000)
                    onResyncNeeded(gameId)
                } catch (_: Throwable) { delay(2000) }
            }
        }
    }

    fun stop() { job?.cancel(); job = null; connectionLost.value = false }
}