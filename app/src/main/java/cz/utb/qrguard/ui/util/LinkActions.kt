package cz.utb.qrguard.ui.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri

// Otevře odkaz v Chrome Custom Tabs (záložně v běžném prohlížeči).
// Vrací false, pokud v zařízení není aplikace schopná odkaz otevřít.
fun openUrlInBrowser(context: Context, url: String): Boolean {
    // Schéma převedeme na malá písmena (např. HTTPS:// -> https://), protože Android Intent filtry rozlišují velikost písmen.
    val uri = url.toUri().normalizeScheme()

    val customTabsIntent = CustomTabsIntent.Builder()
        .setShowTitle(true)
        .build()

    if (context !is Activity) {
        customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return try {
        customTabsIntent.launchUrl(context, uri)
        true
    } catch (_: ActivityNotFoundException) {
        try {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(fallbackIntent)
            true
        } catch (_: Exception) {
            false
        }
    } catch (_: Exception) {
        false
    }
}

// Zkopíruje odkaz do systémové schránky.
fun copyUrlToClipboard(context: Context, url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Odkaz z QR kódu", url))
}

// Otevře systémové sdílení odkazu. Vrací false, pokud sdílení selže.
fun shareUrl(context: Context, url: String): Boolean {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
    }
    val chooser = Intent.createChooser(sendIntent, "Sdílet odkaz").apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return try {
        context.startActivity(chooser)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
