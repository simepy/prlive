package fr.prlive.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.prlive.shared.util.matchesSearch
import fr.prlive.ui.NoMatchText
import fr.prlive.ui.SearchField
import fr.prlive.ui.platform.MapApp
import fr.prlive.ui.platform.MapsLauncher
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.allow
import fr.prlive.ui.resources.app_name
import fr.prlive.ui.resources.app_subtitle
import fr.prlive.ui.resources.data_source
import fr.prlive.ui.resources.error_limit_no_data
import fr.prlive.ui.resources.error_limit_stale
import fr.prlive.ui.resources.error_no_data
import fr.prlive.ui.resources.error_stale
import fr.prlive.ui.resources.lines_source_osm
import fr.prlive.ui.resources.loading
import fr.prlive.ui.resources.location_denied
import fr.prlive.ui.resources.location_prompt_body
import fr.prlive.ui.resources.location_prompt_title
import fr.prlive.ui.resources.location_unavailable
import fr.prlive.ui.resources.no_park_found
import fr.prlive.ui.resources.not_now
import fr.prlive.ui.resources.refresh
import fr.prlive.ui.resources.retry
import fr.prlive.ui.resources.search_park
import fr.prlive.ui.resources.section_all
import fr.prlive.ui.resources.section_favorites
import fr.prlive.ui.resources.section_nearby
import fr.prlive.ui.resources.settings
import fr.prlive.ui.resources.sort_by_distance
import fr.prlive.ui.resources.updated_at
import fr.prlive.ui.resources.updated_at_estimates
import fr.prlive.ui.settings.nameRes
import fr.prlive.ui.theme.AppIcons
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParkListScreen(viewModel: ParkListViewModel, maps: MapsLauncher, onOpenSettings: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val mapApps = remember(maps) { maps.availableApps() }
    val snackbar = remember { SnackbarHostState() }
    var query by rememberSaveable(state.city) { mutableStateOf("") }

    LifecycleStartEffect(viewModel) {
        viewModel.onStart()
        onStopOrDispose { viewModel.onStop() }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val text = when (message) {
                UserMessage.LocationDenied -> getString(Res.string.location_denied)
                UserMessage.LocationUnavailable -> getString(Res.string.location_unavailable)
            }
            snackbar.showSnackbar(text)
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { TitleBlock(state) },
                actions = {
                    IconButton(onClick = viewModel::requestLocation) {
                        Icon(
                            imageVector = if (state.hasLocation) AppIcons.MyLocation else AppIcons.LocationSearching,
                            contentDescription = stringResource(Res.string.sort_by_distance),
                            tint = if (state.hasLocation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(AppIcons.Refresh, contentDescription = stringResource(Res.string.refresh))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(AppIcons.Settings, contentDescription = stringResource(Res.string.settings))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val hasData = state.favorites.isNotEmpty() || state.others.isNotEmpty()
        PullToRefreshBox(
            isRefreshing = state.isUserRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
        ) {
            when {
                !hasData && state.isLoading -> LoadingState()
                !hasData -> ErrorState(state.sourceLimitReached, onRetry = viewModel::refresh)
                else -> ParkList(
                    state = state,
                    query = query,
                    onQueryChange = { query = it },
                    mapApps = mapApps,
                    bottomPadding = padding.calculateBottomPadding(),
                    onToggleFavorite = viewModel::toggleFavorite,
                    onDirections = { app, park -> maps.openDirections(app, park) },
                    onAllowLocation = viewModel::requestLocation,
                    onDismissLocation = viewModel::dismissLocationPrompt,
                )
            }
        }
    }
}

@Composable
private fun TitleBlock(state: ParkListState) {
    Column {
        val title = state.city?.let { stringResource(it.nameRes) } ?: stringResource(Res.string.app_name)
        Text(title, fontWeight = FontWeight.Bold, maxLines = 1)
        val updatedAt = state.lastUpdateMs?.let(::formatTime)
        val (subtitle, isError) = when {
            updatedAt == null -> stringResource(Res.string.app_subtitle) to false
            state.sourceLimitReached -> stringResource(Res.string.error_limit_stale, updatedAt) to true
            state.refreshFailed -> stringResource(Res.string.error_stale, updatedAt) to true
            (state.favorites + state.others).any { it.park.isEstimate } -> stringResource(Res.string.updated_at_estimates, updatedAt) to false
            else -> stringResource(Res.string.updated_at, updatedAt) to false
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = if (isError) TextOverflow.MiddleEllipsis else TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ParkList(
    state: ParkListState,
    query: String,
    onQueryChange: (String) -> Unit,
    mapApps: List<MapApp>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onToggleFavorite: (String) -> Unit,
    onDirections: (MapApp, fr.prlive.shared.model.ParkRelay) -> Unit,
    onAllowLocation: () -> Unit,
    onDismissLocation: () -> Unit,
) {
    val listState = rememberLazyListState()
    val ordering = state.favorites.map { it.park.id } to state.hasLocation
    var previousOrdering by remember { mutableStateOf(ordering) }
    LaunchedEffect(ordering) {
        if (ordering != previousOrdering) {
            previousOrdering = ordering
            listState.animateScrollToItem(0)
        }
    }

    val matches = { items: List<ParkItem> -> items.filter { matchesSearch(query, it.park.name, it.park.city) } }
    val favorites = remember(state.favorites, query) { matches(state.favorites) }
    val others = remember(state.others, query) { matches(state.others) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "search") {
            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(Res.string.search_park),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (state.showLocationPrompt) {
            item(key = "location_prompt") {
                LocationPrompt(onAllowLocation, onDismissLocation, Modifier.animateItem())
            }
        }
        if (favorites.isEmpty() && others.isEmpty()) {
            item(key = "no_park") { NoMatchText(stringResource(Res.string.no_park_found, query.trim()), Modifier.animateItem()) }
        }
        if (favorites.isNotEmpty()) {
            item(key = "header_favorites") { SectionHeader(stringResource(Res.string.section_favorites), Modifier.animateItem()) }
            items(favorites, key = { it.park.id }) { item ->
                ParkRow(
                    item = item,
                    mapApps = mapApps,
                    onToggleFavorite = { onToggleFavorite(item.park.id) },
                    onDirections = { app -> onDirections(app, item.park) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
        if (others.isNotEmpty()) {
            item(key = "header_others") {
                val title = if (state.hasLocation) Res.string.section_nearby else Res.string.section_all
                SectionHeader(stringResource(title), Modifier.animateItem())
            }
            items(others, key = { it.park.id }) { item ->
                ParkRow(
                    item = item,
                    mapApps = mapApps,
                    onToggleFavorite = { onToggleFavorite(item.park.id) },
                    onDirections = { app -> onDirections(app, item.park) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
        item(key = "footer") {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                SupportButton()
                Text(
                    text = stringResource(Res.string.data_source, state.city?.dataSource.orEmpty()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                val osmLines = (state.favorites + state.others).any { it.park.lines.isNotEmpty() }
                if (osmLines) {
                    Text(
                        text = stringResource(Res.string.lines_source_osm),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun LocationPrompt(onAllow: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(Res.string.location_prompt_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(Res.string.location_prompt_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.not_now)) }
                Spacer(Modifier.size(8.dp))
                Button(onClick = onAllow) { Text(stringResource(Res.string.allow)) }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ErrorState(sourceLimitReached: Boolean, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                AppIcons.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(if (sourceLimitReached) Res.string.error_limit_no_data else Res.string.error_no_data),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onRetry) { Text(stringResource(Res.string.retry)) }
        }
    }
}
