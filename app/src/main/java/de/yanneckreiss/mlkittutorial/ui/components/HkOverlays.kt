package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import de.yanneckreiss.mlkittutorial.ui.theme.HkElevation
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/*
 * Sheets & dialogs (design-system.html › Sheets & dialogs; hk.css `.sheet`, `.grab`, `.dialog`).
 *
 * - Bottom sheets hold short tasks that keep context (export, share code, log a top-up).
 * - Dialogs are only for confirming destructive actions that can't be undone, and the
 *   destructive button names the action ("Delete reading", never "OK"). Anything that can be
 *   undone deletes straight away and offers UNDO in a snackbar instead.
 */

// ---------------------------------------------------------------------------------------------
// Bottom sheet
// ---------------------------------------------------------------------------------------------

/** The 32 × 4 dp grab handle (hk.css `.grab`). */
@Composable
fun HkSheetGrabber(modifier: Modifier = Modifier) {
    Box(
        modifier
            .padding(top = 10.dp, bottom = 14.dp)
            .size(32.dp, 4.dp)
            .background(HkTheme.colors.lineStrong, RoundedCornerShape(2.dp)),
    )
}

/**
 * Modal bottom sheet in the HouseKeeper style: `--bg` surface, 24 dp top corners, grab handle,
 * the `--scrim` colour, and 16 dp side padding. [title] and [subtitle] render the
 * `.t-title` / `.t-caption` header the design uses ("Export November" / "Electricity · 14 readings").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HkBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = HkTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = HkRadius.xl, topEnd = HkRadius.xl),
        containerColor = tokens.bg,
        contentColor = tokens.text,
        tonalElevation = 0.dp,
        scrimColor = tokens.scrim,
        dragHandle = { HkSheetGrabber() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 18.dp)
                .navigationBarsPadding()
                .semantics { if (title != null) paneTitle = title },
        ) {
            if (title != null) Text(title, style = HkTheme.type.title, color = tokens.text)
            if (subtitle != null) Text(subtitle, style = HkTheme.type.caption, color = tokens.text2)
            if (title != null || subtitle != null) Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Destructive confirm dialog
// ---------------------------------------------------------------------------------------------

/** What the confirm dialog allows while it is (or isn't) busy. */
@Immutable
internal data class HkConfirmDialogState(
    val cancelEnabled: Boolean,
    val dismissOnBackOrOutside: Boolean,
)

/** While the action runs the dialog can't be cancelled or dismissed (design › Dialog · loading). */
internal fun hkConfirmDialogState(loading: Boolean) =
    HkConfirmDialogState(cancelEnabled = !loading, dismissOnBackOrOutside = !loading)

/** `--scrim` is #15191C at 45%; the dialog window dims by the same amount. */
internal const val HkDialogDimAmount = 0.45f

/**
 * Confirmation for a destructive action that can't be undone (hk.css `.dialog`).
 *
 * @param confirmLabel names the action, e.g. "Delete reading".
 * @param loadingLabel shown on the confirm button while [loading], e.g. "Deleting…".
 * @param loading keep the dialog open and busy until the action finishes, then dismiss it.
 */
@Composable
fun HkConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Cancel",
    loading: Boolean = false,
    loadingLabel: String? = null,
) {
    val state = hkConfirmDialogState(loading)
    Dialog(
        onDismissRequest = { if (state.dismissOnBackOrOutside) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = state.dismissOnBackOrOutside,
            dismissOnClickOutside = state.dismissOnBackOrOutside,
            usePlatformDefaultWidth = false,
        ),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(HkDialogDimAmount) }
        Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            HkDialogSurface(
                title = title,
                message = message,
                confirmLabel = confirmLabel,
                onConfirm = onConfirm,
                onDismiss = onDismiss,
                modifier = modifier,
                dismissLabel = dismissLabel,
                loading = loading,
                loadingLabel = loadingLabel,
            )
        }
    }
}

/** The dialog card on its own, without the window; used by [HkConfirmDialog] and previews. */
@Composable
internal fun HkDialogSurface(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Cancel",
    loading: Boolean = false,
    loadingLabel: String? = null,
) {
    val tokens = HkTheme.colors
    val shape = RoundedCornerShape(HkRadius.xl)
    val state = hkConfirmDialogState(loading)
    Column(
        modifier
            .widthIn(max = 312.dp)
            .fillMaxWidth()
            .shadow(HkElevation.overlay, shape)
            .background(tokens.surface, shape)
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp)
            .semantics { paneTitle = title },
    ) {
        Text(title, style = HkTheme.type.title.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium), color = tokens.text)
        Spacer(Modifier.height(8.dp))
        Text(message, style = HkTheme.type.body.copy(fontSize = 14.sp, lineHeight = 20.sp), color = tokens.text2)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            HkButton(dismissLabel, onDismiss, variant = HkButtonVariant.Ghost, enabled = state.cancelEnabled)
            HkButton(confirmLabel, onConfirm, variant = HkButtonVariant.Danger, loading = loading, loadingText = loadingLabel)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0x7315191C, widthDp = 360)
@Composable
private fun HkDialogPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val msg = "3 733.4 kWh from today 18:42 will be removed for everyone in Pretoria Home. This can't be undone."
            HkDialogSurface("Delete this reading?", msg, "Delete reading", {}, {})
            HkDialogSurface("Delete this reading?", msg, "Delete reading", {}, {}, loading = true, loadingLabel = "Deleting…")
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360)
@Composable
private fun HkSheetContentPreview() {
    HouseKeeperTheme {
        Column(
            Modifier
                .background(HkTheme.colors.bg, RoundedCornerShape(topStart = HkRadius.xl, topEnd = HkRadius.xl))
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
        ) {
            HkSheetGrabber(Modifier.align(Alignment.CenterHorizontally))
            Text("Export November", style = HkTheme.type.title)
            Text("Electricity · 14 readings", style = HkTheme.type.caption, color = HkTheme.colors.text2)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HkButton("Copy link", {}, Modifier.weight(1f), variant = HkButtonVariant.Secondary)
                HkButton("Share", {}, Modifier.weight(1f))
            }
        }
    }
}
