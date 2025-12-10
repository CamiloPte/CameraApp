package com.camilo.cameraapp.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

fun createPhotoFile(context: Context): File {
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis())
    val fileName = "photo_$timestamp.jpg"

    return File(
        context.getExternalFilesDir(null), // almacenamiento privado
        fileName
    )
}
