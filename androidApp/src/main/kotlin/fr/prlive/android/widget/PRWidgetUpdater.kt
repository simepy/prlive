package fr.prlive.android.widget

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Build
import androidx.collection.intSetOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Triggers widget redraws from the app. */
object PRWidgetUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch { updateAllNow(appContext) }
    }

    suspend fun updateAllNow(context: Context) {
        val ids = GlanceAppWidgetManager(context).getGlanceIds(PRWidget::class.java)
        if (ids.isNotEmpty()) PRWidget().updateAll(context)
    }

    /** Publishes generated previews for the widget picker (Android 15+). */
    fun publishPreviews(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                GlanceAppWidgetManager(appContext).setWidgetPreviews(
                    PRWidgetReceiver::class,
                    intSetOf(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN),
                )
            }
        }
    }
}
