package com.scttech.android.kotlin.openmartialarts.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.BuildConfig
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.About
import com.scttech.android.kotlin.openmartialarts.model.School

private const val APACHE_LICENSE = "https://www.apache.org/licenses/LICENSE-2.0"
private const val PROJECT_LICENSE = "https://opensource.org/license/mit"

/** Who the school is, how to reach them, and what the app is built from. */
@Composable
fun AboutScreen(school: School, onBack: () -> Unit) {
    Scaffold(topBar = { BackTopBar(stringResource(R.string.about_title), onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SchoolLogo(school, ABOUT_LOGO_SIZE)
            Text(school.schoolName, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall)
            Contact(school.about)
            OpenSource()
        }
    }
}

@Composable
private fun Contact(about: About) {
    if (about.description.isNotBlank()) {
        Text(
            about.description,
            Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    if (about.website.isNotEmpty()) LinkButton(about.website, about.website)
    if (about.email.isNotEmpty()) LinkButton(about.email, "mailto:" + Uri.encode(about.email))
    if (about.phone.isNotEmpty()) LinkButton(about.phone, "tel:" + Uri.encode(about.phone))
    about.social.forEach { LinkButton(it.name, it.url) }
}

@Composable
private fun OpenSource() {
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.open_source), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.open_source_text), style = MaterialTheme.typography.bodyMedium)
        LinkButton(stringResource(R.string.apache_license), APACHE_LICENSE)
        Text(stringResource(R.string.project_text), style = MaterialTheme.typography.bodyMedium)
        LinkButton(stringResource(R.string.mit_license), PROJECT_LICENSE)
    }
}

/** Opens [uri] in whichever app handles it. */
@Composable
fun LinkButton(text: String, uri: String) {
    val handler = LocalUriHandler.current
    TextButton(
        onClick = {
            try {
                handler.openUri(uri)
            } catch (_: IllegalArgumentException) {
                // No app can open it; the text is still there to read.
            }
        },
    ) {
        Text(text)
    }
}
