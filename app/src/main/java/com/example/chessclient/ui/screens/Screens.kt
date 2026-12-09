package com.example.chessclient.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.chessclient.domain.model.*
import com.example.chessclient.ui.components.ChessBoardView
import com.example.chessclient.ui.components.boardThemes
import com.example.chessclient.ui.nav.Routes
import com.example.chessclient.ui.vm.*
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.PieceType
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

// ───────────────────────── Home ───────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavHostController, vm: HomeViewModel = hiltViewModel()) {
    val auth by vm.authState.collectAsStateWithLifecycle()
    val hasActive by vm.hasActiveGames.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text("Chess MVP") }) }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { nav.navigate(Routes.SETUP) }, modifier = Modifier.fillMaxWidth()) { Text("Новая игра") }
            if (hasActive) Button(onClick = { /* TODO: список активных */ }, modifier = Modifier.fillMaxWidth()) {
                Text("Продолжить партию")
            }
            Button(onClick = { nav.navigate(Routes.CHATS) }, modifier = Modifier.fillMaxWidth()) {
                Text("Чаты" + if (auth is AuthState.Guest || auth is AuthState.LoggedOut) " 🔒" else "")
            }
            Button(onClick = { nav.navigate(Routes.SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("Настройки") }
            Button(
                onClick = { nav.navigate(Routes.AUTH) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (auth is AuthState.LoggedOut || auth is AuthState.Guest) "Войти / Регистрация" else "Профиль") }
        }
    }
}

// ─────────────────────── GameSetup ────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSetupScreen(nav: NavHostController, vm: GameSetupViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val guest by vm.isGuest.collectAsStateWithLifecycle(false)

    LaunchedEffect(s.createdGameId) {
        s.createdGameId?.let { id ->
            if (s.createdAsGuest || s.createdGameId != null) {
                // если сервер вернул WAITING — лобби, иначе доска
                nav.navigate(Routes.board(id, "LOCAL")) // корректируется после создания
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Новая игра") }, navigationIcon = { Text("←", modifier = Modifier.clickable { nav.popBackStack() }.padding(8.dp)) }) }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ваш цвет")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorChoice.entries.forEach { c ->
                    FilterChip(selected = s.color == c, onClick = { vm.update { it.copy(color = c) } }, label = {
                        Text(when (c) { ColorChoice.WHITE -> "Белые"; ColorChoice.BLACK -> "Чёрные"; ColorChoice.RANDOM -> "Случайно" })
                    })
                }
            }
            Text("Соперник")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OpponentType.entries.forEach { o ->
                    FilterChip(selected = s.opponent == o, onClick = { vm.update { it.copy(opponent = o) } },
                        label = { Text(if (o == OpponentType.BOT) "Бот" else "Человек") })
                }
            }
            Text("Режим")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameMode.entries.forEach { m ->
                    FilterChip(selected = s.mode == m, onClick = { vm.update { it.copy(mode = m) } },
                        label = { Text(if (m == GameMode.LOCAL) "Одно устройство" else "Сеть") })
                }
            }
            if (s.opponent == OpponentType.BOT) {
                Text("Уровень бота")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotLevel.entries.forEach { l ->
                        FilterChip(selected = s.botLevel == l, onClick = { vm.update { it.copy(botLevel = l) } },
                            label = { Text(when (l) { BotLevel.EASY -> "Лёгкий"; BotLevel.MEDIUM -> "Средний"; BotLevel.HARD -> "Сложный" }) })
                    }
                }
            }
            Text("Контроль времени (опционально)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf<String?>(null, "300", "600", "1800").forEach { tc ->
                    FilterChip(selected = s.timeControl == tc, onClick = { vm.update { it.copy(timeControl = tc) } },
                        label = { Text(tc?.let { "${it.toInt() / 60} мин" } ?: "Без") })
                }
            }
            s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.create() }, enabled = !s.loading, modifier = Modifier.fillMaxWidth()) {
                Text(if (s.loading) "Создание…" else "Начать")
            }
        }
    }
}

// ───────────────────────── Lobby ──────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyScreen(nav: NavHostController, gameId: String, vm: LobbyViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    LaunchedEffect(gameId) { vm.init(gameId) }
    LaunchedEffect(s.joined) { if (s.joined) nav.navigate(Routes.board(gameId, "NETWORK")) }
    LaunchedEffect(s.cancelled) { if (s.cancelled) nav.popBackStack() }

    Scaffold(topBar = { TopAppBar(title = { Text("Ожидание соперника") }) }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (s.waiting) CircularProgressIndicator()
            Text(if (s.waiting) "Ожидание соперника…" else "Соперник найден!")
            s.inviteCode?.let { code ->
                Card {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Код приглашения: $code", style = MaterialTheme.typography.headlineSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { clip.setText(AnnotatedString(code)) }) { Text("Копировать") }
                            TextButton(onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "chessmvp://join/$code")
                                }
                                ctx.startActivity(Intent.createChooser(send, "Пригласить"))
                            }) { Text("Поделиться") }
                        }
                    }
                }
            }
            s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            OutlinedButton(onClick = { vm.cancel() }) { Text("Отмена") }
        }
    }
}

// ───────────────────────── Board ──────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardScreen(nav: NavHostController, gameId: String, mode: String, vm: BoardViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsStateWithLifecycle()
    val settingsVm: SettingsViewModel = hiltViewModel()
    val uiSettings by settingsVm.uiSettings.collectAsStateWithLifecycle()
    val board = remember { Board() }
    LaunchedEffect(gameId) { vm.init(gameId, mode) }

    board.loadFromFen(s.fen)

    LaunchedEffect(s.finished) {
        if (s.finished) nav.navigate(Routes.result(gameId, vm.pgn(), s.resultReason ?: "", s.resultWinner?.name))
    }

    if (s.pendingPromotion != null) {
        AlertDialog(onDismissRequest = { vm.onPromotionChosen(null) },
            title = { Text("Превращение пешки") },
            text = { Text("Выберите фигуру") },
            confirmButton = {
                Row {
                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { pt ->
                        TextButton(onClick = { vm.onPromotionChosen(pt) }) {
                            Text(when (pt) { PieceType.QUEEN -> "Ферзь"; PieceType.ROOK -> "Ладья"; PieceType.BISHOP -> "Слон"; else -> "Конь" })
                        }
                    }
                }
            })
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Партия") },
                actions = {
                    if (s.connectionLost) Text("⚠ Нет связи", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(end = 8.dp))
                    TextButton(onClick = { vm.resign(); nav.popBackStack() }) { Text("Сдаться") }
                    TextButton(onClick = { vm.offerDraw() }) { Text("Ничья") }
                    TextButton(onClick = { vm.leave(); nav.navigate(Routes.HOME) }) { Text("Выйти") }
                })
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            // Таймеры
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Соперник")
                Text("Вы")
            }
            ChessBoardView(
                board = board,
                selected = s.selected,
                legalTargets = s.legalTargets,
                lastMove = s.lastMove,
                boardTheme = boardThemes[uiSettings.boardTheme] ?: boardThemes["brown"]!!,
                modifier = Modifier.padding(8.dp)
            ) { vm.onSquareClick(it) }
            s.error?.let {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.onSquareClick(s.selected ?: return@TextButton) }) { Text("Повторить") }
                }
            }
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (s.isMyTurn) "Ваш ход" else "Ход соперника")
                if (mode == "NETWORK") TextButton(onClick = { vm.createChat { nav.navigate(Routes.chat(it)) } }) { Text("💬 Чат") }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                val pairs = s.moves.chunked(2)
                items(pairs.size) { i ->
                    Text("${i + 1}. ${pairs[i].getOrElse(0) { "" }}  ${pairs[i].getOrElse(1) { "" }}")
                }
            }
        }
    }
}

// ──────────────────────── Result ──────────────────────────────

@Composable
fun ResultScreen(nav: NavHostController, pgn: String, reason: String, winner: String?) {
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(when (winner) { null -> "Ничья"; "WHITE" -> "Победа белых"; else -> "Победа чёрных" },
            style = MaterialTheme.typography.headlineMedium)
        Text("Причина: $reason")
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("PGN", style = MaterialTheme.typography.titleSmall)
                Text(pgn)
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { nav.navigate(Routes.SETUP) }, modifier = Modifier.fillMaxWidth()) { Text("Реванш") }
        OutlinedButton(onClick = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) } }, modifier = Modifier.fillMaxWidth()) { Text("На главную") }
    }
}

// ─────────────────────── ChatList ─────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(nav: NavHostController, vm: ChatListViewModel = hiltViewModel()) {
    val chats by vm.chats.collectAsStateWithLifecycle()
    val isGuest by vm.isGuest.collectAsStateWithLifecycle(false)

    if (isGuest) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Чаты доступны только авторизованным пользователям")
            Spacer(Modifier.height(12.dp))
            Button(onClick = { nav.navigate(Routes.AUTH) }) { Text("Войти / Регистрация") }
        }
        return
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Чаты") }) }) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            items(chats, key = { it.chatId }) { c ->
                ListItem(
                    headlineContent = { Text(c.title) },
                    supportingContent = { Text(c.lastMessageText ?: "") },
                    trailingContent = { if (c.unreadCount > 0) Badge { Text("${c.unreadCount}") } },
                    modifier = Modifier.clickable { nav.navigate(Routes.chat(c.chatId)) }
                )
            }
        }
    }
}

// ───────────────────────── Chat ───────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(nav: NavHostController, chatId: String, vm: ChatViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsStateWithLifecycle()
    val isGuest by vm.isGuest.collectAsStateWithLifecycle(false)
    var input by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    LaunchedEffect(chatId) { vm.init(chatId) }

    if (isGuest || s.guestBlocked) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Зарегистрируйтесь, чтобы пользоваться чатами")
            Spacer(Modifier.height(12.dp))
            Button(onClick = { nav.navigate(Routes.AUTH) }) { Text("Войти / Регистрация") }
        }
        return
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Чат") }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                item { TextButton(onClick = { vm.loadMore() }) { Text("Загрузить ещё") } }
                items(s.messages, key = { it.localId }) { m ->
                    val align = if (m.isOutgoing) Alignment.End else Alignment.Start
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = align) {
                        Card(colors = CardDefaults.cardColors(
                            containerColor = if (m.isOutgoing) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        )) {
                            Column(Modifier.padding(8.dp)) {
                                m.text?.let { Text(it) }
                                m.attachmentId?.let { Text("📎 вложение", style = MaterialTheme.typography.labelSmall) } // TODO: Coil + авторизация
                            }
                        }
                        when (m.status) {
                            MessageStatus.PENDING, MessageStatus.SENDING -> Text("отправка…", style = MaterialTheme.typography.labelSmall)
                            MessageStatus.FAILED -> TextButton(onClick = {
                                vm.retry(m.localId); vm.enqueueWorker(ctx)
                            }) { Text("ошибка · повторить", style = MaterialTheme.typography.labelSmall) }
                            else -> {}
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 8.dp)) }
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { /* TODO: выбор изображения из галереи */ }) { Text("📎") }
                TextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                    placeholder = { Text("Сообщение") })
                TextButton(onClick = {
                    if (input.isNotBlank()) { vm.send(input.trim()); input = "" }
                }) { Text("Отпр.") }
            }
        }
    }
}

// ───────────────────────── Auth ───────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(nav: NavHostController, vm: AuthViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(s.success) { if (s.success) nav.popBackStack() }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (s.isRegister) "Регистрация" else "Вход", style = MaterialTheme.typography.headlineMedium)
        TextField(s.email, { vm.update { st -> st.copy(email = it) } }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        TextField(s.password, { vm.update { st -> st.copy(password = it) } }, label = { Text("Пароль") }, modifier = Modifier.fillMaxWidth())
        if (s.isRegister) TextField(s.nickname, { vm.update { st -> st.copy(nickname = it) } }, label = { Text("Ник") }, modifier = Modifier.fillMaxWidth())
        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { vm.submit() }, enabled = !s.loading, modifier = Modifier.fillMaxWidth()) {
            Text(if (s.isRegister) "Зарегистрироваться" else "Войти")
        }
        TextButton(onClick = { vm.update { it.copy(isRegister = !it.isRegister) } }, modifier = Modifier.fillMaxWidth()) {
            Text(if (s.isRegister) "Уже есть аккаунт? Войти" else "Нет аккаунта? Регистрация")
        }
        TextButton(onClick = { vm.guest() }, modifier = Modifier.fillMaxWidth()) { Text("Продолжить как гость") }
        TextButton(onClick = { vm.logout() }, modifier = Modifier.fillMaxWidth()) { Text("Выйти") }
    }
}

// ─────────────────────── Settings ─────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(nav: NavHostController, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.uiSettings.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Настройки", style = MaterialTheme.typography.headlineMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Тёмная тема", modifier = Modifier.weight(1f))
            Switch(s.darkTheme, { v -> vm.update { it[booleanPreferencesKey("dark")] = v } })
        }
        Text("Оформление доски")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            boardThemes.keys.forEach { t ->
                FilterChip(selected = s.boardTheme == t, onClick = { vm.update { it[stringPreferencesKey("board_theme")] = t } }, label = { Text(t) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Звук", modifier = Modifier.weight(1f))
            Switch(s.sound, { v -> vm.update { it[booleanPreferencesKey("sound")] = v } })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Подсветка ходов", modifier = Modifier.weight(1f))
            Switch(s.highlightMoves, { v -> vm.update { it[booleanPreferencesKey("highlight")] = v } })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Подтверждение хода", modifier = Modifier.weight(1f))
            Switch(s.confirmMove, { v -> vm.update { it[booleanPreferencesKey("confirm")] = v } })
        }
        Text("Язык")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ru", "en").forEach { l ->
                FilterChip(selected = s.language == l, onClick = { vm.update { it[stringPreferencesKey("lang")] = l } }, label = { Text(l) })
            }
        }
    }
}