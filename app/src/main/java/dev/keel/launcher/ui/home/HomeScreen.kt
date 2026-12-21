package dev.keel.launcher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.keel.launcher.designsystem.KeelColors
import dev.keel.launcher.designsystem.KeelShapes
import dev.keel.launcher.repository.AppRepository
import dev.keel.launcher.viewmodel.HomeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Home screen grid - displays apps in a scrollable grid. */
@Composable
fun HomeGrid(
    apps: List<AppRepository.AppEntry>,
    columns: Int = 4,
    onAppClick: (AppRepository.AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColumns = if (columns > 0) columns else 4

    LazyVerticalGrid(
        columns = GridCells.Fixed(gridColumns),
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        items(apps.size) { index ->
            val app = apps[index]
            HomeAppIcon(app = app, onClick = { onAppClick(app) })
        }
    }
}

/** Single app icon in the home grid. */
@Composable
fun HomeAppIcon(
    app: AppRepository.AppEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(72.dp)
        ) {
            androidx.compose.foundation.Image(
                modifier = Modifier
                    .size(48.dp)
                    .clip(KeelShapes.medium),
                painter = rememberImagePainter(app.icon),
                contentDescription = app.label
            )
        }
        Text(
            text = app.label,
            modifier = Modifier.width(64.dp).padding(top = 4.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** Placeholder for image painter - will be replaced with proper async image loading. */
@Composable
private fun rememberImagePainter(drawable: android.graphics.drawable.Drawable): Painter =
    remember(drawable) {
        val width = drawable.intrinsicWidth.coerceAtLeast(1)
        val height = drawable.intrinsicHeight.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        BitmapPainter(bitmap.asImageBitmap(), IntOffset(0, 0), IntSize(width, height), FilterQuality.None)
    }

/** Dock - bottom row of pinned apps. */
@Composable
fun Dock(
    apps: List<AppRepository.AppEntry>,
    onAppClick: (AppRepository.AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(56.dp),
        color = KeelColors.SurfaceContainer,
        shape = KeelShapes.full
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            apps.forEach { app ->
                DockAppIcon(app = app, onClick = { onAppClick(app) })
            }
        }
    }
}

/** Single app icon in the dock. */
@Composable
fun DockAppIcon(
    app: AppRepository.AppEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(48.dp)
        ) {
            androidx.compose.foundation.Image(
                modifier = Modifier
                    .size(36.dp)
                    .clip(KeelShapes.medium),
                painter = rememberImagePainter(app.icon),
                contentDescription = app.label
            )
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** At-a-Glance header - date, alarm, status. */
@Composable
fun AtAGlance(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = java.text.SimpleDateFormat("EEE, MMM d", java.util.Locale.getDefault())
                .format(java.util.Date()),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                .format(java.util.Date()),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Home screen - main Compose layout. */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier
) {
    val homeViewModel: HomeViewModel = hiltViewModel()
    val apps by homeViewModel.apps.collectAsState(emptyList())
    val isLoading by homeViewModel.isLoading.collectAsState(false)

    Column(modifier = modifier.fillMaxSize()) {
        if (isLoading) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = KeelColors.Surface
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            AtAGlance(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp))
            Spacer(modifier = Modifier.height(16.dp))
            HomeGrid(
                apps = apps,
                onAppClick = { /* handle app launch */ },
                modifier = Modifier.weight(1f)
            )
            Dock(
                apps = apps.take(5),
                onAppClick = { /* handle app launch */ },
                modifier = Modifier.padding(start = 16.dp, bottom = 16.dp, end = 16.dp)
            )
        }
    }
}

/** HiltViewModel for HomeViewModel. */
@HiltViewModel
class HomeViewModelHilt @Inject constructor(
    appRepository: AppRepository
) : HomeViewModel(appRepository)
