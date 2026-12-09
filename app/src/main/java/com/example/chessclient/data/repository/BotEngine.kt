package com.example.chessclient.data.repository

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move
import com.github.bhlangonijr.chesslib.move.MoveGenerator
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class BotEngine @Inject constructor() {

    private val pieceValue = mapOf(
        PieceType.PAWN to 100, PieceType.KNIGHT to 320, PieceType.BISHOP to 330,
        PieceType.ROOK to 500, PieceType.QUEEN to 900, PieceType.KING to 0
    )

    fun bestMove(board: Board, level: Int): Move? {
        val moves = MoveGenerator.generateLegalMoves(board)
        if (moves.isEmpty()) return null
        val depth = if (level >= 3) 3 else 2
        val scored = moves.map { m ->
            val copy = Board().apply { loadFromFen(board.fen) }
            copy.doMove(m)
            val score = -minimax(copy, depth - 1, -Int.MAX_VALUE, Int.MAX_VALUE, board.sideToMove.flip())
            val noise = if (level == 1) Random.nextInt(-120, 120) else if (level == 2) Random.nextInt(-40, 40) else 0
            m to score + noise
        }
        return scored.maxByOrNull { it.second }!!.first
    }

    private fun minimax(board: Board, depth: Int, alphaInit: Int, betaInit: Int, perspective: Side): Int {
        if (depth == 0) return evaluate(board, perspective)
        var alpha = alphaInit
        var beta = betaInit
        val moves = MoveGenerator.generateLegalMoves(board)
        if (moves.isEmpty()) return when {
            board.isKingAttacked -> -100000 + (3 - depth)
            else -> 0 // пат
        }
        for (m in moves) {
            val copy = Board().apply { loadFromFen(board.fen) }
            copy.doMove(m)
            val score = -minimax(copy, depth - 1, -beta, -alpha, perspective.flip())
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return alpha
    }

    private fun evaluate(board: Board, perspective: Side): Int {
        var score = 0
        for (sq in Square.values()) {
            val p = board.getPiece(sq) ?: continue
            if (p == Piece.NONE) continue
            val v = pieceValue[p.pieceType] ?: 0
            score += if (p.pieceSide == perspective) v else -v
        }
        score += MoveGenerator.generateLegalMoves(board).size
        return score
    }
}