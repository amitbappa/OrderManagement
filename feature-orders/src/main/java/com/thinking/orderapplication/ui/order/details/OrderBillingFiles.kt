package com.thinking.orderapplication.ui.order.details

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Owns private billing artifacts and their temporary read grants across order routes. */
@Singleton
class OrderBillingFiles @Inject constructor(@ApplicationContext private val context: Context) : AccountScopedStateCleaner {
    private val directory get() = File(context.cacheDir, "billing-pdfs")
    private val authority get() = "${context.packageName}.billingfiles"

    internal fun create(document: Long): File {
        val root = directory
        if (!root.mkdirs() && !root.isDirectory) throw IOException("Cache unavailable")
        root.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86_400_000 }?.forEach(::retire)
        return File.createTempFile("billing-$document-", ".pdf", root)
    }

    internal fun share(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, authority, file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "Billing PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Share or save PDF")
    }

    internal fun retire(file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, authority, file)
            context.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        file.delete()
    }

    override fun clearForAccountSwitch() {
        directory.listFiles()?.forEach(::retire)
    }
}
