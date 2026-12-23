package com.victormenegate.ninho.foto

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Antes do Android 10 gravar na galeria pede permissão; lá, só dá para mandar. */
val guardaNaGaleria: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

private const val UM_DIA_MS = 86_400_000L

/** Escreve a foto no cache e devolve o endereço que outro app pode ler. */
suspend fun emprestar(contexto: Context, foto: Bitmap, agora: Long = System.currentTimeMillis()): Uri = withContext(Dispatchers.IO) {
    val pasta = File(contexto.cacheDir, "fotos").apply { mkdirs() }
    // A de agora há pouco pode ainda estar subindo no outro app.
    pasta.listFiles()?.filter { agora - it.lastModified() > UM_DIA_MS }?.forEach { it.delete() }
    val arquivo = File(pasta, "ninho-$agora.jpg")
    arquivo.outputStream().use { foto.compress(Bitmap.CompressFormat.JPEG, 94, it) }
    FileProvider.getUriForFile(contexto, contexto.packageName + ".fotos", arquivo)
}

/** A folha do Android, com permissão só para ler esta foto. */
fun folhaDeMandar(foto: Uri): Intent = Intent.createChooser(
    Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, foto)
        clipData = ClipData.newRawUri(null, foto)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    },
    null,
)

@RequiresApi(Build.VERSION_CODES.Q)
suspend fun guardar(contexto: Context, foto: Bitmap, agora: Long = System.currentTimeMillis()): Uri = withContext(Dispatchers.IO) {
    val galeria = contexto.contentResolver
    val dados = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "ninho-$agora.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Ninho")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val nova = galeria.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), dados) ?: throw IOException("galeria")
    try {
        (galeria.openOutputStream(nova) ?: throw IOException("galeria")).use { foto.compress(Bitmap.CompressFormat.JPEG, 94, it) }
        galeria.update(nova, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        nova
    } catch (e: Exception) {
        // Metade de uma foto na galeria é pior que nenhuma.
        galeria.delete(nova, null, null)
        throw e
    }
}
