package com.scttech.android.kotlin.openmartialarts.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.ClassTime
import com.scttech.android.kotlin.openmartialarts.model.Location
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

/** Which location this person trains at, and how to change it. */
class HomeSchool(val name: String?, val set: (String?) -> Unit)

/**
 * Goes straight to a schedule when there's nothing to choose: a school with one location, or a person
 * who has said which is theirs. The others are a button away.
 */
@Composable
fun LocationList(locations: List<Location>, schoolName: String, home: HomeSchool, onOpen: (Location) -> Unit) {
    val only = locations.singleOrNull()
    val mine = locations.find { it.name == home.name }
    var showAll by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showAll && mine != null) { showAll = false }
    when {
        only != null -> LocationDetails(only, schoolName, home = null)
        mine != null && !showAll -> LocationDetails(mine, schoolName, home) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(mine.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { showAll = true }) { Text(stringResource(R.string.all_locations)) }
            }
        }

        else -> AllLocations(locations, home.name, onOpen)
    }
}

@Composable
private fun AllLocations(locations: List<Location>, home: String?, onOpen: (Location) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(locations, key = { it.name }) { location ->
            ListItem(
                onClick = { onOpen(location) },
                supportingContent = { Text(location.address) },
                trailingContent = { if (location.name == home) Text(stringResource(R.string.my_school)) },
            ) {
                Text(location.name)
            }
            HorizontalDivider()
        }
    }
}

/** [home] is null when there's only one location, so nothing to mark. */
@Composable
fun LocationScreen(location: Location, schoolName: String, home: HomeSchool?, onBack: () -> Unit) {
    Scaffold(topBar = { BackTopBar(location.name, onBack) }) { padding ->
        Column(Modifier.padding(padding)) { LocationDetails(location, schoolName, home) }
    }
}

@Composable
private fun LocationDetails(
    location: Location,
    schoolName: String,
    home: HomeSchool?,
    header: @Composable () -> Unit = {},
) {
    var program by rememberSaveable(location.name) { mutableStateOf<String?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        header()
        ContactLink(location.address) { "geo:0,0?q=" + Uri.encode(it) }
        ContactLink(location.phone) { "tel:" + Uri.encode(it) }
        home?.let { HomeChip(location.name, it) }
        ProgramFilter(location.programs, program) { program = it }
        Schedule(location, program, schoolName)
    }
}

@Composable
private fun HomeChip(location: String, home: HomeSchool) {
    val isHome = home.name == location
    FilterChip(
        selected = isHome,
        onClick = { home.set(if (isHome) null else location) },
        label = { Text(stringResource(R.string.my_school)) },
    )
}

/** Opens the address in a maps app, or the number in the dialer. */
@Composable
private fun ContactLink(text: String, link: (String) -> String) {
    if (text.isEmpty()) return
    val handler = LocalUriHandler.current
    TextButton(
        onClick = {
            try {
                handler.openUri(link(text))
            } catch (_: IllegalArgumentException) {
                // No app can open it; the text is still there to read.
            }
        },
    ) {
        Text(text)
    }
}

@Composable
private fun ProgramFilter(programs: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    if (programs.size < 2) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.all_programs)) },
        )
        programs.forEach { program ->
            FilterChip(selected = selected == program, onClick = { onSelect(program) }, label = { Text(program) })
        }
    }
}

@Composable
private fun Schedule(location: Location, program: String?, schoolName: String) {
    val place = location.address.ifEmpty { location.name }
    if (location.schedule.isNotEmpty()) {
        Text(stringResource(R.string.calendar_hint), style = MaterialTheme.typography.bodySmall)
    }
    val today = LocalDate.now().dayOfWeek
    location.week(program, first = today).forEach { (day, times) ->
        val name = day.getDisplayName(TextStyle.FULL, LocalLocale.current.platformLocale)
        Text(
            if (day == today) stringResource(R.string.today_day, name) else name,
            style = MaterialTheme.typography.titleMedium,
        )
        times.forEach { ClassRow(it, schoolName, place) }
    }
}

@Composable
private fun ClassRow(time: ClassTime, schoolName: String, place: String) {
    val format = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        .withLocale(LocalLocale.current.platformLocale)
    val start = time.startTime?.format(format).orEmpty()
    val end = time.endTime?.format(format).orEmpty()
    val what = listOf(time.program, time.name).filter { it.isNotEmpty() }.joinToString(" · ")
    val title = if (what.isEmpty()) schoolName else stringResource(R.string.event_title, schoolName, what)
    val context = LocalContext.current
    val noCalendar = stringResource(R.string.no_calendar)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.add_to_calendar)) {
                val next = time.nextAfter(LocalDateTime.now())
                if (next != null && !context.addToCalendar(title, place, next)) {
                    Toast.makeText(context, noCalendar, Toast.LENGTH_SHORT).show()
                }
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.time_range, start, end), style = MaterialTheme.typography.bodyLarge)
            if (what.isNotEmpty()) Text(what, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(painterResource(R.drawable.ic_classes), contentDescription = null)
    }
}
