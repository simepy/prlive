package fr.prlive.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import fr.prlive.shared.model.City
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.back
import fr.prlive.ui.resources.settings
import fr.prlive.ui.resources.settings_about
import fr.prlive.ui.resources.settings_city
import fr.prlive.ui.resources.settings_data_licence
import fr.prlive.ui.resources.settings_data_licence_notice
import fr.prlive.ui.resources.settings_data_source
import fr.prlive.ui.resources.settings_server
import fr.prlive.ui.resources.settings_source_code
import fr.prlive.ui.resources.settings_unofficial
import fr.prlive.ui.theme.AppIcons
import org.jetbrains.compose.resources.stringResource

private const val REPO_URL = "https://github.com/simepy/prlive"

@Composable
fun SettingsScreen(
    city: City,
    isCustomServer: Boolean,
    onOpenCity: () -> Unit,
    onOpenServer: () -> Unit,
    onBack: () -> Unit,
) {
    SettingsScaffold(title = stringResource(Res.string.settings), onBack = onBack) {
        item(key = "city") {
            PageLink(stringResource(Res.string.settings_city), stringResource(city.nameRes), onOpenCity)
        }
        item(key = "server") {
            PageLink(stringResource(Res.string.settings_server), stringResource(serverLabel(isCustomServer)), onOpenServer)
        }
        item(key = "about_header") { SectionTitle(stringResource(Res.string.settings_about)) }
        item(key = "data_source") {
            InfoRow(stringResource(Res.string.settings_data_source), city.dataSource, city.licence?.datasetUrl)
        }
        city.licence?.let { licence ->
            item(key = "data_licence") {
                InfoRow(
                    stringResource(Res.string.settings_data_licence),
                    stringResource(Res.string.settings_data_licence_notice, licence.dataset, licence.name),
                    licence.url,
                )
            }
        }
        item(key = "source_code") {
            InfoRow(stringResource(Res.string.settings_source_code), REPO_URL.removePrefix("https://"), REPO_URL)
        }
        item(key = "unofficial") {
            Text(
                stringResource(Res.string.settings_unofficial),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

/** A settings page titled [title], with a back arrow and system back calling [onBack], listing [content]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScaffold(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = onBack,
    )
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
            content = content,
        )
    }
}

/** A row titled [title] showing [value], opening another settings page on click. */
@Composable
private fun PageLink(title: String, value: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value) },
        trailingContent = { Icon(AppIcons.ChevronRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/** A row titled [title] showing [value], opening the web page at [url] on click when there is one. */
@Composable
private fun InfoRow(title: String, value: String, url: String?) {
    val uriHandler = LocalUriHandler.current
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value) },
        trailingContent = url?.let { { Icon(AppIcons.OpenInNew, contentDescription = null) } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (url != null) Modifier.clickable { uriHandler.openUri(url) } else Modifier,
    )
}

/** Explanation shown under a settings page's title. */
@Composable
internal fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
    )
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}
