package com.fivestar.cryptostockanalyzer.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fivestar.cryptostockanalyzer.MainActivity
import com.fivestar.cryptostockanalyzer.R
import com.fivestar.cryptostockanalyzer.data.repository.AssetAlert
import com.fivestar.cryptostockanalyzer.data.repository.FinancialDataRepository
import com.fivestar.cryptostockanalyzer.utils.Resource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class MarketRefreshWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParameters: WorkerParameters,
    private val repository: FinancialDataRepository
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        return when (val result = repository.refreshFinancialData()) {
            is Resource.Success -> {
                dispatchAlerts(result.data.alerts)
                Result.success()
            }

            is Resource.Error -> Result.retry()
            Resource.Loading -> Result.success()
        }
    }

    private fun dispatchAlerts(alerts: List<AssetAlert>) {
        if (alerts.isEmpty()) return

        val notificationManager = NotificationManagerCompat.from(appContext)
        alerts.forEachIndexed { index, alert ->
            val contentText =
                "${alert.asset.symbol} moved ${formatChange(alert.changeMagnitude)} in 24h"

            val pendingIntent = TaskStackBuilder.create(appContext).run {
                addNextIntentWithParentStack(Intent(appContext, MainActivity::class.java))
                getPendingIntent(index, PendingIntent.FLAG_IMMUTABLE)
            }

            val notification = NotificationCompat.Builder(appContext, ALERT_CHANNEL_ID)
                .setContentTitle("Market Alert: ${alert.asset.name}")
                .setContentText(contentText)
                .setSmallIcon(R.drawable.ic_trending_up)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(ALERT_NOTIFICATION_ID_BASE + index, notification)
        }
    }

    companion object {
        const val ALERT_CHANNEL_ID = "market_alerts_channel"
        private const val ALERT_NOTIFICATION_ID_BASE = 1_000

        private fun formatChange(value: Double): String {
            val sign = if (value >= 0) "+" else ""
            return "$sign${String.format("%.2f", value)}%"
        }
    }
}
