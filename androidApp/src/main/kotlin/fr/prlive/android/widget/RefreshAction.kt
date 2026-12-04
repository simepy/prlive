package fr.prlive.android.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import fr.prlive.android.prLiveApp
import fr.prlive.shared.util.catchingNonCancellation

/** Refresh button of the widget: fetches fresh data, then redraws. */
class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.prLiveApp.let { app -> app.localStore.reloadCity()?.let { city -> catchingNonCancellation { app.repository.refresh(city) } } }
        PRWidget().update(context, glanceId)
    }
}
