package com.example.chessclient.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square

private fun glyph(p: Piece): String = when (p.pieceType) {
    PieceType.KING -> if (p.pieceSide == Side.WHITE) "♔" else "♚"
    PieceType.QUEEN -> if (p.pieceSide == Side.WHITE) "♕" else "♛"
    PieceType.ROOK -> if (p.pieceSide == Side.WHITE) "♖" else "♜"
    PieceType.BISHOP -> if (p.pieceSide == Side.WHITE) "♗" else "♝"
    PieceType.KNIGHT -> if (p.pieceSide == Side.WHITE) "♘" else "♞"
    PieceType.PAWN -> if (p.pieceSide == Side.WHITE) "♙" else "♟"
    else -> ""
}

val boardThemes = mapOf(
    "brown" to (Color(0xFFF0D9B5) to Color(0xFFb58863)),
    "blue" to (Color(0xFFDEE3E6) to Color(0xFF8CA2AD)),
    "green" to (Color(0xFFFFFE9C) to Color(0xFF6B9E4E))
)

@Composable
fun ChessBoardView(
    board: Board,
    selected: Square?,
    legalTargets: List<Square>,
    lastMove: Pair<Square, Square>?,
    boardTheme: Pair<Color, Color>,
    modifier: Modifier = Modifier,
    onSquareClick: (Square) -> Unit
) {
    val flipped = board.sideToMove == Side.BLACK && board.backup.isEmpty().not()
    Column(modifier.aspectRatio(1f)) {
        for (rank in 7 downTo 0) {
            Row(Modifier.weight(1f)) {
                for (file in 0..7) {
                    val r = if (flipped) 7 - rank else rank
                    val f = if (flipped) 7 - file else file
                    val sq = Square.squareAt(r * 8 + f)
                    val isDark = (r + f) % 2 == 1
                    val base = if (isDark) boardTheme.second else boardTheme.first
                    val bg = when {
                        sq == selected -> Color(0xFFF6F669)
                        lastMove?.let { sq == it.first || sq == it.second } == true -> Color(0xFFCDD26A)
                        sq in legalTargets -> Color(0xFF7FC97F)
                        else -> base
                    }
                    Box(Modifier.weight(1f).aspectRatio(1f).background(bg).clickable { onSquareClick(sq) }, contentAlignment = Alignment.Center) {
                        val p = board.getPiece(sq)
                        if (p != Piece.NONE && p != null) {
                            Text(glyph(p), style = MaterialTheme.typography.headlineSmall,
                                color = if (p.pieceSide == Side.WHITE) Color(0xFF222222) else Color(0xFF000000),
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}