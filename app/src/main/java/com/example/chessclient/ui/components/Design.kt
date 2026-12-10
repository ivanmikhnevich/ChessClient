package com.example.chessclient.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chessclient.ui.theme.chess

// ───────────────────────── Фон ─────────────────────────

/** Градиентный фон с медленно «плывущими» световыми пятнами. Читает анимацию только в фазе отрисовки. */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = MaterialTheme.chess
    val t = rememberInfiniteTransition()
    val drift = t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse)
    )
    Box(
        modifier
            .fillMaxSize()
            .background(c.backgroundBrush)
            .drawBehind {
                val w = size.width
                val h = size.height
                val d = drift.value
                val r1 = w * 0.95f
                val c1 = Offset(w * (0.10f + 0.35f * d), h * (0.10f + 0.05f * d))
                drawCircle(
                    brush = Brush.radialGradient(listOf(c.glow.copy(alpha = if (c.isDark) 0.22f else 0.30f), Color.Transparent), center = c1, radius = r1),
                    radius = r1,
                    center = c1
                )
                val r2 = w * 0.85f
                val c2 = Offset(w * (0.95f - 0.35f * d), h * (0.92f - 0.06f * d))
                drawCircle(
                    brush = Brush.radialGradient(listOf(c.accentEnd.copy(alpha = if (c.isDark) 0.20f else 0.18f), Color.Transparent), center = c2, radius = r2),
                    radius = r2,
                    center = c2
                )
            },
        content = content
    )
}

// ───────────────────────── Анимации ─────────────────────────

/** Плавное появление снизу с задержкой по индексу (каскад). */
@Composable
fun StaggerIn(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = state,
        modifier = modifier,
        enter = fadeIn(tween(420, delayMillis = index * 70)) +
                slideInVertically(tween(480, delayMillis = index * 70, easing = FastOutSlowInEasing)) { it / 5 }
    ) { content() }
}

/** Нажатие с «пружинкой»: лёгкое уменьшение + клик без ripple (форма обрезается по [shape]). */
@Composable
fun Modifier.pressable(shape: Shape, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) 0.96f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 600f)
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun PulsingDot(color: Color, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    val t = rememberInfiniteTransition()
    val s by t.animateFloat(0.7f, 1.25f, infiniteRepeatable(tween(800), RepeatMode.Reverse))
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(color)
    )
}

// ───────────────────────── Карточки и кнопки ─────────────────────────

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.chess
    val shape = RoundedCornerShape(22.dp)
    val base = if (onClick != null) modifier.pressable(shape, true, onClick) else modifier.clip(shape)
    Column(
        base
            .background(c.cardBrush)
            .border(1.dp, c.borderBrush, shape)
            .padding(padding),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leading: String? = null,
    height: Dp = 56.dp
) {
    val c = MaterialTheme.chess
    val shape = RoundedCornerShape(18.dp)
    val brush = if (enabled) c.accentBrush
    else Brush.linearGradient(listOf(c.muted.copy(alpha = 0.40f), c.muted.copy(alpha = 0.28f)))
    Box(
        modifier
            .height(height)
            .pressable(shape, enabled && !loading, onClick)
            .background(brush)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.Transparent))),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.onAccent)
            else if (leading != null) Text(leading, fontSize = 20.sp, color = c.onAccent)
            Text(text, color = c.onAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    enabled: Boolean = true
) {
    val c = MaterialTheme.chess
    val shape = RoundedCornerShape(18.dp)
    val tint = if (danger) c.danger else MaterialTheme.colorScheme.primary
    Box(
        modifier
            .height(52.dp)
            .pressable(shape, enabled, onClick)
            .background(tint.copy(alpha = 0.08f))
            .border(1.5.dp, tint.copy(alpha = if (enabled) 0.55f else 0.25f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = tint.copy(alpha = if (enabled) 1f else 0.5f),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.chess
    Box(
        modifier
            .pressable(RoundedCornerShape(50), true, onClick)
            .background(c.accentBrush)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = c.onAccent, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.5f), shape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AvatarBadge(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    brush: Brush = MaterialTheme.chess.accentBrush
) {
    Box(modifier.size(size).clip(CircleShape).background(brush), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.chess.onAccent, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
    }
}

// ───────────────────────── Шапка и подписи ─────────────────────────

@Composable
fun AppHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val c = MaterialTheme.chess
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                Modifier
                    .size(42.dp)
                    .pressable(CircleShape, true, onBack)
                    .background(c.cardBrush)
                    .border(1.dp, c.borderBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("‹", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.chess.muted,
        letterSpacing = 1.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
    )
}

/** Текст с градиентной заливкой (SrcAtop поверх отрисованных глифов). */
@Composable
fun GradientText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    brush: Brush = MaterialTheme.chess.accentBrush,
    textAlign: TextAlign? = null
) {
    Text(
        text,
        style = style.copy(color = Color.White),
        textAlign = textAlign,
        modifier = modifier
            .graphicsLayer(alpha = 0.99f)
            .drawWithContent {
                drawContent()
                drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
            }
    )
}

// ───────────────────────── Выбор / ввод ─────────────────────────

/** Сегментированный переключатель с плавной подсветкой выбранного пункта. */
@Composable
fun <T> ChoiceRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.chess
    val outer = RoundedCornerShape(16.dp)
    val inner = RoundedCornerShape(12.dp)
    Row(
        modifier.fillMaxWidth().clip(outer).background(c.track).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val a by animateFloatAsState(if (on) 1f else 0f, tween(220))
            Box(
                Modifier
                    .weight(1f)
                    .clip(inner)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(value) }
                    .background(Brush.linearGradient(listOf(c.accentStart.copy(alpha = a), c.accentEnd.copy(alpha = a))))
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    color = lerp(MaterialTheme.colorScheme.onSurface, c.onAccent, a),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    val c = MaterialTheme.chess
    var visible by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val f by animateFloatAsState(if (focused) 1f else 0f, tween(200))
    val shape = RoundedCornerShape(16.dp)
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = lerp(c.muted, MaterialTheme.colorScheme.primary, f),
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.track)
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f + 0.85f * f), shape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
                modifier = Modifier.weight(1f).onFocusChanged { focused = it.isFocused }
            )
            if (isPassword) {
                Text(
                    if (visible) "🙈" else "👁",
                    fontSize = 18.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { visible = !visible }
                        .padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
fun MessageInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.chess
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .clip(shape)
            .background(c.track)
            .border(1.dp, c.cardBorder, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) Text(placeholder, color = c.muted)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            maxLines = 4,
            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
