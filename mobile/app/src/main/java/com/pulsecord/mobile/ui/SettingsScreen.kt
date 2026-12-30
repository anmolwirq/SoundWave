package com.pulsecord.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsecord.mobile.data.MusicRepo
import com.pulsecord.mobile.data.RepoType
import com.pulsecord.mobile.data.extractPlaylistId
import com.pulsecord.mobile.viewmodel.UiState
import java.util.UUID

@Composable
fun MobileSettingsScreen(
    state: UiState,
    onClose: () -> Unit,
    onOpenWebLogin: () -> Unit,
    onSignOut: () -> Unit,
    onSaveFavoriteArtists: (String) -> Unit,
    onAddPlaylistLink: (String, String) -> Unit,
    onClearTaste: () -> Unit,
    onSetAppearance: (AppAppearance) -> Unit,
    onToggleAutoplay: () -> Unit,
    onAddRepo: (MusicRepo) -> Unit,
    onToggleRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onTestRepo: (MusicRepo) -> Unit,
    onClearCache: () -> Unit,
    onReloadHome: () -> Unit,
) {
    var showAddRepo by remember { mutableStateOf(false) }
    var showArtistsDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    val isSignedIn = state.googleOAuth.isSignedIn || state.ytAuth.isConfigured

    if (showAddRepo) {
        AddRepoMobileDialog(
            onDismiss = { showAddRepo = false },
            onAdd = { repo ->
                showAddRepo = false
                onAddRepo(repo)
            },
        )
    }

    if (showArtistsDialog) {
        var csv by remember { mutableStateOf(state.taste.artists.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { showArtistsDialog = false },
            containerColor = Color(0xFF1A1A22),
            title = { Text("Favorite Artists", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = csv,
                    onValueChange = { csv = it },
                    label = { Text("Comma-separated artists") },
                    placeholder = { Text("The Weeknd, Daft Punk, Arijit Singh") },
                    colors = mobileFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { showArtistsDialog = false; onSaveFavoriteArtists(csv) }) {
                    Text("Save", color = PulseColors.Accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArtistsDialog = false }) {
                    Text("Cancel", color = PulseColors.TextSecondary)
                }
            },
        )
    }

    if (showPlaylistDialog) {
        var link by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
            containerColor = Color(0xFF1A1A22),
            title = { Text("Import Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        label = { Text("YouTube Music Playlist Link or ID") },
                        singleLine = true,
                        colors = mobileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Custom Name (optional)") },
                        singleLine = true,
                        colors = mobileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = extractPlaylistId(link)
                    if (id != null) {
                        onAddPlaylistLink(id, title.trim())
                    }
                    showPlaylistDialog = false
                }) {
                    Text("Import", color = PulseColors.Accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlaylistDialog = false }) {
                    Text("Cancel", color = PulseColors.TextSecondary)
                }
            },
        )
    }

    AppleAuraBackdrop(
        artworkUrl = state.currentTrack?.artworkUrl,
        appearance = state.appAppearance,
        intensity = 0.22f,
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 64.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            item(key = "header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = "Settings",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Account & Personalization
            item(key = "account") {
                SettingsGroup(title = "Account & Personalization") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = if (isSignedIn) onSignOut else onOpenWebLogin)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.Rounded.CheckCircle else Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = if (isSignedIn) PulseColors.Mint else PulseColors.AccentSoft,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSignedIn) "YouTube Music Connected" else "Sign in with YouTube Music",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (isSignedIn) state.ytAuth.accountLabel.ifBlank { "Tap to sign out" } else "Opens mobile WebView sign-in",
                                color = PulseColors.TextSecondary,
                                fontSize = 12.5.sp,
                            )
                        }
                        if (isSignedIn) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = PulseColors.TextMuted, modifier = Modifier.size(20.dp))
                        }
                    }
                    DividerLine()
                    SettingsClickRow(
                        title = "Favorite Artists",
                        subtitle = if (state.taste.artists.isEmpty()) "Add artists for custom mixes" else state.taste.artists.joinToString(", "),
                        onClick = { showArtistsDialog = true },
                    )
                    DividerLine()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPlaylistDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = PulseColors.Blue, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Import Playlist Link", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("${state.taste.playlists.size} imported", color = PulseColors.TextSecondary, fontSize = 12.5.sp)
                        }
                    }
                    if (state.taste.isConfigured) {
                        DividerLine()
                        SettingsClickRow(
                            title = "Clear Personalization",
                            subtitle = "Remove favorite artists & imported playlists",
                            titleColor = PulseColors.AccentSoft,
                            onClick = onClearTaste,
                        )
                    }
                }
            }

            // Appearance
            item(key = "appearance") {
                SettingsGroup(title = "Appearance") {
                    AppAppearance.entries.forEachIndexed { idx, mode ->
                        if (idx > 0) DividerLine()
                        val selected = state.appAppearance == mode
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetAppearance(mode) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(mode.description, color = PulseColors.TextSecondary, fontSize = 12.sp)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = PulseColors.Accent, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // Playback
            item(key = "playback") {
                SettingsGroup(title = "Playback") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Autoplay", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Keep playing similar songs when queue ends", color = PulseColors.TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = state.autoplayEnabled,
                            onCheckedChange = { onToggleAutoplay() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PulseColors.Accent,
                            ),
                        )
                    }
                }
            }

            // Custom Music Repositories
            item(key = "repos") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    ) {
                        Text(
                            text = "MUSIC REPOSITORIES",
                            color = PulseColors.TextMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PulseColors.Accent.copy(alpha = 0.18f))
                                .clickable { showAddRepo = true }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = PulseColors.AccentSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", color = PulseColors.AccentSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    GlassContainer(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    ) {
                        if (state.repos.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                            ) {
                                Text("No custom repositories added", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "Add Subsonic/Navidrome, Jellyfin, Piped, Invidious, or JSON Addon sources.",
                                    color = PulseColors.TextSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                        } else {
                            Column {
                                state.repos.forEachIndexed { idx, repo ->
                                    if (idx > 0) DividerLine()
                                    val testRes = state.repoTestResults[repo.id]
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Dns, null, tint = PulseColors.Blue, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(repo.name, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                Text(repo.baseUrl, color = PulseColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Switch(
                                                checked = repo.enabled,
                                                onCheckedChange = { onToggleRepo(repo.id) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = PulseColors.Accent,
                                                ),
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.padding(top = 6.dp),
                                        ) {
                                            Text(
                                                text = "Test Connection",
                                                color = PulseColors.Blue,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable { onTestRepo(repo) },
                                            )
                                            Text(
                                                text = "Remove",
                                                color = PulseColors.AccentSoft,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable { onRemoveRepo(repo.id) },
                                            )
                                            if (testRes != null) {
                                                Text(
                                                    text = if (testRes.ok) "OK" else "Failed",
                                                    color = if (testRes.ok) PulseColors.Mint else PulseColors.AccentSoft,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Maintenance & About
            item(key = "maintenance") {
                SettingsGroup(title = "Maintenance & About") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onReloadHome)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Reload Home Feeds", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    DividerLine()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onClearCache)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Icon(Icons.Rounded.CleaningServices, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Clear Image, API & Lyrics Cache", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    DividerLine()
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text("Version", color = Color.White, fontSize = 15.sp)
                        Text("SoundWave Mobile 1.0.0", color = PulseColors.TextSecondary, fontSize = 13.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            color = PulseColors.TextMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        GlassContainer(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsClickRow(
    title: String,
    subtitle: String,
    titleColor: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(title, color = titleColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = PulseColors.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DividerLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.6.dp)
            .background(Color.White.copy(alpha = 0.09f)),
    )
}

@Composable
private fun AddRepoMobileDialog(
    onDismiss: () -> Unit,
    onAdd: (MusicRepo) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(RepoType.SUBSONIC) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1A22),
        title = { Text("Add Music Repository", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RepoType.entries.forEach { t ->
                        val active = t == selectedType
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) PulseColors.Accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                                .border(0.6.dp, if (active) PulseColors.Accent else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { selectedType = t }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(t.label, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = mobileFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Base URL") },
                    placeholder = { Text(selectedType.hint) },
                    singleLine = true,
                    colors = mobileFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (selectedType == RepoType.SUBSONIC || selectedType == RepoType.JELLYFIN) {
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("Username") },
                        singleLine = true,
                        colors = mobileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { secret = it },
                        label = { Text(if (selectedType == RepoType.JELLYFIN) "API Key" else "Password") },
                        singleLine = true,
                        colors = mobileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (url.isNotBlank()) {
                    onAdd(
                        MusicRepo(
                            id = UUID.randomUUID().toString(),
                            name = name.ifBlank { selectedType.label },
                            type = selectedType,
                            baseUrl = url.trim().trimEnd('/'),
                            username = user.trim(),
                            secret = secret.trim(),
                        )
                    )
                }
            }) {
                Text("Add", color = PulseColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PulseColors.TextSecondary)
            }
        },
    )
}
