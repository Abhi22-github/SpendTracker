package com.roaa.expensetracker.composable.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import com.roaa.expensetracker.composable.glass.GlassSurface
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** Top bar with a back button and an optional delete button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(
    title: String,
    showDelete: Boolean,
    sendUserBackToPreviousActivity: () -> Unit,
    delete: () -> Unit
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = typography.titleLarge,
                modifier = Modifier
            )
        },
        navigationIcon = {
            GlassIconButton(
                onClick = { sendUserBackToPreviousActivity() },
                modifier = Modifier.padding(start = 12.dp),
            ) {
                Icon(Icons.Filled.ArrowBack, "backIcon")
            }
        },
        actions = {
            if (showDelete) {
                GlassIconButton(onClick = { delete() }, modifier = Modifier.padding(end = 12.dp)) {
                    Icon(Icons.Filled.Delete, "backIcon")
                }
            }
        },
        colors = glassTopAppBarColors(),
    )
}

/** Top bar for the budget screen, with a back button and an optional settings button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetTopBar(
    title: String,
    showSetting: Boolean,
    sendUserBackToPreviousActivity: () -> Unit,
    settingsClicked: () -> Unit
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = typography.titleLarge,
                modifier = Modifier
            )
        },
        navigationIcon = {
            GlassIconButton(
                onClick = { sendUserBackToPreviousActivity() },
                modifier = Modifier.padding(start = 12.dp),
            ) {
                Icon(Icons.Filled.ArrowBack, "backIcon")
            }
        },
        actions = {
            if (showSetting) {
                GlassIconButton(onClick = { settingsClicked() }, modifier = Modifier.padding(end = 12.dp)) {
                    Icon(Icons.Rounded.Settings, "settings_icon")
                }
            }
        },
        colors = glassTopAppBarColors(),
    )
}

/** Top bar for the transaction details screen, with a back button and an optional delete button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarForTransactionDetailsScreen(
    title: String,
    showDelete: Boolean,
    sendUserBackToPreviousActivity: () -> Unit,
    delete: () -> Unit
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = typography.titleLarge,
                modifier = Modifier
            )
        },
        navigationIcon = {
            GlassIconButton(
                modifier = Modifier.padding(start = 20.dp),
                onClick = { sendUserBackToPreviousActivity() },
            ) {
                Icon(Icons.Filled.ArrowBack, "backIcon")
            }
        },
        actions = {
            if (showDelete) {
                GlassIconButton(onClick = { delete() }, modifier = Modifier.padding(end = 12.dp)) {
                    Icon(Icons.Filled.Delete, "backIcon")
                }
            }
        },
        colors = glassTopAppBarColors(),
    )
}

/** Top bar colors that let the glass buttons float over the screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassTopAppBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent,
)

/** A circular Liquid Glass icon button for top bars. */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    GlassSurface(
        modifier = modifier.size(44.dp),
        shape = CircleShape,
        refraction = 10.dp,
        onClick = onClick,
    ) {
        Box(Modifier.align(Alignment.Center)) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                icon()
            }
        }
    }
}


@Composable
@Preview
fun TopBarPreview() {
    TopBar("Hello", true, {}, {})
}