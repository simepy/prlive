package fr.prlive.android.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import fr.prlive.android.MainActivity
import fr.prlive.android.PRLiveApplication
import fr.prlive.android.R
import fr.prlive.android.prLiveApp
import fr.prlive.shared.data.latest
import fr.prlive.shared.data.widgetParks
import fr.prlive.shared.model.AvailabilityLevel
import fr.prlive.shared.model.ParkRelay
import fr.prlive.ui.list.formatTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Home-screen widget: the first favorite (or closest) P+R when small, a list of P+R when larger. */
class PRWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(TINY, STRIP, WIDE_STRIP, SMALL, MEDIUM, LARGE))

    override val previewSizeMode = SizeMode.Responsive(setOf(TINY, STRIP, MEDIUM))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.prLiveApp
        val initial = withContext(Dispatchers.IO) { load(app, allowNetwork = true) }
        provideContent {
            // Re-reads stored data whenever the app writes it.
            val changes by app.localStore.changes.collectAsState()
            var content by remember { mutableStateOf(initial) }
            LaunchedEffect(changes) {
                if (changes > initial.changes) content = withContext(Dispatchers.IO) { load(app, allowNetwork = false) }
            }
            GlanceTheme { WidgetBody(content.parks, content.favorites, content.updatedAt) }
        }
    }

    private suspend fun load(app: PRLiveApplication, allowNetwork: Boolean): WidgetContent {
        val local = app.localStore
        val changes = local.changes.value
        val city = local.reloadCity()
        val snapshot = city?.let { if (allowNetwork) app.repository.latest(it, maxAgeMs = MAX_AGE_MS) else app.repository.cached(it) }
        val favorites = local.favorites.value
        return WidgetContent(
            parks = widgetParks(snapshot?.parks.orEmpty(), favorites, local.lastLocation, limit = MAX_ITEMS),
            favorites = favorites,
            updatedAt = snapshot?.fetchedAtEpochMs?.let(::formatTime),
            changes = changes,
        )
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent {
            GlanceTheme { WidgetBody(PREVIEW_PARKS, favorites = setOf("1"), updatedAt = "08:15") }
        }
    }

    companion object {
        private const val MAX_AGE_MS = 60_000L
        private const val MAX_ITEMS = 8

        private val PREVIEW_PARKS = listOf(
            ParkRelay("1", "Vaise 1", latitude = 0.0, longitude = 0.0, available = 360, totalPlaces = 507),
            ParkRelay("2", "Vaulx en Velin La Soie", latitude = 0.0, longitude = 0.0, available = 42, totalPlaces = 470),
            ParkRelay("3", "Saint-Priest Bel Air", latitude = 0.0, longitude = 0.0, available = 0, totalPlaces = 123),
        )
    }
}

private data class WidgetContent(
    val parks: List<ParkRelay>,
    val favorites: Set<String>,
    val updatedAt: String?,
    /** Value of [fr.prlive.shared.storage.LocalStore.changes] when loaded. */
    val changes: Int,
)

/** 1x1 cell: count and name only. */
private val TINY = DpSize(48.dp, 48.dp)

/** One row, 2 cells or more: count, name and time. */
private val STRIP = DpSize(110.dp, 48.dp)

/** One row, 3 cells or more: adds the refresh button. */
private val WIDE_STRIP = DpSize(180.dp, 48.dp)

/** Two rows or more, narrow: header and one P+R. */
private val SMALL = DpSize(110.dp, 110.dp)

/** Two rows or more, wide: header and a list. */
private val MEDIUM = DpSize(200.dp, 110.dp)
private val LARGE = DpSize(250.dp, 250.dp)

@Composable
private fun WidgetBody(parks: List<ParkRelay>, favorites: Set<String>, updatedAt: String?) {
    val size = LocalSize.current
    val singleRow = size.height < SMALL.height
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(20.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(if (singleRow) 8.dp else 12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = if (singleRow) Alignment.CenterVertically else Alignment.Top,
    ) {
        val park = parks.firstOrNull()
        when {
            park == null -> {
                if (!singleRow) {
                    Header(updatedAt)
                    Spacer(GlanceModifier.height(6.dp))
                }
                EmptyMessage()
            }
            size.width < STRIP.width -> TinyPark(park)
            singleRow -> StripPark(park, updatedAt, showsRefresh = size.width >= WIDE_STRIP.width)
            size.width < MEDIUM.width -> {
                Header(updatedAt)
                Spacer(GlanceModifier.height(6.dp))
                CompactPark(park)
            }
            else -> {
                Header(updatedAt)
                Spacer(GlanceModifier.height(6.dp))
                LazyColumn {
                    items(parks, itemId = { it.id.hashCode().toLong() }) { ParkLine(it, it.id in favorites) }
                }
            }
        }
    }
}

@Composable
private fun EmptyMessage() {
    Text(
        text = LocalContext.current.getString(R.string.widget_empty),
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
        maxLines = 3,
    )
}

@Composable
private fun TinyPark(park: ParkRelay) {
    Column(modifier = GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = countText(park),
            style = TextStyle(color = levelColor(park.level), fontWeight = FontWeight.Bold, fontSize = 24.sp),
            maxLines = 1,
        )
        Text(
            text = park.name,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 11.sp, textAlign = TextAlign.Center),
            maxLines = 2,
        )
    }
}

@Composable
private fun StripPark(park: ParkRelay, updatedAt: String?, showsRefresh: Boolean) {
    val context = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = countText(park),
            style = TextStyle(color = levelColor(park.level), fontWeight = FontWeight.Bold, fontSize = 26.sp),
            maxLines = 1,
        )
        Spacer(GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = park.name,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 13.sp),
                maxLines = 1,
            )
            val status = park.available.let { if (park.isClosed || it == null || it <= 0) availabilityLabel(context, park) else null }
            val details = listOfNotNull(status, updatedAt).joinToString(" · ")
            if (details.isNotEmpty()) {
                Text(
                    text = details,
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                    maxLines = 1,
                )
            }
        }
        if (showsRefresh) RefreshButton()
    }
}

@Composable
private fun Header(updatedAt: String?) {
    val context = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = context.getString(R.string.app_name),
            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        if (updatedAt != null) {
            Text(
                text = updatedAt,
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(4.dp))
        }
        RefreshButton()
    }
}

@Composable
private fun RefreshButton() {
    Image(
        provider = ImageProvider(R.drawable.ic_widget_refresh),
        contentDescription = LocalContext.current.getString(R.string.widget_refresh),
        colorFilter = androidx.glance.ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
        modifier = GlanceModifier.size(28.dp).padding(4.dp).clickable(actionRunCallback<RefreshAction>()),
    )
}

@Composable
private fun CompactPark(park: ParkRelay) {
    val context = LocalContext.current
    Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
        Text(
            text = countText(park),
            style = TextStyle(color = levelColor(park.level), fontWeight = FontWeight.Bold, fontSize = 34.sp),
            maxLines = 1,
        )
        Text(
            text = availabilityLabel(context, park),
            style = TextStyle(color = levelColor(park.level), fontSize = 12.sp),
            maxLines = 1,
        )
        Text(
            text = park.name,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 14.sp),
            maxLines = 2,
        )
    }
}

@Composable
private fun ParkLine(park: ParkRelay, isFavorite: Boolean) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier.size(10.dp).cornerRadius(5.dp).background(levelColor(park.level)),
            content = {},
        )
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = park.name,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        if (isFavorite) {
            Text(text = "★", style = TextStyle(color = FavoriteColor, fontSize = 12.sp))
        }
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = if (park.isClosed) {
                context.getString(R.string.widget_closed)
            } else {
                park.available?.let { if (it <= 0) context.getString(R.string.widget_full) else countText(park) } ?: "–"
            },
            style = TextStyle(color = levelColor(park.level), fontWeight = FontWeight.Bold, fontSize = 15.sp),
            maxLines = 1,
        )
    }
}

private fun countText(park: ParkRelay): String =
    park.available?.takeUnless { park.isClosed }?.let { if (park.isEstimate) "≈$it" else "$it" } ?: "–"

private fun availabilityLabel(context: Context, park: ParkRelay): String {
    if (park.isClosed) return context.getString(R.string.widget_closed)
    val available = park.available ?: return context.getString(R.string.widget_no_realtime)
    return if (available <= 0) {
        context.getString(R.string.widget_full)
    } else {
        context.resources.getQuantityString(R.plurals.widget_free, available, available).let { if (park.isEstimate) "≈$it" else it }
    }
}

private val FavoriteColor = ColorProvider(day = Color(0xFFF2A600), night = Color(0xFFFDD663))

private fun levelColor(level: AvailabilityLevel): ColorProvider = when (level) {
    AvailabilityLevel.High -> ColorProvider(day = Color(0xFF1E8E3E), night = Color(0xFF81C995))
    AvailabilityLevel.Medium -> ColorProvider(day = Color(0xFFB06000), night = Color(0xFFFDD663))
    AvailabilityLevel.Low -> ColorProvider(day = Color(0xFFD84315), night = Color(0xFFFFAB91))
    AvailabilityLevel.Full, AvailabilityLevel.Closed -> ColorProvider(day = Color(0xFFC5221F), night = Color(0xFFF28B82))
    AvailabilityLevel.Unknown -> ColorProvider(day = Color(0xFF6B7280), night = Color(0xFF9AA0A6))
}
