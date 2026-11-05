package sk.mpage.work

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import sk.mpage.work.ui.theme.WorkTheme
import java.io.File
import java.io.FileOutputStream

/**
 * Skopíruje fotku z externej Uri do interného úložiska aplikácie (context.filesDir).
 * Súbor v internom úložisku zostáva dostupný aj po reštarte aplikácie a nevyžaduje už žiadne povolenia.
 */
fun saveImageToInternalStorage(context: Context, uri: Uri): File? {
    return try {

        val fileName = "saved_image.jpg"
        val destinationFile = File(context.filesDir, fileName)

        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            FileOutputStream(destinationFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        }
        destinationFile
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun loadImageFromInternalStorage(file: File): Bitmap? {
    return try {
        BitmapFactory.decodeFile(file.absolutePath)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Composable
fun GalleryScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var savedFile by remember { mutableStateOf<File?>(null) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Pri štarte obrazovky môžeme skúsiť načítať naposledy uložený obrázok z context.filesDir
    LaunchedEffect(Unit) {
        val fileName = "saved_image.jpg"
        val lastSaved = File(context.filesDir, fileName)

        if (lastSaved.exists()) {
            savedFile = lastSaved
            bitmap = loadImageFromInternalStorage(lastSaved)
        }
    }

    // Určenie správneho povolenia podľa verzie systému Android
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }


    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            // 1. Skopírujeme fotku do interného priečinku aplikácie
            val copiedFile = saveImageToInternalStorage(context, uri)
            if (copiedFile != null) {
                savedFile = copiedFile
                // 2. Načítame a zobrazíme bitmapu priamo z interného priečinka
                bitmap = loadImageFromInternalStorage(copiedFile)
                Toast.makeText(context, "Fotka uložená do úložiska aplikácie", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Chyba pri ukladaní fotky", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            galleryLauncher.launch("image/*")
        } else {
            Toast.makeText(
                context,
                "Povolenie na prístup k fotkám bolo zamietnuté.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            val currentBitmap = bitmap
            if (currentBitmap != null) {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = "Fotka z interného úložiska",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(8.dp))

                savedFile?.let { file ->
                    Text(
                        text = "Uložené v: ${file.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Žiadna fotka nie je vybraná",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))


            Button(
                onClick = {
                    val isPermissionGranted = ContextCompat.checkSelfPermission(
                        context,
                        permission
                    ) == PackageManager.PERMISSION_GRANTED

                    if (isPermissionGranted) {
                        galleryLauncher.launch("image/*")
                    } else {
                        permissionLauncher.launch(permission)
                    }
                }
            ) {
                Text(text = "Vybrať a uložiť fotku")
            }
        }
    }
}
