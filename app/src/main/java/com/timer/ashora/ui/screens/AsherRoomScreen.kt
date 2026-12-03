package com.timer.ashora.ui.screens

import com.timer.ashora.ui.components.AshoraIcons
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherMood
import com.timer.ashora.data.model.AshoraShop
import com.timer.ashora.data.model.RoomTheme
import com.timer.ashora.data.model.ShopItem
import com.timer.ashora.data.model.ShopKind
import com.timer.ashora.data.model.formatMinutes
import com.timer.ashora.ui.asher.AsherScene
import com.timer.ashora.ui.components.AshoraCard
import com.timer.ashora.ui.components.AshoraTopBar
import com.timer.ashora.ui.components.PawPointsChip
import com.timer.ashora.ui.components.SectionHeader
import com.timer.ashora.ui.theme.LocalAshoraExtras
import com.timer.ashora.ui.viewmodel.AsherViewModel
import com.timer.ashora.ui.viewmodel.AshoraViewModelFactory
import kotlinx.coroutines.delay

@Composable
fun AsherRoomScreen(container: AppContainer) {
    val viewModel: AsherViewModel = viewModel(factory = AshoraViewModelFactory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.speech) {
        if (state.speech != null) {
            delay(4_500)
            viewModel.clearSpeech()
        }
    }

    val accessories = AshoraShop.filter { it.kind == ShopKind.ACCESSORY }
    val decor = AshoraShop.filter { it.kind != ShopKind.ACCESSORY }
    val extract = LocalAshoraExtras.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        AshoraTopBar(
            title = "Asher's room",
            subtitle = "Tap Asher for a little affection",
            actions = { PawPointsChip(points = state.settings.pawPoints) },
        )

        Column(Modifier.padding(horizontal = 18.dp)) {
            AsherScene(
                activity = com.timer.ashora.data.model.AsherActivity.REST,
                roomTheme = state.roomTheme,
                accessory = state.equippedAccessory,
                toy = state.settings.equippedToy,
                mood = state.mood,
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.pet() },
            )

            Spacer(Modifier.height(12.dp))

            AshoraCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "\uD83D\uDC3E", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Asher feels ${state.mood.label.lowercase()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = state.speech ?: state.mood.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.pet() }, modifier = Modifier.weight(1f)) {
                        Icon(AshoraIcons.Paw, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pet")
                    }
                    FilledTonalButton(onClick = { viewModel.feed() }, modifier = Modifier.weight(1f)) {
                        Text("\uD83C\uDF5B Feed")
                    }
                    OutlinedButton(onClick = { viewModel.play() }, modifier = Modifier.weight(1f)) {
                        Text("\uD83E\uDDF6 Play")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AsherMood.entries.forEach { mood ->
                    val selected = state.mood == mood
                    Surface(
                        modifier = Modifier.clickable { viewModel.pet() },
                        shape = RoundedCornerShape(50),
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ) {
                        Text(
                            text = mood.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            AshoraCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Asher's little achievements",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${state.stats.streakDays}d streak",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${formatMinutes(state.stats.totalMinutes)} focused together \u00B7 " +
                        "${state.stats.sessionCount} sessions \u00B7 ${state.stats.completedTasks} tasks done",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(20.dp))

            SectionHeader(title = "Wardrobe", actionLabel = null)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    WardrobeCard(
                        title = "Natural fluff",
                        emoji = "\uD83D\uDC3E",
                        subtitle = "No accessory",
                        owned = true,
                        equipped = state.equippedAccessory == null,
                        cost = 0,
                        onClick = { viewModel.equipAccessory(null) },
                    )
                }
                items(accessories, key = { it.id }) { item ->
                    WardrobeCard(
                        title = item.name,
                        emoji = item.emoji,
                        subtitle = item.description,
                        owned = state.ownedItems.contains(item.id),
                        equipped = state.equippedAccessory == item.id,
                        cost = item.cost,
                        onClick = {
                            if (state.ownedItems.contains(item.id)) {
                                viewModel.equipAccessory(
                                    if (state.equippedAccessory == item.id) null else item.id,
                                )
                            } else {
                                viewModel.purchase(item)
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            SectionHeader(title = "Room themes")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoomTheme.entries.forEach { theme ->
                    val shopId = shopIdFor(theme)
                    val owned = shopId == null || state.ownedItems.contains(shopId)
                    ThemeCard(
                        theme = theme,
                        owned = owned,
                        selected = state.roomTheme == theme,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (owned) {
                                viewModel.setRoomTheme(theme)
                            } else {
                                AshoraShop.firstOrNull { it.id == shopId }?.let(viewModel::purchase)
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            SectionHeader(title = "Asher's corner shop")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Earn paw points by finishing focus sessions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            ShopKind.entries.filter { it != ShopKind.ACCESSORY }.forEach { kind ->
                Text(
                    text = kind.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(decor.filter { it.kind == kind }, key = { it.id }) { item ->
                        WardrobeCard(
                            title = item.name,
                            emoji = item.emoji,
                            subtitle = item.description,
                            owned = state.ownedItems.contains(item.id),
                            equipped = state.settings.equippedToy == item.id ||
                                state.settings.roomTheme == shopIdToThemeId(item.id),
                            cost = item.cost,
                            onClick = {
                                if (state.ownedItems.contains(item.id)) {
                                    when (item.kind) {
                                        ShopKind.WALLPAPER -> {
                                            val theme = when (item.id) {
                                                "theme_sage" -> RoomTheme.SAGE
                                                "theme_sunset" -> RoomTheme.SUNSET
                                                else -> RoomTheme.NIGHT
                                            }
                                            viewModel.setRoomTheme(theme)
                                        }
                                        ShopKind.TOY -> viewModel.equipToy(item.id)
                                        else -> viewModel.setRoomTheme(state.roomTheme)
                                    }
                                } else {
                                    viewModel.purchase(item)
                                }
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Paw points you have: ${state.settings.pawPoints}",
                style = MaterialTheme.typography.labelMedium,
                color = extract.paw,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WardrobeCard(
    title: String,
    emoji: String,
    subtitle: String,
    owned: Boolean,
    equipped: Boolean,
    cost: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(132.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (equipped) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(text = emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (equipped) {
                    Text(
                        text = "Equipped",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (owned) {
                    Text(
                        text = "Tap to use",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$cost \uD83D\uDC3E",
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalAshoraExtras.current.paw,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: RoomTheme,
    owned: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .background(Color(theme.wallLight), CircleShape),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = theme.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            if (!owned) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "\uD83D\uDD12 ${theme.cost}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun shopIdFor(theme: RoomTheme): String? = when (theme) {
    RoomTheme.CREAM -> null
    RoomTheme.SAGE -> "theme_sage"
    RoomTheme.SUNSET -> "theme_sunset"
    RoomTheme.NIGHT -> "theme_night"
}

private fun shopIdToThemeId(shopId: String): String = when (shopId) {
    "theme_sage" -> RoomTheme.SAGE.id
    "theme_sunset" -> RoomTheme.SUNSET.id
    "theme_night" -> RoomTheme.NIGHT.id
    else -> ""
}
