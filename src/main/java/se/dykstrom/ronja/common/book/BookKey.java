/*
 * Copyright (C) 2026 Johan Dykstrom
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package se.dykstrom.ronja.common.book;

import se.dykstrom.ronja.common.model.Board;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;

/**
 * Identifies a position in the opening book, no matter which move order led to it. Two positions have the same
 * key if they have the same pieces on the same squares, the same side to move, the same castling rights and the
 * same possible 'en passant' capture. A {@link Position} has an 'en passant' square after every two-square pawn
 * move, but the key has one only if a pawn can legally capture there. The key ignores the move counters.
 *
 * @author Johan Dykstrom
 */
public record BookKey(long white,
                      long black,
                      long bishop,
                      long king,
                      long knight,
                      long pawn,
                      long queen,
                      long rook,
                      boolean isWhiteMove,
                      boolean whiteKingSideCastling,
                      boolean whiteQueenSideCastling,
                      boolean blackKingSideCastling,
                      boolean blackQueenSideCastling,
                      long enPassantSquare) {

    /**
     * Returns the key for the given position. Later changes to the position do not affect the key.
     */
    public static BookKey of(Position position) {
        return new BookKey(position.white(),
                           position.black(),
                           position.bishop(),
                           position.king(),
                           position.knight(),
                           position.pawn(),
                           position.queen(),
                           position.rook(),
                           position.isWhiteMove(),
                           position.isKingSideCastlingAllowed(Color.WHITE),
                           position.isQueenSideCastlingAllowed(Color.WHITE),
                           position.isKingSideCastlingAllowed(Color.BLACK),
                           position.isQueenSideCastlingAllowed(Color.BLACK),
                           canCaptureEnPassant(position) ? position.getEnPassantSquare() : 0);
    }

    /**
     * Returns {@code true} if the side to move has a legal 'en passant' capture.
     */
    private static boolean canCaptureEnPassant(Position position) {
        long target = position.getEnPassantSquare();
        if (target == 0) {
            return false;
        }

        // The capturing pawn stands beside the pawn that made the two-square move
        long captured = position.isWhiteMove() ? Square.south(target) : Square.north(target);
        return ((captured & Board.FILE_A) == 0 && isLegalEnPassant(position, Square.west(captured), target))
                || ((captured & Board.FILE_H) == 0 && isLegalEnPassant(position, Square.east(captured), target));
    }

    /**
     * Returns {@code true} if the side to move has a pawn on square {@code from} that can capture 'en passant'
     * on square {@code target} without leaving its own king in check.
     */
    private static boolean isLegalEnPassant(Position position, long from, long target) {
        long friend = position.isWhiteMove() ? position.white() : position.black();
        if ((position.pawn() & friend & from) == 0) {
            return false;
        }
        Position next = position.copy();
        next.makeMove(Move.createEnPassant(Square.idToIndex(from), Square.idToIndex(target)));
        return !next.isIllegalCheck();
    }
}
