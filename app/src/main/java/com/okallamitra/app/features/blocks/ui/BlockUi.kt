package com.okallamitra.app.features.blocks.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.okallamitra.app.features.blocks.data.model.Block
import com.okallamitra.app.i18n.tr

/** "Block <name>" with a confirmation, or "Unblock <name>" if they already are. */
@Composable
fun BlockButton(
    userId: String,
    name: String,
    modifier: Modifier = Modifier,
    onBlocked: () -> Unit = {},
    viewModel: BlockViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var confirming by remember { mutableStateOf(false) }
    val existing = viewModel.blocks.find { it.blockedId == userId }

    if (existing != null) {
        TextButton(onClick = { unblock(viewModel, existing, context) }, modifier = modifier) {
            Text(tr("$name ಅವರ ನಿರ್ಬಂಧ ತೆಗೆಯಿರಿ", "Unblock $name"))
        }
    } else {
        TextButton(onClick = { confirming = true }, modifier = modifier) {
            Text(tr("$name ಅವರನ್ನು ನಿರ್ಬಂಧಿಸಿ", "Block $name"), color = MaterialTheme.colorScheme.error)
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(tr("$name ಅವರನ್ನು ನಿರ್ಬಂಧಿಸಬೇಕೆ?", "Block $name?")) },
            text = {
                Text(
                    tr(
                        "ನೀವಿಬ್ಬರೂ ಪರಸ್ಪರರ ಜೊತೆ ಹೊಸ ಕೆಲಸ ಮಾಡಲು ಸಾಧ್ಯವಿಲ್ಲ. ಈಗಿರುವ ಒಪ್ಪಂದ ಮತ್ತು ಪಾವತಿ ಮುಂದುವರಿಯುತ್ತವೆ. ಅವರಿಗೆ ತಿಳಿಸುವುದಿಲ್ಲ. ಪ್ರೊಫೈಲ್‌ನಲ್ಲಿ ನಿರ್ಬಂಧ ತೆಗೆಯಬಹುದು.",
                        "The two of you can't start new work together. Existing contracts and payments continue. We won't tell them. You can unblock them from your Profile."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    viewModel.block(userId, name) { ok ->
                        toast(context, ok, tr("ನಿರ್ಬಂಧಿಸಲಾಗಿದೆ", "Blocked"))
                        if (ok) onBlocked()
                    }
                }) { Text(tr("ನಿರ್ಬಂಧಿಸಿ", "Block"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text(tr("ರದ್ದು", "Cancel")) } }
        )
    }
}

@Composable
fun BlockedUsersDialog(onDismiss: () -> Unit, viewModel: BlockViewModel = hiltViewModel()) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("ನಿರ್ಬಂಧಿಸಿದವರು", "Blocked people")) },
        text = {
            if (viewModel.blocks.isEmpty()) {
                Text(tr("ನೀವು ಯಾರನ್ನೂ ನಿರ್ಬಂಧಿಸಿಲ್ಲ", "You haven't blocked anyone"))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(viewModel.blocks, key = { it.blockedId }) { block ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(block.blockedName, modifier = Modifier.weight(1f))
                            TextButton(onClick = { unblock(viewModel, block, context) }) {
                                Text(tr("ನಿರ್ಬಂಧ ತೆಗೆಯಿರಿ", "Unblock"))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("ಮುಚ್ಚಿ", "Close")) } }
    )
}

private fun unblock(viewModel: BlockViewModel, block: Block, context: Context) =
    viewModel.unblock(block) { ok -> toast(context, ok, tr("ನಿರ್ಬಂಧ ತೆಗೆಯಲಾಗಿದೆ", "Unblocked")) }

private fun toast(context: Context, ok: Boolean, success: String) = Toast.makeText(
    context,
    if (ok) success else tr("ಏನೋ ತಪ್ಪಾಗಿದೆ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "Something went wrong. Please try again."),
    Toast.LENGTH_LONG
).show()
