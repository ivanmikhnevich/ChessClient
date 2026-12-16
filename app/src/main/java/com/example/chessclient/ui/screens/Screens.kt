package com.example.chessclient.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.chessclient.domain.model.*
import com.example.chessclient.ui.components.AppBackground
import com.example.chessclient.ui.components.AppHeader
import com.example.chessclient.ui.components.AppTextField
import com.example.chessclient.ui.components.AvatarBadge
import com.example.chessclient.ui.components.ChessBoardView
import com.example.chessclient.ui.components.ChoiceRow
import com.example.chessclient.ui.components.GhostButton
import com.example.chessclient.ui.components.GlassCard
import com.example.chessclient.ui.components.GradientButton
import com.example.chessclient.ui.components.GradientText
import com.example.chessclient.ui.components.MessageInput
import com.example.chessclient.ui.components.PieceGlyph
import com.example.chessclient.ui.components.PillButton
import com.example.chessclient.ui.components.PulsingDot
import com.example.chessclient.ui.components.SectionLabel
import com.example.chessclient.ui.components.StaggerIn
import com.example.chessclient.ui.components.StatusPill
import com.example.chessclient.ui.components.boardThemeTitles
import com.example.chessclient.ui.components.boardThemes
import com.example.chessclient.ui.components.pressable
import com.example.chessclient.ui.nav.Routes
import com.example.chessclient.ui.theme.chess
import com.example.chessclient.ui.vm.*
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Side
import kotlinx.coroutines.delay
import kotlin.math.sin

// ───────────────────────── Home ───────────────────────────────

@Composable
fun HomeScreen(nav: NavHostController, vm: HomeViewModel = hiltViewModel()) {
    val auth by vm.authState.collectAsStateWithLifecycle()
    val hasActive by vm.hasActiveGames.collectAsStateWithLifecycle()
    val c = MaterialTheme.chess
    val locked = auth is AuthState.Guest || auth is AuthState.LoggedOut

    AppBackground {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp))
            StaggerIn(0) { HeroLogo() }
            Spacer(Modifier.height(32.dp))

            StaggerIn(1, Modifier.fillMaxWidth()) {
                GradientButton(
                    text = "Новая игра",
                    onClick = { nav.navigate(Routes.SETUP) },
                    modifier = Modifier.fillMaxWidth(),
                    leading = "♟\uFE0E"
                )
            }
            AnimatedVisibility(visible = hasActive) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    GhostButton(
                        text = "Продолжить партию",
                        onClick = { /* TODO: список активных */ },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            StaggerIn(2, Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MenuTile("💬", "Чаты" + if (locked) " 🔒" else "", Modifier.weight(1f)) { nav.navigate(Routes.CHATS) }
                    MenuTile("⚙️", "Настройки", Modifier.weight(1f)) { nav.navigate(Routes.SETTINGS) }
                }
            }
            Spacer(Modifier.height(12.dp))
            StaggerIn(3, Modifier.fillMaxWidth()) {
                GlassCard(Modifier.fillMaxWidth(), onClick = { nav.navigate(Routes.AUTH) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge("♚\uFE0E", size = 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            if (locked) "Войти / Регистрация" else "Профиль",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text("›", fontSize = 26.sp, color = c.muted)
                    }
                }
            }
            Spacer(Modifier.height(36.dp))
            Text(
                "♜ ♞ ♝ ♛ ♚ ♝ ♞ ♜".replace(" ", "\uFE0E "),
                color = c.muted.copy(alpha = 0.45f),
                fontSize = 22.sp,
                letterSpacing = 4.sp
            )
        }
    }
}

@Composable
private fun HeroLogo() {
    val c = MaterialTheme.chess
    val t = rememberInfiniteTransition()
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse))
    val bob by t.animateFloat(-4f, 4f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        val s = 0.85f + 0.2f * pulse
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + 0.35f * (1f - pulse)
                    }
                    .background(Brush.radialGradient(listOf(c.glow, Color.Transparent)), CircleShape)
            )
            Box(
                Modifier
                    .size(104.dp)
                    .graphicsLayer { translationY = bob }
                    .clip(CircleShape)
                    .background(c.accentBrush),
                contentAlignment = Alignment.Center
            ) {
                Text("♞\uFE0E", fontSize = 58.sp, color = c.onAccent)
            }
        }
        Spacer(Modifier.height(8.dp))
        GradientText("Chess MVP", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text("Шахматы с друзьями и ботом", color = c.muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun MenuTile(emoji: String, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassCard(modifier, onClick = onClick) {
        Text(emoji, fontSize = 28.sp)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ─────────────────────── GameSetup ────────────────────────────

@Composable
fun GameSetupScreen(nav: NavHostController, vm: GameSetupViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val guest by vm.isGuest.collectAsStateWithLifecycle(false)
    val c = MaterialTheme.chess

    LaunchedEffect(s.createdGameId) {
        val id = s.createdGameId ?: return@LaunchedEffect
        when {
            s.createdMode == GameMode.NETWORK && s.createdWaiting -> nav.navigate(Routes.lobby(id))
            s.createdMode == GameMode.NETWORK -> nav.navigate(Routes.board(id, "NETWORK"))
            else -> nav.navigate(Routes.board(id, "LOCAL"))
        }
        vm.onNavigated()
    }

    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            AppHeader("Новая игра", onBack = { nav.popBackStack() })
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StaggerIn(0, Modifier.fillMaxWidth()) {
                    SetupSection("Режим") {
                        ChoiceRow(
                            options = listOf(GameMode.LOCAL_BOT, GameMode.LOCAL, GameMode.NETWORK).map { m ->
                                m to when (m) {
                                    GameMode.LOCAL_BOT -> "🤖 С ботом"
                                    GameMode.LOCAL -> "📱 Вдвоём"
                                    GameMode.NETWORK -> "🌐 По сети"
                                }
                            },
                            selected = s.mode,
                            onSelect = { m -> vm.update { it.copy(mode = m) } }
                        )
                    }
                }

// цвет не нужен, если двое играют на одном устройстве
                AnimatedVisibility(visible = s.mode != GameMode.LOCAL) {
                    SetupSection("Ваш цвет") {
                        ChoiceRow(
                            options = ColorChoice.entries.map { ch ->
                                ch to when (ch) {
                                    ColorChoice.WHITE -> "⚪ Белые"
                                    ColorChoice.BLACK -> "⚫ Чёрные"
                                    ColorChoice.RANDOM -> "🎲 Случайно"
                                }
                            },
                            selected = s.color,
                            onSelect = { ch -> vm.update { it.copy(color = ch) } }
                        )
                    }
                }

                AnimatedVisibility(visible = s.mode == GameMode.LOCAL_BOT) {
                    SetupSection("Уровень бота") {
                        ChoiceRow(
                            options = BotLevel.entries.map { l ->
                                l to when (l) {
                                    BotLevel.EASY -> "🌱 Лёгкий"
                                    BotLevel.MEDIUM -> "⚡ Средний"
                                    BotLevel.HARD -> "🔥 Сложный"
                                }
                            },
                            selected = s.botLevel,
                            onSelect = { l -> vm.update { it.copy(botLevel = l) } }
                        )
                    }
                }

                AnimatedVisibility(visible = s.mode == GameMode.NETWORK) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SetupSection("Соперник") {
                            ChoiceRow(
                                options = OpponentType.entries.map { o ->
                                    o to (if (o == OpponentType.BOT) "🤖 Бот на сервере" else "👤 Человек онлайн")
                                },
                                selected = s.opponent,
                                onSelect = { o -> vm.update { it.copy(opponent = o) } }
                            )
                        }
                        SetupSection("Контроль времени (опционально)") {
                            ChoiceRow<String?>(
                                options = listOf<String?>(null, "300", "600", "1800").map { tc ->
                                    tc to (tc?.let { "${it.toInt() / 60} мин" } ?: "∞ Без")
                                },
                                selected = s.timeControl,
                                onSelect = { tc -> vm.update { it.copy(timeControl = tc) } }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            Column(Modifier.padding(16.dp)) {
                AnimatedVisibility(visible = s.error != null) {
                    Text(s.error ?: "", color = c.danger, modifier = Modifier.padding(bottom = 10.dp))
                }
                GradientButton(
                    text = if (s.loading) "Создание…" else "Начать",
                    onClick = { vm.create() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !s.loading,
                    loading = s.loading,
                    leading = "▶"
                )
            }
        }
    }
}

@Composable
private fun SetupSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        SectionLabel(title)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

// ───────────────────────── Lobby ──────────────────────────────

@Composable
fun LobbyScreen(nav: NavHostController, gameId: String, vm: LobbyViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    val c = MaterialTheme.chess
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(gameId) { vm.init(gameId) }
    LaunchedEffect(s.joined) { if (s.joined) nav.navigate(Routes.board(gameId, "NETWORK")) }
    LaunchedEffect(s.cancelled) { if (s.cancelled) nav.popBackStack() }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            AppHeader("Лобби")
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Crossfade(targetState = s.waiting) { waiting -> if (waiting) RadarPulse() else FoundBadge() }
                Text(
                    if (s.waiting) "Ожидание соперника…" else "Соперник найден!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                s.inviteCode?.let { code ->
                    StaggerIn(0, Modifier.fillMaxWidth()) {
                        GlassCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                SectionLabel("Код приглашения")
                                Spacer(Modifier.height(8.dp))
                                GradientText(
                                    code,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 6.sp
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(16.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GhostButton(
                                        text = if (copied) "Скопировано ✓" else "Копировать",
                                        onClick = {
                                            clip.setText(AnnotatedString(code))
                                            copied = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    GradientButton(
                                        text = "Поделиться",
                                        onClick = {
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "chessmvp://join/$code")
                                            }
                                            ctx.startActivity(Intent.createChooser(send, "Пригласить"))
                                        },
                                        modifier = Modifier.weight(1f),
                                        height = 52.dp
                                    )
                                }
                            }
                        }
                    }
                }
                s.error?.let { Text(it, color = c.danger) }
            }
            Box(Modifier.padding(16.dp)) {
                GhostButton("Отмена", onClick = { vm.cancel() }, modifier = Modifier.fillMaxWidth(), danger = true)
            }
        }
    }
}

@Composable
private fun RadarPulse() {
    val c = MaterialTheme.chess
    val t = rememberInfiniteTransition()
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)))
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2
            for (i in 0..2) {
                val p = (phase + i / 3f) % 1f
                drawCircle(
                    color = c.accentStart.copy(alpha = (1f - p) * 0.55f),
                    radius = maxR * (0.35f + 0.65f * p),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
        Box(Modifier.size(92.dp).clip(CircleShape).background(c.accentBrush), contentAlignment = Alignment.Center) {
            Text("♞\uFE0E", fontSize = 48.sp, color = c.onAccent)
        }
    }
}

@Composable
private fun FoundBadge() {
    val c = MaterialTheme.chess
    val scale = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f)) }
    Box(
        Modifier
            .size(140.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c.success, c.success.copy(alpha = 0.65f)))),
        contentAlignment = Alignment.Center
    ) {
        Text("✓", fontSize = 64.sp, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

// ───────────────────────── Board ──────────────────────────────

@Composable
fun BoardScreen(nav: NavHostController, gameId: String, mode: String, vm: BoardViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsStateWithLifecycle()
    val settingsVm: SettingsViewModel = hiltViewModel()
    val uiSettings by settingsVm.uiSettings.collectAsStateWithLifecycle()
    val board = remember { Board() }
    val c = MaterialTheme.chess
    LaunchedEffect(gameId) { vm.init(gameId, mode) }

    board.loadFromFen(s.fen)

    LaunchedEffect(s.finished) {
        if (s.finished) nav.navigate(Routes.result(gameId, vm.pgn(), s.resultReason ?: "", s.resultWinner?.name))
    }

    if (s.pendingPromotion != null) {
        PromotionDialog(
            isWhite = board.sideToMove == Side.WHITE,
            onChoose = { vm.onPromotionChosen(it) }
        )
    }

    val myWhite = s.myColor == PieceColor.WHITE

    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            AppHeader("Партия") {
                AnimatedVisibility(visible = s.connectionLost) {
                    StatusPill("⚠ Нет связи", c.danger, Modifier.padding(end = 8.dp))
                }
                if (mode == "NETWORK") {
                    PillButton("💬 Чат", onClick = { vm.createChat { nav.navigate(Routes.chat(it)) } })
                }
            }

            PlayerBar(
                name = "Соперник",
                isWhite = !myWhite,
                active = !s.isMyTurn && !s.finished,
                activeText = "Ход соперника"
            )
            ChessBoardView(
                board = board,
                selected = s.selected,
                legalTargets = s.legalTargets,
                lastMove = s.lastMove,
                boardTheme = boardThemes[uiSettings.boardTheme] ?: boardThemes["brown"]!!,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                flipped = !myWhite
            ) { vm.onSquareClick(it) }
            PlayerBar(
                name = "Вы",
                isWhite = myWhite,
                active = s.isMyTurn && !s.finished,
                activeText = "Ваш ход"
            )

            AnimatedVisibility(visible = s.error != null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.error ?: "", color = c.danger, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    PillButton("Повторить", onClick = { s.selected?.let { sq -> vm.onSquareClick(sq) } })
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionTile("🏳", "Сдаться", danger = true, modifier = Modifier.weight(1f)) {
                    vm.resign(); nav.popBackStack()
                }
                ActionTile("🤝", "Ничья", modifier = Modifier.weight(1f)) { vm.offerDraw() }
                ActionTile("🚪", "Выйти", modifier = Modifier.weight(1f)) {
                    vm.leave(); nav.navigate(Routes.HOME)
                }
            }

            MovesPanel(
                moves = s.moves,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp).padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun PlayerBar(name: String, isWhite: Boolean, active: Boolean, activeText: String) {
    val c = MaterialTheme.chess
    val border by animateColorAsState(if (active) c.accentStart else c.cardBorder, tween(300))
    val glow by animateFloatAsState(if (active) 0.16f else 0f, tween(300))
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(shape)
            .background(c.cardBrush)
            .background(c.accentStart.copy(alpha = glow))
            .border(1.5.dp, border, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isWhite) Color(0xFFFFF6E2) else Color(0xFF241A10))
                .border(1.dp, c.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "♚\uFE0E",
                fontSize = 20.sp,
                color = if (isWhite) Color(0xFF2A1D10) else Color(0xFFF3EBDD)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(if (isWhite) "Белые" else "Чёрные", style = MaterialTheme.typography.labelSmall, color = c.muted)
        }
        AnimatedVisibility(visible = active) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulsingDot(c.accentStart)
                Spacer(Modifier.width(8.dp))
                Text(activeText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ActionTile(
    emoji: String,
    label: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val c = MaterialTheme.chess
    GlassCard(modifier, onClick = onClick, padding = 10.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 20.sp)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (danger) c.danger else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MovesPanel(moves: List<String>, modifier: Modifier = Modifier) {
    val c = MaterialTheme.chess
    val pairs = moves.chunked(2)
    val listState = rememberLazyListState()
    LaunchedEffect(moves.size) {
        if (pairs.isNotEmpty()) listState.animateScrollToItem(pairs.lastIndex)
    }
    GlassCard(modifier.fillMaxWidth(), padding = 12.dp) {
        SectionLabel("Ходы")
        Spacer(Modifier.height(4.dp))
        if (pairs.isEmpty()) {
            Text("Ходов пока нет", color = c.muted, style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f)) {
                itemsIndexed(pairs) { i, pair ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}.", modifier = Modifier.width(34.dp), color = c.muted, style = MaterialTheme.typography.bodyMedium)
                        for (j in 0..1) {
                            val san = pair.getOrNull(j)
                            val isLast = san != null && i * 2 + j == moves.lastIndex
                            Box(
                                Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isLast) c.accentStart.copy(alpha = 0.22f) else Color.Transparent)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    san ?: "",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotionDialog(isWhite: Boolean, onChoose: (PieceType?) -> Unit) {
    val c = MaterialTheme.chess
    val shape = RoundedCornerShape(24.dp)
    Dialog(onDismissRequest = { onChoose(null) }) {
        Column(
            Modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .background(c.cardBrush)
                .border(1.dp, c.borderBrush, shape)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Превращение пешки", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text("Выберите фигуру", color = c.muted)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    PieceType.QUEEN to "Ферзь",
                    PieceType.ROOK to "Ладья",
                    PieceType.BISHOP to "Слон",
                    PieceType.KNIGHT to "Конь"
                ).forEach { (pt, name) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .pressable(RoundedCornerShape(14.dp), true) { onChoose(pt) }
                            .background(Brush.linearGradient(listOf(Color(0xFFB58863), Color(0xFF7A4F2E))))
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PieceGlyph(pt, isWhite, 36.sp)
                        Text(name, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFF6E2))
                    }
                }
            }
        }
    }
}

// ──────────────────────── Result ──────────────────────────────

@Composable
fun ResultScreen(nav: NavHostController, pgn: String, reason: String, winner: String?) {
    val c = MaterialTheme.chess
    val clip = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }
    val decisive = !winner.isNullOrEmpty()
    val title = when (winner) {
        null, "" -> "Ничья"
        "WHITE" -> "Победа белых"
        else -> "Победа чёрных"
    }

    val badge = remember { Animatable(0f) }
    LaunchedEffect(Unit) { badge.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 260f)) }

    AppBackground {
        if (decisive) Confetti()
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        scaleX = badge.value
                        scaleY = badge.value
                    }
                    .clip(CircleShape)
                    .background(c.accentBrush),
                contentAlignment = Alignment.Center
            ) {
                Text(if (decisive) "🏆" else "🤝", fontSize = 58.sp)
            }
            Spacer(Modifier.height(20.dp))
            StaggerIn(1) {
                GradientText(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            }
            val reasonText = reasonLabel(reason)
            if (reasonText.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                StaggerIn(2) { StatusPill("Причина: $reasonText", MaterialTheme.colorScheme.primary) }
            }
            Spacer(Modifier.height(24.dp))
            if (pgn.isNotBlank()) {
                StaggerIn(3, Modifier.fillMaxWidth()) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("PGN", Modifier.weight(1f))
                            Text(
                                if (copied) "Скопировано ✓" else "Копировать",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier
                                    .pressable(RoundedCornerShape(8.dp), true) {
                                        clip.setText(AnnotatedString(pgn))
                                        copied = true
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            pgn,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            StaggerIn(4, Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GradientButton(
                        text = "Реванш",
                        onClick = { nav.navigate(Routes.SETUP) },
                        modifier = Modifier.fillMaxWidth(),
                        leading = "⟲"
                    )
                    GhostButton(
                        text = "На главную",
                        onClick = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun reasonLabel(reason: String): String = when (reason.lowercase()) {
    "" -> ""
    "checkmate" -> "мат"
    "resign", "resignation" -> "сдача"
    "draw" -> "ничья"
    "stalemate" -> "пат"
    "timeout" -> "время вышло"
    else -> reason
}

private class ConfettiBit(val x: Float, val phase: Float, val speed: Int, val angle: Float)

@Composable
private fun Confetti() {
    val c = MaterialTheme.chess
    val t = rememberInfiniteTransition()
    val p = t.animateFloat(0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing)))
    val palette = listOf(c.accentStart, c.accentEnd, Color(0xFF7FC97F), Color(0xFFE57373), Color(0xFF64B5F6))
    val bits = remember {
        List(36) { i ->
            val r = kotlin.random.Random(i * 7919L + 13)
            ConfettiBit(r.nextFloat(), r.nextFloat(), 1 + r.nextInt(2), r.nextFloat() * 360f)
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        bits.forEachIndexed { i, b ->
            val prog = (p.value * b.speed + b.phase) % 1f
            val x = b.x * size.width + sin((prog * 6f + i).toDouble()).toFloat() * 24f
            val y = prog * (size.height + 40f) - 20f
            rotate(degrees = b.angle + prog * 540f, pivot = Offset(x, y)) {
                drawRect(
                    color = palette[i % palette.size].copy(alpha = 0.85f),
                    topLeft = Offset(x - 6f, y - 3f),
                    size = Size(12f, 6f)
                )
            }
        }
    }
}

// ─────────────────────── ChatList ─────────────────────────────

@Composable
fun ChatListScreen(nav: NavHostController, vm: ChatListViewModel = hiltViewModel()) {
    val chats by vm.chats.collectAsStateWithLifecycle()
    val isGuest by vm.isGuest.collectAsStateWithLifecycle(false)
    val c = MaterialTheme.chess

    if (isGuest) {
        LockedState(
            title = "Чаты",
            message = "Чаты доступны только авторизованным пользователям",
            onLogin = { nav.navigate(Routes.AUTH) },
            onBack = { nav.popBackStack() }
        )
        return
    }

    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            AppHeader("Чаты", onBack = { nav.popBackStack() })
            if (chats.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("💬", fontSize = 56.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Чатов пока нет", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Сыграйте партию по сети и откройте чат с соперником",
                        color = c.muted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(chats, key = { _, item -> item.chatId }) { index, chat ->
                        StaggerIn(minOf(index, 6), Modifier.fillMaxWidth()) {
                            GlassCard(Modifier.fillMaxWidth(), onClick = { nav.navigate(Routes.chat(chat.chatId)) }, padding = 14.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarBadge(chat.title.firstOrNull()?.uppercase() ?: "?")
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            chat.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            chat.lastMessageText ?: "",
                                            color = c.muted,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (chat.unreadCount > 0) {
                                        Spacer(Modifier.width(10.dp))
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(c.accentBrush)
                                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                        ) {
                                            Text("${chat.unreadCount}", color = c.onAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedState(title: String, message: String, onLogin: () -> Unit, onBack: () -> Unit) {
    val c = MaterialTheme.chess
    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            AppHeader(title, onBack = onBack)
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                StaggerIn(0) { Text("🔒", fontSize = 56.sp) }
                Spacer(Modifier.height(16.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text("Войдите в аккаунт, чтобы продолжить", color = c.muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                GradientButton("Войти / Регистрация", onClick = onLogin, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ───────────────────────── Chat ───────────────────────────────

@Composable
fun ChatScreen(nav: NavHostController, chatId: String, vm: ChatViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsStateWithLifecycle()
    val isGuest by vm.isGuest.collectAsStateWithLifecycle(false)
    var input by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val c = MaterialTheme.chess
    val listState = rememberLazyListState()
    LaunchedEffect(chatId) { vm.init(chatId) }
    // прокрутка вниз только когда изменилось последнее сообщение (а не при подгрузке истории)
    LaunchedEffect(s.messages.lastOrNull()?.localId) {
        if (s.messages.isNotEmpty()) listState.animateScrollToItem(s.messages.size)
    }

    if (isGuest || s.guestBlocked) {
        LockedState(
            title = "Чат",
            message = "Зарегистрируйтесь, чтобы пользоваться чатами",
            onLogin = { nav.navigate(Routes.AUTH) },
            onBack = { nav.popBackStack() }
        )
        return
    }

    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            AppHeader("Чат", onBack = { nav.popBackStack() })
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "Загрузить ещё",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .pressable(RoundedCornerShape(50), true) { vm.loadMore() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                items(s.messages, key = { it.localId }) { m ->
                    val out = m.isOutgoing
                    val bubbleShape = RoundedCornerShape(
                        topStart = 18.dp, topEnd = 18.dp,
                        bottomStart = if (out) 18.dp else 4.dp,
                        bottomEnd = if (out) 4.dp else 18.dp
                    )
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (out) Alignment.End else Alignment.Start) {
                        Column(
                            Modifier
                                .widthIn(max = 300.dp)
                                .clip(bubbleShape)
                                .background(if (out) c.accentBrush else c.cardBrush)
                                .then(if (out) Modifier else Modifier.border(1.dp, c.borderBrush, bubbleShape))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            val textColor = if (out) c.onAccent else MaterialTheme.colorScheme.onSurface
                            m.text?.let { Text(it, color = textColor) }
                            m.attachmentId?.let {
                                Text("📎 вложение", style = MaterialTheme.typography.labelSmall, color = textColor) // TODO: Coil + авторизация
                            }
                        }
                        when (m.status) {
                            MessageStatus.PENDING, MessageStatus.SENDING ->
                                Text("отправка…", style = MaterialTheme.typography.labelSmall, color = c.muted, modifier = Modifier.padding(horizontal = 6.dp))
                            MessageStatus.FAILED -> Text(
                                "ошибка · повторить",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.danger,
                                modifier = Modifier
                                    .pressable(RoundedCornerShape(8.dp), true) {
                                        vm.retry(m.localId); vm.enqueueWorker(ctx)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                            else -> {}
                        }
                    }
                }
            }
            s.error?.let { Text(it, color = c.danger, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .pressable(CircleShape, true) { /* TODO: выбор изображения из галереи */ }
                        .background(c.track),
                    contentAlignment = Alignment.Center
                ) { Text("📎", fontSize = 20.sp) }
                Spacer(Modifier.width(8.dp))
                MessageInput(input, { input = it }, "Сообщение", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                val canSend = input.isNotBlank()
                val sendAlpha by animateFloatAsState(if (canSend) 1f else 0.45f, tween(200))
                Box(
                    Modifier
                        .size(48.dp)
                        .graphicsLayer { alpha = sendAlpha }
                        .pressable(CircleShape, canSend) {
                            if (input.isNotBlank()) { vm.send(input.trim()); input = "" }
                        }
                        .background(c.accentBrush),
                    contentAlignment = Alignment.Center
                ) { Text("➤", color = c.onAccent, fontSize = 20.sp) }
            }
        }
    }
}

// ───────────────────────── Auth ───────────────────────────────

@Composable
fun AuthScreen(nav: NavHostController, vm: AuthViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsStateWithLifecycle()
    val c = MaterialTheme.chess
    LaunchedEffect(s.success) { if (s.success) nav.popBackStack() }

    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            AppHeader("Аккаунт", onBack = { nav.popBackStack() })
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(8.dp))
                AvatarBadge("♚\uFE0E", size = 76.dp)
                Spacer(Modifier.height(12.dp))
                Crossfade(targetState = s.isRegister) { reg ->
                    GradientText(if (reg) "Регистрация" else "Вход", textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(20.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    AppTextField(
                        value = s.email,
                        onValueChange = { v -> vm.update { st -> st.copy(email = v) } },
                        label = "Email",
                        keyboardType = KeyboardType.Email
                    )
                    Spacer(Modifier.height(14.dp))
                    AppTextField(
                        value = s.password,
                        onValueChange = { v -> vm.update { st -> st.copy(password = v) } },
                        label = "Пароль",
                        isPassword = true
                    )
                    AnimatedVisibility(visible = s.isRegister) {
                        Column {
                            Spacer(Modifier.height(14.dp))
                            AppTextField(
                                value = s.nickname,
                                onValueChange = { v -> vm.update { st -> st.copy(nickname = v) } },
                                label = "Ник"
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = s.error != null) {
                    Text(s.error ?: "", color = c.danger, modifier = Modifier.padding(top = 12.dp))
                }
                Spacer(Modifier.height(20.dp))
                GradientButton(
                    text = if (s.isRegister) "Зарегистрироваться" else "Войти",
                    onClick = { vm.submit() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !s.loading,
                    loading = s.loading
                )
                Spacer(Modifier.height(8.dp))
                LinkText(if (s.isRegister) "Уже есть аккаунт? Войти" else "Нет аккаунта? Регистрация") {
                    vm.update { it.copy(isRegister = !it.isRegister) }
                }
                GhostButton("Продолжить как гость", onClick = { vm.guest() }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LinkText("Выйти", color = c.danger) { vm.logout() }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun LinkText(text: String, color: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = color,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .pressable(RoundedCornerShape(10.dp), true, onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

// ─────────────────────── Settings ─────────────────────────────

@Composable
fun SettingsScreen(nav: NavHostController, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.uiSettings.collectAsStateWithLifecycle()

    AppBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            AppHeader("Настройки", onBack = { nav.popBackStack() })
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StaggerIn(0, Modifier.fillMaxWidth()) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        SectionLabel("Оформление")
                        Spacer(Modifier.height(6.dp))
                        SettingSwitch("🌙", "Тёмная тема", s.darkTheme) { v ->
                            vm.update { it[booleanPreferencesKey("dark")] = v }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Оформление доски", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            boardThemes.forEach { (key, colors) ->
                                BoardThemeSwatch(
                                    title = boardThemeTitles[key] ?: key,
                                    light = colors.first,
                                    dark = colors.second,
                                    selected = s.boardTheme == key
                                ) { vm.update { it[stringPreferencesKey("board_theme")] = key } }
                            }
                        }
                    }
                }
                StaggerIn(1, Modifier.fillMaxWidth()) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        SectionLabel("Игра")
                        Spacer(Modifier.height(6.dp))
                        SettingSwitch("🔊", "Звук", s.sound) { v ->
                            vm.update { it[booleanPreferencesKey("sound")] = v }
                        }
                        SettingSwitch("✨", "Подсветка ходов", s.highlightMoves) { v ->
                            vm.update { it[booleanPreferencesKey("highlight")] = v }
                        }
                        SettingSwitch("✅", "Подтверждение хода", s.confirmMove) { v ->
                            vm.update { it[booleanPreferencesKey("confirm")] = v }
                        }
                    }
                }
                StaggerIn(2, Modifier.fillMaxWidth()) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        SectionLabel("Язык")
                        Spacer(Modifier.height(10.dp))
                        ChoiceRow(
                            options = listOf("ru" to "Русский", "en" to "English"),
                            selected = s.language,
                            onSelect = { l -> vm.update { it[stringPreferencesKey("lang")] = l } }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SettingSwitch(emoji: String, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = MaterialTheme.chess
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 20.sp)
        Spacer(Modifier.width(12.dp))
        Text(title, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accentEnd,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = c.muted,
                uncheckedTrackColor = c.track,
                uncheckedBorderColor = c.cardBorder
            )
        )
    }
}

@Composable
private fun BoardThemeSwatch(title: String, light: Color, dark: Color, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.chess
    val shape = RoundedCornerShape(14.dp)
    val border by animateColorAsState(if (selected) c.accentStart else Color.Transparent, tween(250))
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, spring(dampingRatio = 0.55f))
    Column(
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            Modifier
                .size(68.dp)
                .pressable(shape, true, onClick)
                .border(2.5.dp, border, shape)
        ) {
            val cell = size.width / 4f
            for (r in 0..3) for (f in 0..3) {
                drawRect(
                    color = if ((r + f) % 2 == 0) light else dark,
                    topLeft = Offset(f * cell, r * cell),
                    size = Size(cell + 0.5f, cell + 0.5f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else c.muted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
