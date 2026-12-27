package com.okallamitra.app.features.profile.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.SurfaceWhite
import com.okallamitra.app.ui.theme.TextPrimary

/** Frame of both profile pages: back and title on top, the form, and a save button always in reach. */
@Composable
fun ProfileForm(
    title: String,
    loading: Boolean,
    saving: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSave: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    StatusBarIcons(dark = true)
    Column(Modifier.fillMaxSize().background(SurfaceWhite).imePadding()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("ಹಿಂದೆ", "Back")) }
            Spacer(Modifier.width(4.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        }
        if (loading) {
            LoadingCards(4, Modifier.weight(1f).padding(20.dp))
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp), content = content
            )
            BottomAction {
                ErrorLine(error)
                AppButton(
                    tr("ಉಳಿಸಿ ಮತ್ತು ಮುಂದುವರಿಯಿರಿ", "Save & Continue"), onSave, loading = saving,
                    height = 56.dp, modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                )
            }
        }
    }
}

/** Fills the address from GPS, asking for permission first. */
@Composable
fun UseLocationButton(isLocating: Boolean, found: Boolean, onDetect: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) onDetect()
        else Toast.makeText(context, tr("ಸ್ಥಳ ಅನುಮತಿ ನಿರಾಕರಿಸಲಾಗಿದೆ", "Location permission denied"), Toast.LENGTH_SHORT).show()
    }
    AppButton(
        if (found) tr("ಸ್ಥಳ ಸಿಕ್ಕಿದೆ. ಮತ್ತೆ ಹುಡುಕಿ", "Location found. Find again") else tr("ಈಗಿನ ಸ್ಥಳ ಬಳಸಿ", "Use my current location"),
        { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
        kind = ButtonKind.Soft, icon = Icons.Rounded.MyLocation, loading = isLocating, modifier = Modifier.fillMaxWidth()
    )
}
