package `in`.bwrcart.core.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Composable
fun RequestOrderNotifications(signedIn: Boolean) {
    if (!signedIn || Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("order_notifications", 0)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (!prefs.getBoolean("requested", false) &&
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
            prefs.edit().putBoolean("requested", true).apply()
            launcher.launch(permission)
        }
    }
}
