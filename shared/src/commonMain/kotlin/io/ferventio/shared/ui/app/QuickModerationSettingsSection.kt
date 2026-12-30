package io.ferventio.shared.ui.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.ferventio.shared.generated.resources.Res
import io.ferventio.shared.generated.resources.quick_moderation_confirm_actions
import io.ferventio.shared.generated.resources.quick_moderation_settings_title
import io.ferventio.shared.generated.resources.quick_moderation_show_ban
import io.ferventio.shared.generated.resources.quick_moderation_show_delete
import io.ferventio.shared.runtime.LocalFerventioRuntimeState
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun QuickModerationSettingsSection() {
    val localPreferences = LocalFerventioRuntimeState.current.localUiPreferences

    Text(
        text = stringResource(Res.string.quick_moderation_settings_title),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 8.dp),
    )
    SettingsSwitchRow(
        label = stringResource(Res.string.quick_moderation_show_ban),
        checked = localPreferences.preferences.showQuickBan,
        onCheckedChange = localPreferences::setShowQuickBan,
    )
    SettingsSwitchRow(
        label = stringResource(Res.string.quick_moderation_show_delete),
        checked = localPreferences.preferences.showQuickDelete,
        onCheckedChange = localPreferences::setShowQuickDelete,
    )
    SettingsSwitchRow(
        label = stringResource(Res.string.quick_moderation_confirm_actions),
        checked = localPreferences.preferences.confirmModerationActions,
        onCheckedChange = localPreferences::setConfirmModerationActions,
    )
    ModerationSwipeSettings(localPreferences.preferences.moderationSwipes) { value ->
        localPreferences.update { it.copy(moderationSwipes = value) }
    }
}
