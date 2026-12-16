package com.example.chessclient.data.repository

import com.example.chessclient.data.local.GameDao
import com.example.chessclient.data.local.GameEntity
import com.example.chessclient.data.remote.ApiResult
import com.example.chessclient.data.remote.GameApi
import com.example.chessclient.data.remote.Gateway
import com.example.chessclient.data.remote.dto.*
import com.example.chessclient.domain.model.*
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(
    private val gameApi: GameApi,
    private val gameDao: GameDao,
    private val gateway: Gateway,
    private val botEngine: BotEngine
) {

    suspend fun createLocalGame(mode: GameMode, botLevel: BotLevel, myColor: PieceColor): String {
        val board = Board()
        val id = UUID.randomUUID().toString()

        // Если игрок выбрал чёрных и режим с ботом, бот делает первый ход
        if (mode == GameMode.LOCAL_BOT && myColor == PieceColor.BLACK) {
            val botMove = botEngine.bestMove(board, botLevel.ordinal + 1)
            if (botMove != null) {
                board.doMove(botMove)
            }
        }

        gameDao.upsert(
            GameEntity(
                gameId = id,
                mode = mode.name,  // LOCAL, LOCAL_BOT или NETWORK
                botLevel = botLevel.ordinal,
                fen = board.fen,
                moves = "",
                status = "ACTIVE",
                playerColor = myColor.name  // сохранить цвет игрока
            )
        )
        return id
    }

    fun observeLocalGame(id: String): Flow<GameEntity?> = gameDao.observe(id)

    suspend fun applyLocalMove(id: String, from: String, to: String, promotion: String?): Boolean {
        val g = gameDao.get(id) ?: return false
        val board = Board().apply { loadFromFen(g.fen) }
        val move = buildMove(
            Square.fromValue(from.uppercase()),
            Square.fromValue(to.uppercase()),
            board.sideToMove,
            parsePromotion(promotion)
        )
        if (board.legalMoves().none { it.sameAs(move) }) return false
        board.doMove(move)
        gameDao.upsert(
            g.copy(
                fen = board.fen,
                moves = (g.moves + " " + move.toString()).trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun finishLocal(id: String, winner: PieceColor?, reason: String) {
        gameDao.get(id)
            ?.let { gameDao.upsert(it.copy(status = "FINISHED", resultWinner = winner?.name, resultReason = reason)) }
    }

    fun activeLocalGames(): Flow<List<GameEntity>> = gameDao.activeGames()

    // ─── Сеть ───

    suspend fun createNetworkGame(color: ColorChoice, bot: Boolean, timeControl: String? = null): ApiResult<GameDto> {
        val key = UUID.randomUUID().toString()
        return gateway.call(idempotencyKey = key) {
            gameApi.create(key, CreateGameRequest(color.name, if (bot) "BOT" else "HUMAN", timeControl))
        }
    }

    suspend fun joinByCode(code: String): ApiResult<GameDto> {
        val key = UUID.randomUUID().toString()
        return gateway.call(idempotencyKey = key) {
            gameApi.join(key, mapOf("inviteCode" to code))
        }
    }

    suspend fun getGame(id: String): ApiResult<GameDto> = gateway.call { gameApi.get(id) }

    suspend fun sendMove(id: String, from: String, to: String, promotion: String?, expectedVersion: Long): ApiResult<MakeMoveResponse> {
        val key = UUID.randomUUID().toString()
        return gateway.call(idempotencyKey = key) {
            gameApi.move(id, key, MakeMoveRequest(from, to, promotion, expectedVersion))
        }
    }

    suspend fun resign(id: String): ApiResult<ResignResponse> = gateway.call { gameApi.resign(id) }

    suspend fun draw(id: String, action: String): ApiResult<DrawResponse> =
        gateway.call { gameApi.draw(id, DrawRequest(action)) }

    suspend fun cancelWaitingGame(id: String): ApiResult<Unit> =
        gateway.call(idempotencyKey = UUID.randomUUID().toString()) {
            gameApi.delete(id)
        }

    suspend fun myGames(status: String?, page: Int = 0, size: Int = 20): ApiResult<MyGamesResponse> = gateway.call { gameApi.my(status, page, size) }

    companion object {
        private val BotEngine_dummy = com.github.bhlangonijr.chesslib.move.Move(
            com.github.bhlangonijr.chesslib.Square.E2,
            com.github.bhlangonijr.chesslib.Square.E4
        )
    }
}