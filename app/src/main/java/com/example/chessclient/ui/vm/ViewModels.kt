package com.example.chessclient.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chessclient.data.local.SettingsRepository
import com.example.chessclient.data.local.UiSettings
import com.example.chessclient.data.remote.GameEventsPoller
import com.example.chessclient.data.repository.*
import com.example.chessclient.domain.model.*
import com.example.chessclient.data.remote.ApiResult
import com.example.chessclient.data.remote.AppError
import com.example.chessclient.data.remote.dto.GameDto
import com.example.chessclient.data.remote.toUiMessage
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


// ─────────────────────────── Home ───────────────────────────

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    gameRepository: GameRepository
) : ViewModel() {
    val authState = authRepository.state
    val hasActiveGames = gameRepository.activeLocalGames().map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
}

// ─────────────────────── GameSetup ──────────────────────────

data class SetupState(
    val color: ColorChoice = ColorChoice.RANDOM,
    val opponent: OpponentType = OpponentType.HUMAN,   // используется только для NETWORK
    val mode: GameMode = GameMode.LOCAL_BOT,           // было LOCAL
    val botLevel: BotLevel = BotLevel.MEDIUM,
    val timeControl: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val createdGameId: String? = null,
    val createdMode: GameMode? = null,
    val createdWaiting: Boolean = false
)

@HiltViewModel
class GameSetupViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    authRepository: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(SetupState())
    val state = _state.asStateFlow()
    val isGuest = authRepository.state.map { it is AuthState.Guest }

    fun update(block: (SetupState) -> SetupState) { _state.update(block) }

    fun create() {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (s.mode) {
                GameMode.LOCAL, GameMode.LOCAL_BOT -> {
                    val myColor = when (s.color) {
                        ColorChoice.WHITE -> PieceColor.WHITE
                        ColorChoice.BLACK -> PieceColor.BLACK
                        ColorChoice.RANDOM ->
                            if (kotlin.random.Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
                    }
                    val id = gameRepository.createLocalGame(s.mode, s.botLevel, myColor)
                    _state.update { it.copy(loading = false, createdGameId = id, createdMode = s.mode) }
                }
                GameMode.NETWORK -> when (val r = gameRepository.createNetworkGame(
                    s.color, s.opponent == OpponentType.BOT, s.timeControl
                )) {
                    is ApiResult.Success -> _state.update {
                        it.copy(
                            loading = false,
                            createdGameId = r.data.gameId,
                            createdMode = GameMode.NETWORK,
                            createdWaiting = r.data.status == "WAITING"
                        )
                    }
                    is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.error.toUiMessage()) }
                }
            }
        }
    }

    fun onNavigated() { _state.update { it.copy(createdGameId = null, createdMode = null) } }
}

// ───────────────────────── Lobby ────────────────────────────

data class LobbyState(
    val inviteCode: String? = null,
    val waiting: Boolean = true,
    val error: String? = null,
    val cancelled: Boolean = false,
    val joined: Boolean = false
)

@HiltViewModel
class LobbyViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val poller: GameEventsPoller
) : ViewModel() {
    private val _state = MutableStateFlow(LobbyState())
    val state = _state.asStateFlow()
    private var gameId: String = ""
    private var version: Long = 0

    fun init(gameId: String) {
        this.gameId = gameId
        viewModelScope.launch {
            when (val r = gameRepository.getGame(gameId)) {
                is ApiResult.Success -> {
                    version = r.data.version
                    _state.update { it.copy(inviteCode = r.data.inviteCode, waiting = r.data.status == "WAITING") }
                    startPolling()
                }
                is ApiResult.Failure -> _state.update { it.copy(error = r.error.toUiMessage()) }
            }
        }
    }

    private fun startPolling() {
        poller.start(gameId, version,
            onEvents = { resp ->
                val started = resp.events.any { it.type == "GAME_STARTED" || it.status == "ACTIVE" }
                if (started) {
                    _state.update { it.copy(waiting = false, joined = true) }
                    poller.stop()
                }
            },
            onResyncNeeded = { id ->
                when (val r = gameRepository.getGame(id)) {
                    is ApiResult.Success -> if (r.data.status == "ACTIVE") {
                        _state.update { it.copy(waiting = false, joined = true) }; poller.stop()
                    }
                    else -> {}
                }
            }
        )
    }

    fun cancel() {
        viewModelScope.launch {
            gameRepository.cancelWaitingGame(gameId)
            gameRepository // no-op
            _state.update { it.copy(cancelled = true) }
            poller.stop()
        }
    }

    override fun onCleared() { poller.stop() }
}

// ───────────────────────── Board ────────────────────────────

data class BoardUiState(
    val fen: String = Board().fen,
    val selected: Square? = null,
    val legalTargets: List<Square> = emptyList(),
    val lastMove: Pair<Square, Square>? = null,
    val moves: List<String> = emptyList(),
    val myColor: PieceColor = PieceColor.WHITE,
    val isMyTurn: Boolean = true,
    val status: GameStatus = GameStatus.ACTIVE,
    val resultWinner: PieceColor? = null,
    val resultReason: String? = null,
    val connectionLost: Boolean = false,
    val pendingPromotion: Move? = null,
    val confirmMove: Boolean = false,
    val error: String? = null,
    val finished: Boolean = false,
    val gameId: String = "",
    val inviteCode: String? = null
)

@HiltViewModel
class BoardViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val chatRepository: ChatRepository,
    private val botEngine: BotEngine,
    private val settings: SettingsRepository,
    private val poller: GameEventsPoller,
    savedStateHandle: androidx.lifecycle.SavedStateHandle
) : ViewModel() {

    val board = Board()
    private val _ui = MutableStateFlow(BoardUiState())
    val ui: StateFlow<BoardUiState> = _ui.asStateFlow()

    private var gameId: String = savedStateHandle.get<String>("gameId") ?: ""
    private var isNetwork = savedStateHandle.get<String>("mode") == "NETWORK"
    private var isBotGame = false
    private var expectedVersion: Long = 0
    private var uiSettings: UiSettings = UiSettings()
    private var timerJob: Job? = null

    fun init(gameId: String, mode: String) {
        this.gameId = gameId
        this.isNetwork = mode == "NETWORK"
        viewModelScope.launch {
            settings.settings.first().let { uiSettings = it; _ui.update { s -> s.copy(confirmMove = it.confirmMove) } }
            if (isNetwork) loadNetworkGame() else loadLocalGame()
        }
    }

    private suspend fun loadLocalGame() {
        gameRepository.observeLocalGame(gameId).collect { g ->
            if (g == null) return@collect
            board.loadFromFen(g.fen)

            val playerColor = PieceColor.valueOf(g.playerColor)
            isBotGame = g.mode == "LOCAL_BOT"
            val playerSide = sideOf(playerColor)

            _ui.update {
                it.copy(
                    fen = g.fen,
                    moves = g.moves.split(" ").filter { m -> m.isNotBlank() },
                    status = GameStatus.valueOf(g.status),
                    resultWinner = g.resultWinner?.let { w -> PieceColor.valueOf(w) },
                    resultReason = g.resultReason,
                    finished = g.status == "FINISHED",
                    myColor = playerColor,
                    isMyTurn = if (isBotGame) {
                        board.sideToMove == playerSide  // ход игрока только если его цвет ходит
                    } else {
                        true  // в hot-seat всегда можно ходить
                    }
                )
            }
        }
    }

    private suspend fun loadNetworkGame() {
        when (val r = gameRepository.getGame(gameId)) {
            is ApiResult.Success -> applySnapshot(r.data)
            is ApiResult.Failure -> _ui.update { it.copy(error = r.error.toUiMessage()) }
        }
        poller.start(gameId, expectedVersion,
            onEvents = { resp ->
                resp.events.forEach { ev ->
                    when (ev.type) {
                        "MOVE" -> ev.move?.let { mv -> applyServerMove(mv.from!!, mv.to!!, mv.promotion) }
                        "GAME_FINISHED" -> _ui.update {
                            it.copy(status = GameStatus.FINISHED, finished = true,
                                resultWinner = ev.result?.winner?.let { w -> PieceColor.valueOf(w) },
                                resultReason = ev.result?.reason)
                        }
                    }
                }
                expectedVersion = resp.version
            },
            onResyncNeeded = { id ->
                when (val r = gameRepository.getGame(id)) {
                    is ApiResult.Success -> applySnapshot(r.data)
                    else -> {}
                }
            }
        )
        poller.connectionLost.onEach { lost -> _ui.update { it.copy(connectionLost = lost) } }
            .launchIn(viewModelScope)
        startTimers()
    }

    private fun applySnapshot(d: GameDto) {
        d.fen?.let { fen ->
            board.loadFromFen(fen)
            _ui.update {
                it.copy(
                    fen = fen,
                    moves = d.moves.map { m -> m.san },
                    myColor = d.yourColor?.let { c -> PieceColor.valueOf(c) } ?: PieceColor.WHITE,
                    status = GameStatus.valueOf(d.status),
                    resultWinner = d.result?.winner?.let { w -> PieceColor.valueOf(w) },
                    resultReason = d.result?.reason,
                    inviteCode = d.inviteCode,
                    finished = d.status == "FINISHED",
                    isMyTurn = (d.turn ?: "WHITE") == (d.yourColor ?: "WHITE")
                )
            }
        }
        expectedVersion = d.version
    }

    private fun applyServerMove(from: String, to: String, promotion: String?) {
        val f = Square.fromValue(from.uppercase())
        val t = Square.fromValue(to.uppercase())
        val mv = buildMove(f, t, board.sideToMove, parsePromotion(promotion))
        if (board.legalMoves().any { it.sameAs(mv) }) board.doMove(mv)
        _ui.update {
            it.copy(fen = board.fen, moves = it.moves + (mv.san ?: mv.toString()),
                lastMove = f to t, isMyTurn = !it.isMyTurn)
        }
    }

    fun onSquareClick(sq: Square) {
        val s = _ui.value
        if (s.finished || !s.isMyTurn) return
        val selected = s.selected
        val piece = board.getPiece(sq)
        val isOwnPiece = piece != null && piece != Piece.NONE && canMoveSide(piece.pieceSide)

        when {
            selected == null -> if (isOwnPiece) select(sq)
            sq == selected -> _ui.update { it.copy(selected = null, legalTargets = emptyList()) }
            // don't depend on s.legalTargets: it's empty when highlighting is disabled
            board.legalMoves().any { it.from == selected && it.to == sq } -> attemptMove(selected, sq)
            isOwnPiece -> select(sq)
            else -> _ui.update { it.copy(selected = null, legalTargets = emptyList()) }
        }
    }

    private fun canMoveSide(side: Side): Boolean {
        if (side != board.sideToMove) return false
        // network and bot games: only your own colour; hot-seat: whoever is to move
        return if (isNetwork || isBotGame) side == sideOf(_ui.value.myColor) else true
    }

    private fun sideOf(c: PieceColor) = if (c == PieceColor.WHITE) Side.WHITE else Side.BLACK

    private fun select(sq: Square) {
        val targets = board.legalMoves().filter { it.from == sq }.map { it.to }
        _ui.update { it.copy(selected = sq, legalTargets = if (uiSettings.highlightMoves) targets else emptyList()) }
    }

    private fun attemptMove(from: Square, to: Square) {
        val promotionNeeded = board.getPiece(from)?.pieceType == PieceType.PAWN &&
                (to.rank.ordinal == 0 || to.rank.ordinal == 7)
        val mv = Move(from, to)
        if (promotionNeeded) {
            _ui.update { it.copy(pendingPromotion = mv) }
            return
        }
        doMoveWithPolicy(from, to, null)
    }

    fun onPromotionChosen(pieceType: PieceType?) {
        val pending = _ui.value.pendingPromotion ?: return
        _ui.update { it.copy(pendingPromotion = null) }
        if (pieceType != null) doMoveWithPolicy(pending.from, pending.to, pieceType)
    }

    private fun doMoveWithPolicy(from: Square, to: Square, promotion: PieceType?) {
        val mv = buildMove(from, to, board.sideToMove, promotion)
        if (board.legalMoves().none { it.sameAs(mv) }) {
            _ui.update { it.copy(error = "Нелегальный ход", selected = null, legalTargets = emptyList()) }
            return
        }
        executeMove(from, to, promotion)
    }

    private fun executeMove(from: Square, to: Square, promotion: PieceType?) {
        val backupFen = board.fen
        val backupMoves = _ui.value.moves
        val mv = buildMove(from, to, board.sideToMove, promotion)

        try {
            board.doMove(mv)
            val san = mv.san ?: mv.toString()

            _ui.update {
                it.copy(
                    fen = board.fen, moves = it.moves + san,
                    selected = null, legalTargets = emptyList(),
                    lastMove = from to to, error = null
                )
            }

            if (!isNetwork) {
                viewModelScope.launch {
                    // persist the player's move first, so the DB and the bot's move stay in sync
                    gameRepository.applyLocalMove(gameId, from.value(), to.value(), promotion?.name)
                    onLocalMoveApplied()
                }
                return
            }

            _ui.update { it.copy(isMyTurn = false) }
            viewModelScope.launch {
                when (val r = gameRepository.sendMove(gameId, from.value(), to.value(), promotion?.name, expectedVersion)) {
                    is ApiResult.Success -> expectedVersion = r.data.version
                    is ApiResult.Failure -> {
                        board.loadFromFen(backupFen)
                        _ui.update {
                            it.copy(fen = backupFen, moves = backupMoves, isMyTurn = true,
                                error = r.error.toUiMessage())
                        }
                        if (r.error is AppError.Http && r.error.errorCode == "VERSION_CONFLICT") resync()
                    }
                }
            }
        } catch (e: Exception) {
            board.loadFromFen(backupFen)
            _ui.update {
                it.copy(fen = backupFen, moves = backupMoves, error = "Ошибка хода: ${e.message}")
            }
        }
    }

    private suspend fun resync() {
        when (val r = gameRepository.getGame(gameId)) {
            is ApiResult.Success -> applySnapshot(r.data)
            else -> {}
        }
    }

    private suspend fun onLocalMoveApplied() {
        val g = gameRepository.observeLocalGame(gameId).first() ?: return
        val isBotGame = g.mode == "LOCAL_BOT"

        if (board.isMated) {
            val winner = if (board.sideToMove == Side.WHITE) PieceColor.BLACK else PieceColor.WHITE
            gameRepository.finishLocal(gameId, winner, "checkmate")
            _ui.update { it.copy(finished = true, status = GameStatus.FINISHED, resultWinner = winner, resultReason = "checkmate") }
            return
        }

        if (board.isStaleMate || board.isDraw) {
            gameRepository.finishLocal(gameId, null, "draw")
            _ui.update { it.copy(finished = true, status = GameStatus.FINISHED, resultReason = "draw") }
            return
        }

        if (isBotGame && board.sideToMove != sideOf(_ui.value.myColor)) {
            _ui.update { it.copy(isMyTurn = false) }
            delay(400)

            val snapshot = Board().apply { loadFromFen(board.fen) }
            val botMove = withContext(Dispatchers.Default) {
                botEngine.bestMove(snapshot, g.botLevel + 1)
            }
            if (botMove != null) {
                try {
                    board.doMove(botMove)
                    val san = botMove.san ?: botMove.toString()
                    gameRepository.applyLocalMove(
                        gameId, botMove.from.value(), botMove.to.value(),
                        botMove.promotion.toPromotionType()?.name   // "QUEEN", not "WHITE_QUEEN"/"NONE"
                    )

                    if (board.isMated) {
                        val winner = if (board.sideToMove == Side.WHITE) PieceColor.BLACK else PieceColor.WHITE
                        gameRepository.finishLocal(gameId, winner, "checkmate")
                        _ui.update {
                            it.copy(
                                fen = board.fen,
                                moves = it.moves + san,
                                lastMove = botMove.from to botMove.to,
                                isMyTurn = false,
                                finished = true,
                                status = GameStatus.FINISHED,
                                resultWinner = winner,
                                resultReason = "checkmate"
                            )
                        }
                    } else {
                        _ui.update {
                            it.copy(
                                fen = board.fen,
                                moves = it.moves + san,
                                lastMove = botMove.from to botMove.to,
                                isMyTurn = true
                            )
                        }
                    }
                } catch (e: Exception) {
                    _ui.update { it.copy(error = "Ошибка хода бота: ${e.message}", isMyTurn = true) }
                }
            }
        }
    }

    fun resign() {
        viewModelScope.launch {
            if (isNetwork) {
                gameRepository.resign(gameId)
                poller.stop()
            } else {
                gameRepository.finishLocal(gameId, _ui.value.myColor.flip(), "resign")
            }
        }
    }

    private fun PieceColor.flip() = if (this == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

    fun offerDraw() { viewModelScope.launch { gameRepository.draw(gameId, "OFFER") } }
    fun acceptDraw() { viewModelScope.launch { gameRepository.draw(gameId, "ACCEPT") } }
    fun declineDraw() { viewModelScope.launch { gameRepository.draw(gameId, "DECLINE") } }

    fun pgn(): String {
        val sb = StringBuilder()
        _ui.value.moves.forEachIndexed { i, san ->
            if (i % 2 == 0) sb.append("${i / 2 + 1}. ")
            sb.append("$san ")
        }
        return sb.toString().trim()
    }

    private fun startTimers() { /* TODO: countdown от timeControl */ timerJob = null }

    fun leave() { poller.stop(); timerJob?.cancel() }

    fun createChat(onChat: (String) -> Unit) {
        viewModelScope.launch {
            when (val r = chatRepository.createGameChat(gameId)) {
                is ApiResult.Success -> onChat(r.data)
                is ApiResult.Failure -> _ui.update { it.copy(error = r.error.toUiMessage()) }
            }
        }
    }

    override fun onCleared() { poller.stop() }
}

// ─────────────────────── ChatList ─────────────────────────────

@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    authRepository: AuthRepository
) : ViewModel() {
    val isGuest = authRepository.state.map { it is AuthState.Guest || it is AuthState.LoggedOut }
    val chats = chatRepository.observeChats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { viewModelScope.launch { chatRepository.refreshChatList() } }

    fun refresh() { viewModelScope.launch { chatRepository.refreshChatList() } }
}

// ───────────────────────── Chat ───────────────────────────────

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val guestBlocked: Boolean = false
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    authRepository: AuthRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(ChatUiState())
    val ui = _ui.asStateFlow()
    private var chatId: String = ""
    private var pollJob: Job? = null
    val isGuest = authRepository.state.map { it is AuthState.Guest || it is AuthState.LoggedOut }

    fun init(chatId: String) {
        this.chatId = chatId
        viewModelScope.launch {
            chatRepository.loadHistory(chatId)
            chatRepository.observeMessages(chatId)
                .onEach { msgs ->
                    _ui.update { it.copy(messages = msgs) }
                    msgs.lastOrNull { !it.isOutgoing && it.serverId != null }?.let {
                        chatRepository.markRead(chatId, it.serverId!!)
                    }
                }
                .launchIn(viewModelScope)
            startPolling()
        }
    }

    private fun startPolling() {
        pollJob = viewModelScope.launch {
            while (true) {
                when (val r = chatRepository.pollNew(chatId)) {
                    is ApiResult.Failure -> if (r.error is AppError.Http &&
                        (r.error.errorCode == "FORBIDDEN" || r.error.errorCode == "UNAUTHORIZED")) {
                        _ui.update { it.copy(guestBlocked = true) }
                        return@launch
                    }
                    else -> {}
                }
                delay(3000)
            }
        }
    }

    fun send(text: String, attachmentId: String? = null) {
        viewModelScope.launch {
            when (val r = chatRepository.sendMessage(chatId, text, attachmentId)) {
                is ApiResult.Failure -> _ui.update { it.copy(error = r.error.toUiMessage()) }
                else -> {}
            }
            com.example.chessclient.data.worker.SendMessageWorker // force import reference; enqueue ниже
        }
    }

    fun enqueueWorker(context: android.content.Context) =
        com.example.chessclient.data.worker.SendMessageWorker.enqueue(context)

    fun retry(localId: Long) { viewModelScope.launch { chatRepository.retryFailed(localId) } }

    fun loadMore() { viewModelScope.launch { chatRepository.loadHistory(chatId) } }

    override fun onCleared() { pollJob?.cancel() }
}

// ───────────────────────── Auth ───────────────────────────────

data class AuthUiState(
    val email: String = "", val password: String = "", val nickname: String = "",
    val isRegister: Boolean = false, val loading: Boolean = false, val error: String? = null,
    val success: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(private val authRepository: AuthRepository) : ViewModel() {
    private val _ui = MutableStateFlow(AuthUiState())
    val ui = _ui.asStateFlow()

    fun update(block: (AuthUiState) -> AuthUiState) = _ui.update(block)

    fun submit() {
        val s = _ui.value
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            val r = if (s.isRegister)
                authRepository.register(s.email, s.password, s.nickname)
            else authRepository.login(s.email, s.password)
            _ui.update {
                when (r) {
                    is ApiResult.Success -> it.copy(loading = false, success = true)
                    is ApiResult.Failure -> it.copy(loading = false, error = r.error.toUiMessage())
                }
            }
        }
    }

    fun guest() {
        viewModelScope.launch {
            authRepository.loginAsGuest()
            _ui.update { it.copy(success = true) }
        }
    }

    fun logout() { viewModelScope.launch { authRepository.logout() } }
}

// ─────────────────────── Settings ─────────────────────────────

@HiltViewModel
class SettingsViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    val uiSettings = settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiSettings())

    fun update(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        viewModelScope.launch { settings.set(block) }
    }
}