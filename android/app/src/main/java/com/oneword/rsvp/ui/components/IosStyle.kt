package com.oneword.rsvp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneword.rsvp.ui.theme.CardColor

/** Título grande à esquerda, como o "large title" do iOS, com ações à direita. */
@Composable
fun LargeTitle(text: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

/** Seção de lista agrupada: título pequeno em caixa alta, cartão arredondado e rodapé opcional. */
@Composable
fun GroupedSection(
    title: String?,
    modifier: Modifier = Modifier,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        if (title != null) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
            )
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardColor), content = content)
        if (footer != null) {
            Text(
                footer,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
            )
        }
    }
}

/** Linha de lista agrupada com ícone em quadrado colorido. */
@Composable
fun GroupedRow(
    icon: ImageVector?,
    iconTint: Color,
    label: String,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(iconTint),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, color = labelColor, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Divisória recuada entre linhas de uma seção agrupada. */
@Composable
fun GroupedDivider(inset: Boolean = true) {
    HorizontalDivider(
        Modifier.padding(start = if (inset) 56.dp else 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** Barra de progresso fina em cápsula. */
@Composable
fun ThinProgress(progress: Float, color: Color, modifier: Modifier = Modifier, height: Int = 4) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier.fillMaxWidth().height(height.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (fraction > 0f) {
            Box(Modifier.fillMaxWidth(fraction).height(height.dp).clip(CircleShape).background(color))
        }
    }
}

/** Selo em cápsula com fundo translúcido da própria cor. */
@Composable
fun Pill(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        color = color,
        modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** Espaço vertical padrão entre seções. */
@Composable
fun SectionGap() = Spacer(Modifier.height(24.dp).width(1.dp))

/** Slider fino com botão branco redondo, como o do iOS. Toque ou arraste para mudar. */
@Composable
fun IosSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    val span = valueRange.endInclusive - valueRange.start
    val fraction = if (span > 0f) ((value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
    val latestChange by rememberUpdatedState(onValueChange)
    val latestFinish by rememberUpdatedState(onValueChangeFinished)
    val thumb = 26.dp
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(
        modifier.fillMaxWidth().height(44.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                setProgress { target ->
                    latestChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                    latestFinish?.invoke()
                    true
                }
            }
            .pointerInput(valueRange, rtl) {
                val half = thumb.toPx() / 2
                fun valueAt(x: Float) = sliderValueAt(x, size.width.toFloat(), half, valueRange, rtl)
                detectTapGestures { offset ->
                    latestChange(valueAt(offset.x))
                    latestFinish?.invoke()
                }
            }
            .pointerInput(valueRange, rtl) {
                val half = thumb.toPx() / 2
                fun valueAt(x: Float) = sliderValueAt(x, size.width.toFloat(), half, valueRange, rtl)
                detectHorizontalDragGestures(
                    onDragStart = { latestChange(valueAt(it.x)) },
                    onDragEnd = { latestFinish?.invoke() },
                    onDragCancel = { latestFinish?.invoke() },
                ) { change, _ -> latestChange(valueAt(change.position.x)) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        ThinProgress(fraction, accent, Modifier.padding(horizontal = thumb / 2))
        Box(
            Modifier.offset(x = (maxWidth - thumb) * fraction).size(thumb)
                .shadow(3.dp, CircleShape).background(Color.White, CircleShape),
        )
    }
}

/** Valor do slider no ponto [x] de um trilho de largura [width] recuado [inset] de cada lado; em RTL o início fica à direita. */
internal fun sliderValueAt(
    x: Float,
    width: Float,
    inset: Float,
    range: ClosedFloatingPointRange<Float>,
    rtl: Boolean,
): Float {
    val usable = (width - 2 * inset).coerceAtLeast(1f)
    val f = ((x - inset) / usable).coerceIn(0f, 1f)
    val fraction = if (rtl) 1f - f else f
    return range.start + fraction * (range.endInclusive - range.start)
}
