package com.example.chessclient.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square

/**
 * Для обеих сторон используются «залитые» глифы (♚♛♜♝♞♟) — их цвет задаётся программно.
 * \uFE0E (VS-15) принудительно включает текстовое, а не emoji-начертание
 * (иначе ♟ на Android рисуется как цветной эмодзи).
 */
fun pieceGlyph(type: PieceType): String {
    val g = when (type) {
        PieceType.KING -> "♚"
        PieceType.QUEEN -> "♛"
        PieceType.ROOK -> "♜"
        PieceType.BISHOP -> "♝"
        PieceType.KNIGHT -> "♞"
        PieceType.PAWN -> "♟"
        else -> ""
    }
    return if (g.isEmpty()) g else g + "\uFE0E"
}

val boardThemes = mapOf(
    "brown" to (Color(0xFFF0D9B5) to Color(0xFFb58863)),
    "blue" to (Color(0xFFDEE3E6) to Color(0xFF8CA2AD)),
    "green" to (Color(0xFFFFFE9C) to Color(0xFF6B9E4E)),
    "purple" to (Color(0xFFEADFF2) to Color(0xFF8E6BB0)),
    "mono" to (Color(0xFFE9E9E9) to Color(0xFF6F6F6F))
)

/** Человекочитаемые названия тем доски (ключи — те же, что и в boardThemes / DataStore). */
val boardThemeTitles = mapOf(
    "brown" to "Классика",
    "blue" to "Лёд",
    "green" to "Лес",
    "purple" to "Сумерки",
    "mono" to "Графит"
)

/** Фигура: белая — светлая с тёмным контуром, чёрная — тёмная с лёгким бликом. */
@Composable
fun PieceGlyph(type: PieceType, white: Boolean, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val glyph = pieceGlyph(type)
    if (glyph.isEmpty()) return
    val fill = if (white) Color(0xFFFFF6E2) else Color(0xFF1C1410)
    Box(modifier, contentAlignment = Alignment.Center) {
        if (white) {
            val d = (fontSize.value * 0.035f).dp
            val outline = Color(0xFF2A1D10)
            listOf(d to 0.dp, -d to 0.dp, 0.dp to d, 0.dp to -d).forEach { (dx, dy) ->
                Text(glyph, fontSize = fontSize, color = outline, modifier = Modifier.offset(dx, dy))
            }
        }
        Text(
            glyph,
            fontSize = fontSize,
            color = fill,
            style = TextStyle(
                shadow = Shadow(
                    color = if (white) Color(0x66000000) else Color(0x55FFFFFF),
                    offset = Offset(0f, if (white) 3f else 2f),
                    blurRadius = if (white) 6f else 3f
                )
            )
        )
    }
}

@Composable
private fun BoardCell(
    modifier: Modifier,
    baseColor: Color,
    isSelected: Boolean,
    isLastMove: Boolean,
    isLastTo: Boolean,
    isTarget: Boolean,
    isCheck: Boolean,
    piece: Piece?,
    fileLabel: String?,
    rankLabel: String?,
    labelColor: Color,
    glyphSize: TextUnit,
    labelSize: TextUnit,
    onClick: () -> Unit
) {
    val overlayTarget = when {
        isSelected -> Color(0xFFF6F669).copy(alpha = 0.85f)
        isLastMove -> Color(0xFFCDD26A).copy(alpha = 0.60f)
        else -> Color.Transparent
    }
    val overlay by animateColorAsState(overlayTarget, tween(220))
    val targetScale by animateFloatAsState(
        if (isTarget) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
    )
    val checkAlpha by animateFloatAsState(if (isCheck) 1f else 0f, tween(300))
    val selScale by animateFloatAsState(
        if (isSelected) 1.14f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )
    val hasPiece = piece != null && piece != Piece.NONE

    Box(
        modifier
            .background(Brush.linearGradient(listOf(baseColor, lerp(baseColor, Color.Black, 0.08f))))
            .background(overlay)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // шах: красное свечение под королём
        if (checkAlpha > 0f) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        listOf(Color(0xFFFF3B30).copy(alpha = 0.85f * checkAlpha), Color(0x00FF3B30))
                    )
                )
            )
        }
        // подсказки ходов: точка на пустой клетке, кольцо на клетке со взятием
        if (targetScale > 0.01f) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension
                if (hasPiece) {
                    drawCircle(
                        color = Color(0xFF2E7D32).copy(alpha = 0.55f),
                        radius = r * 0.44f * targetScale,
                        style = Stroke(width = r * 0.09f)
                    )
                } else {
                    drawCircle(color = Color(0xFF2E7D32).copy(alpha = 0.50f), radius = r * 0.15f * targetScale)
                }
            }
        }
        if (rankLabel != null) {
            Text(
                rankLabel,
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                color = labelColor,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp)
            )
        }
        if (fileLabel != null) {
            Text(
                fileLabel,
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                color = labelColor,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 1.dp)
            )
        }
        if (piece != null && piece != Piece.NONE) {
            // «хлопок» фигуры, только что пришедшей на клетку
            val pop = remember(piece, isLastTo) { Animatable(if (isLastTo) 0.5f else 1f) }
            LaunchedEffect(pop) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f)) }
            PieceGlyph(
                type = piece.pieceType,
                white = piece.pieceSide == Side.WHITE,
                fontSize = glyphSize,
                modifier = Modifier.graphicsLayer {
                    val sc = pop.value * selScale
                    scaleX = sc
                    scaleY = sc
                    translationY = if (isSelected) -4f else 0f
                }
            )
        }
    }
}

/**
 * Сигнатура сохранена: добавлен только необязательный параметр [flipped]
 * (по умолчанию доска смотрит со стороны белых — как и раньше фактически работало).
 */
@Composable
fun ChessBoardView(
    board: Board,
    selected: Square?,
    legalTargets: List<Square>,
    lastMove: Pair<Square, Square>?,
    boardTheme: Pair<Color, Color>,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    onSquareClick: (Square) -> Unit
) {
    val frameShape = RoundedCornerShape(16.dp)
    val checkSquare: Square? = try {
        if (board.isKingAttacked) board.getKingSquare(board.sideToMove) else null
    } catch (e: Exception) {
        null
    }

    Box(
        modifier
            .aspectRatio(1f)
            .shadow(12.dp, frameShape)
            .clip(frameShape)
            .background(Brush.linearGradient(listOf(Color(0xFF6B4A2A), Color(0xFF3C2814))))
            .padding(7.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))) {
            val cell = maxWidth / 8
            val density = LocalDensity.current
            val glyphSize = with(density) { (cell * 0.80f).toSp() }
            val labelSize = with(density) { (cell * 0.19f).toSp() }

            Column(Modifier.fillMaxSize()) {
                for (row in 0..7) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0..7) {
                            val rank = if (flipped) row else 7 - row
                            val file = if (flipped) 7 - col else col
                            val sq = Square.squareAt(rank * 8 + file)
                            val isDark = (rank + file) % 2 == 0
                            val base = if (isDark) boardTheme.second else boardTheme.first
                            val isLast = lastMove != null && (sq == lastMove.first || sq == lastMove.second)
                            BoardCell(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                baseColor = base,
                                isSelected = sq == selected,
                                isLastMove = isLast,
                                isLastTo = lastMove?.second == sq,
                                isTarget = sq in legalTargets,
                                isCheck = sq == checkSquare,
                                piece = board.getPiece(sq),
                                fileLabel = if (row == 7) ('a' + file).toString() else null,
                                rankLabel = if (col == 0) (rank + 1).toString() else null,
                                labelColor = (if (isDark) boardTheme.first else boardTheme.second).copy(alpha = 0.9f),
                                glyphSize = glyphSize,
                                labelSize = labelSize,
                                onClick = { onSquareClick(sq) }
                            )
                        }
                    }
                }
            }
        }
    }
}
