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

package se.dykstrom.ronja.test;

import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;

/**
 * Mirrors positions and moves by colour. The mirror of a position has the ranks flipped, so rank 1
 * becomes rank 8, and the piece colours, the side to move and the castling rights swapped. The files
 * stay the same. The engine must treat a position and its mirror in the same way, so the mirror gives
 * the black code paths the input that the white code paths got, and the other way around.
 *
 * @author Johan Dykstrom
 */
public final class Mirror {

    /** Flips the rank of a square index, and keeps the file. */
    private static final int RANK_FLIP = 56;

    private Mirror() { }

    /**
     * Returns the mirror of {@code position}. The full move number and the half move clock stay the same.
     * The attack bitboards are computed from the mirrored pieces, not copied from {@code position}.
     */
    public static Position mirror(Position position) {
        Position mirrored = Position.empty();
        for (int index = 0; index < 64; index++) {
            long square = Square.indexToId(index);
            Color color = position.getColor(square);
            if (color != null) {
                mirrored.setPieceAndColor(flip(square), position.getPiece(square), color.flip());
            }
        }
        mirrored.setActiveColor(position.getActiveColor().flip());
        mirrored.setKingSideCastlingAllowed(Color.WHITE, position.isKingSideCastlingAllowed(Color.BLACK));
        mirrored.setQueenSideCastlingAllowed(Color.WHITE, position.isQueenSideCastlingAllowed(Color.BLACK));
        mirrored.setKingSideCastlingAllowed(Color.BLACK, position.isKingSideCastlingAllowed(Color.WHITE));
        mirrored.setQueenSideCastlingAllowed(Color.BLACK, position.isQueenSideCastlingAllowed(Color.WHITE));
        mirrored.setEnPassantSquare(flip(position.getEnPassantSquare()));
        mirrored.setFullMoveNumber(position.getFullMoveNumber());
        mirrored.setHalfMoveClock(position.getHalfMoveClock());
        mirrored.updateAttackBitboards();
        return mirrored;
    }

    /**
     * Returns the mirror of {@code move}: the same kind of move, with the same pieces, between the mirrored squares.
     */
    public static int mirror(int move) {
        int from = Square.idToIndex(Move.getFrom(move)) ^ RANK_FLIP;
        int to = Square.idToIndex(Move.getTo(move)) ^ RANK_FLIP;

        if (Move.isCastling(move)) {
            return Move.createCastling(from, to);
        }
        if (Move.isEnPassant(move)) {
            return Move.createEnPassant(from, to);
        }
        if (Move.isPromotion(move)) {
            return Move.isCapture(move)
                    ? Move.createCapturePromotion(from, to, Move.getCaptured(move), Move.getPromoted(move))
                    : Move.createPromotion(from, to, Move.getPromoted(move));
        }
        if (Move.isCapture(move)) {
            return Move.createCapture(Move.getPiece(move), from, to, Move.getCaptured(move));
        }
        return Move.create(Move.getPiece(move), from, to);
    }

    /**
     * Returns {@code bitboard} with the ranks flipped. Each rank is one byte of the bitboard.
     */
    public static long flip(long bitboard) {
        return Long.reverseBytes(bitboard);
    }
}
