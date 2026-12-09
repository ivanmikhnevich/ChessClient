package com.example.chessclient.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.example.chessclient.data.repository.ChatRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class SendMessageWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val chatRepository: ChatRepository
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val pending = chatRepository.pendingMessages()
        if (pending.isEmpty()) return Result.success()
        for (m in pending) {
            val r = chatRepository.trySend(m.localId, m.chatId, m.clientMessageId, m.text, m.attachmentId)
            if (r is com.example.chessclient.data.remote.ApiResult.Failure && r.error.isRetryable()) {
                return if (runAttemptCount < 5) Result.retry()
                else Result.failure()
            }
        }
        return Result.success()
    }

    companion object {
        fun enqueue(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniqueWork(
                "send_pending_messages",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<SendMessageWorker>()
                    .setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                    )
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                    .build()
            )
        }
    }
}