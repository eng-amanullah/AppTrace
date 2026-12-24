package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable status bottom sheet built on [CommonBottomSheet].
 * Prefer [CommonSuccessBottomSheet], [CommonFailedBottomSheet],
 * [CommonErrorBottomSheet], or [CommonWarningBottomSheet] at call sites.
 */
@Composable
fun CommonStatusBottomSheet(
    title: String,
    tone: AppTraceTone,
    icon: ImageVector,
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
    message: String? = null,
    primaryLabel: String = "OK",
    onPrimaryClick: () -> Unit = onDismissRequest,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    useErrorButtonColor: Boolean = false,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val accent = palette.toneFg(tone = tone)
    val accentBg = palette.toneBg(tone = tone)

    CommonBottomSheet(
        title = title,
        subtitle = subtitle,
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(size = 40.dp)
                        .clip(shape = CircleShape)
                        .background(color = accentBg),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(size = 22.dp),
                    )
                }
                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        fontSize = 13.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
            }

            if (extraContent != null) {
                extraContent()
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                if (!secondaryLabel.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onSecondaryClick ?: onDismissRequest,
                        shape = RoundedCornerShape(size = 8.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Text(text = secondaryLabel)
                    }
                }
                Button(
                    onClick = {
                        onPrimaryClick()
                        onDismissRequest()
                    },
                    shape = RoundedCornerShape(size = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (useErrorButtonColor) palette.error else accent,
                        contentColor = palette.onPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(text = primaryLabel)
                }
            }
        }
    }
}

@Composable
fun CommonSuccessBottomSheet(
    title: String,
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
    message: String? = null,
    primaryLabel: String = "Done",
    onPrimaryClick: () -> Unit = onDismissRequest,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    CommonStatusBottomSheet(
        title = title,
        subtitle = subtitle,
        message = message,
        tone = AppTraceTone.SUCCESS,
        icon = Icons.Rounded.CheckCircle,
        palette = palette,
        primaryLabel = primaryLabel,
        onPrimaryClick = onPrimaryClick,
        extraContent = extraContent,
        onDismissRequest = onDismissRequest,
    )
}

@Composable
fun CommonFailedBottomSheet(
    title: String,
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
    message: String? = null,
    primaryLabel: String = "Retry",
    onPrimaryClick: () -> Unit = onDismissRequest,
    secondaryLabel: String? = "Close",
    onSecondaryClick: (() -> Unit)? = onDismissRequest,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    CommonStatusBottomSheet(
        title = title,
        subtitle = subtitle,
        message = message,
        tone = AppTraceTone.ERROR,
        icon = Icons.Rounded.Cancel,
        palette = palette,
        primaryLabel = primaryLabel,
        onPrimaryClick = onPrimaryClick,
        secondaryLabel = secondaryLabel,
        onSecondaryClick = onSecondaryClick,
        useErrorButtonColor = true,
        extraContent = extraContent,
        onDismissRequest = onDismissRequest,
    )
}

@Composable
fun CommonErrorBottomSheet(
    title: String,
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
    message: String? = null,
    primaryLabel: String = "OK",
    onPrimaryClick: () -> Unit = onDismissRequest,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    CommonStatusBottomSheet(
        title = title,
        subtitle = subtitle,
        message = message,
        tone = AppTraceTone.ERROR,
        icon = Icons.Rounded.Error,
        palette = palette,
        primaryLabel = primaryLabel,
        onPrimaryClick = onPrimaryClick,
        secondaryLabel = secondaryLabel,
        onSecondaryClick = onSecondaryClick,
        useErrorButtonColor = true,
        extraContent = extraContent,
        onDismissRequest = onDismissRequest,
    )
}

@Composable
fun CommonWarningBottomSheet(
    title: String,
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
    message: String? = null,
    primaryLabel: String = "Continue",
    onPrimaryClick: () -> Unit = onDismissRequest,
    secondaryLabel: String? = "Cancel",
    onSecondaryClick: (() -> Unit)? = onDismissRequest,
    useErrorButtonColor: Boolean = false,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    CommonStatusBottomSheet(
        title = title,
        subtitle = subtitle,
        message = message,
        tone = AppTraceTone.WARNING,
        icon = Icons.Rounded.WarningAmber,
        palette = palette,
        primaryLabel = primaryLabel,
        onPrimaryClick = onPrimaryClick,
        secondaryLabel = secondaryLabel,
        onSecondaryClick = onSecondaryClick,
        useErrorButtonColor = useErrorButtonColor,
        extraContent = extraContent,
        onDismissRequest = onDismissRequest,
    )
}

@Preview(name = "Warning BottomSheet — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WarningSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonWarningBottomSheet(
            title = "Delete 2 mock rules?",
            message = "This will permanently remove the selected mock rules.",
            primaryLabel = "Delete",
            useErrorButtonColor = true,
            palette = LocalAppTracePalette.current,
            onDismissRequest = {},
        )
    }
}

@Preview(name = "Success BottomSheet — Dark", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun SuccessSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonSuccessBottomSheet(
            title = "Rule Saved",
            message = "Mock rule is ready to intercept future requests.",
            palette = LocalAppTracePalette.current,
            onDismissRequest = {},
        )
    }
}
