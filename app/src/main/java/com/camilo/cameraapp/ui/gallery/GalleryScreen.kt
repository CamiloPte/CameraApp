package com.camilo.cameraapp.ui.gallery

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var photos by remember { mutableStateOf<List<File>>(emptyList()) }
    var selectedPhoto by remember { mutableStateOf<File?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        Log.d("GalleryScreen", "Cargando fotos")
        photos = loadPhotos(context)
        Log.d("GalleryScreen", "Fotos cargadas: ${photos.size}")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Galería") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->

        if (photos.isEmpty()) {
            EmptyGalleryMessage(modifier = Modifier.padding(paddingValues))
        } else {
            PhotoGrid(
                photos = photos,
                modifier = Modifier.padding(paddingValues),
                onPhotoClick = { photo ->
                    selectedPhoto = photo
                }
            )
        }
    }

    selectedPhoto?.let { photo ->
        PhotoDetailDialog(
            photo = photo,
            photos = photos,
            onDismiss = { selectedPhoto = null },
            onDelete = { showDeleteDialog = true }
        )
    }

    if (showDeleteDialog && selectedPhoto != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar foto") },
            text = { Text("¿Estás seguro de que quieres eliminar esta foto?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val deleted = deletePhoto(context, selectedPhoto!!)
                        if (deleted) {
                            photos = loadPhotos(context)
                        }
                        selectedPhoto = null
                        showDeleteDialog = false
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoDetailDialog(
    photo: File,
    photos: List<File>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val initialPage = photos.indexOf(photo).takeIf { it >= 0 } ?: 0

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { photos.size }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            AsyncImage(
                model = photos[page],
                contentDescription = "Foto detallada",
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = {}),
                contentScale = ContentScale.Fit
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    sharePhoto(context, photos[pagerState.currentPage])
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.5f)
                )
            ) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = "Compartir",
                    tint = Color.White
                )
            }

            IconButton(
                onClick = onDelete,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.5f)
                )
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Eliminar",
                    tint = Color.White
                )
            }

            IconButton(
                onClick = onDismiss,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.5f)
                )
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Cerrar",
                    tint = Color.White
                )
            }
        }

        if (photos.size > 1) {
            Text(
                text = "${pagerState.currentPage + 1} / ${photos.size}",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            val current = photos[pagerState.currentPage]
            Text(
                text = current.name,
                color = Color.White
            )
            Text(
                text = "Tamaño: ${current.length() / 1024} KB",
                color = Color.White
            )
        }
    }
}

private fun loadPhotos(context: Context): List<File> {
    val dir = context.getExternalFilesDir(null)
    Log.d("GalleryScreen", "Directorio: ${dir?.absolutePath}")

    // listFiles() devuelve Array<File>?, lo convertimos a List<File> y
    // si es null usamos lista vacía para no romper.
    val files: List<File> = dir
        ?.listFiles { file ->
            file.extension.lowercase() in listOf("jpg", "jpeg", "png")
        }
        ?.toList()
        .orEmpty()

    Log.d("GalleryScreen", "Archivos encontrados: ${files.size}")

    // Ahora sí: List<File> → se puede usar sortedByDescending sin problema
    return files.sortedByDescending { it.lastModified() }
}

@Composable
fun EmptyGalleryMessage(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("No hay fotos", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Toma algunas fotos para verlas aquí",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun PhotoGrid(
    photos: List<File>,
    modifier: Modifier = Modifier,
    onPhotoClick: (File) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(photos) { photo ->
            AsyncImage(
                model = photo,
                contentDescription = "Foto",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .aspectRatio(1f)
                    .clickable { onPhotoClick(photo) }
            )
        }
    }
}

private fun deletePhoto(context: Context, file: File): Boolean {
    val appDir = context.getExternalFilesDir(null)
    val valid = appDir != null &&
            file.absolutePath.startsWith(appDir.absolutePath)
    if (!valid) {
        Log.w("Security", "Intento de eliminar archivo fuera de la app")
        return false
    }
    return file.delete()
}

private fun sharePhoto(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(
        Intent.createChooser(intent, "Compartir foto")
    )
}
