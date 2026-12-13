package com.quenan.duji.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.emptyState(
    title: Int,
    description: Int,
    icon: VariableSymbol,
    actionLabel: Int? = null,
    onAction: (() -> Unit)? = null,
) {
    item(key = "empty_state", contentType = "empty_state") {
        Column(
            modifier = Modifier.fillMaxWidth().fillParentMaxHeight(0.75f)
                .padding(horizontal = UiSpacing.pageHorizontal, vertical = UiSpacing.section),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(88.dp)
                    .squircleBackground(MiuixTheme.colorScheme.primary.copy(alpha = 0.08f), 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = remember(icon) { icon.toImageVector() },
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(UiSpacing.section))
            Text(
                text = stringResource(title),
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(UiSpacing.inlineGap))
            Text(
                text = stringResource(description),
                modifier = Modifier.widthIn(max = 280.dp),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(UiSpacing.section))
                TextButton(text = stringResource(actionLabel), onClick = onAction)
            }
        }
    }
}
