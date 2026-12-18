package com.fabian.mifz150

import android.app.Application
import com.fabian.mifz150.notifications.NotificationHelper
import com.fabian.mifz150.widget.MiFzWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class MiFzApp : Application() {
    lateinit var container: AppContainer
        private set

    /** Vive lo mismo que el proceso; solo para trabajo de fondo liviano. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        container.reminderScheduler.scheduleDaily()
        keepWidgetFresh()
        appScope.launch { runCatching { container.attachments.deleteOrphans() } }
    }

    /** Cuando cambian los avisos o el kilometraje, el widget se repinta (sin martillar en ráfagas). */
    @OptIn(FlowPreview::class)
    private fun keepWidgetFresh() {
        appScope.launch {
            combine(container.maintenance.reminders, container.odometer.estimate) { reminders, estimate ->
                reminders to estimate
            }
                .distinctUntilChanged()
                .drop(1)
                .debounce(WIDGET_DEBOUNCE_MS)
                .collect { runCatching { MiFzWidget.refresh(this@MiFzApp) } }
        }
    }

    private companion object {
        const val WIDGET_DEBOUNCE_MS = 1_000L
    }
}
