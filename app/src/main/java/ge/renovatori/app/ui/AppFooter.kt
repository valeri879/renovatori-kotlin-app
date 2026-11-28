package ge.renovatori.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ge.renovatori.app.BuildConfig
import ge.renovatori.app.ui.theme.ThemePreference
import ge.renovatori.app.ui.theme.ThemeStore
import java.time.Year

/** Home page footer (iOS `FooterView`): theme switch, privacy policy, credits and app version. */
@Composable
fun AppFooter(modifier: Modifier = Modifier) {
    val navigator = LocalAppNavigator.current
    val uriHandler = LocalUriHandler.current
    val theme by ThemeStore.preference.collectAsStateWithLifecycle()
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        HorizontalDivider()

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val options = ThemePreference.entries
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == theme,
                    onClick = { ThemeStore.set(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    label = { Text(option.title) }
                )
            }
        }

        TextButton(onClick = { navigator.navigate(Routes.PRIVACY_POLICY) }) {
            Text("კონფიდენციალურობის პოლიტიკა", style = MaterialTheme.typography.bodySmall)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "პროგრამულ მხარდაჭერას უზრუნველყოფს ${CompanyInfo.DEVELOPER_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable(role = Role.Button) { uriHandler.openUri(CompanyInfo.DEVELOPER_URL) }
            )
            Text("©Renovatori.ge ${Year.now().value} წელი", style = MaterialTheme.typography.bodySmall, color = secondary)
            Text("ვერსია ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = secondary)
        }
    }
}
