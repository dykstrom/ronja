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

import java.util.ArrayList;
import java.util.List;

import static se.dykstrom.ronja.common.model.Piece.BISHOP;
import static se.dykstrom.ronja.common.model.Piece.KING;
import static se.dykstrom.ronja.common.model.Piece.KNIGHT;
import static se.dykstrom.ronja.common.model.Piece.PAWN;
import static se.dykstrom.ronja.common.model.Piece.QUEEN;
import static se.dykstrom.ronja.common.model.Piece.ROOK;

/**
 * A reference move generator for the tests. It finds the pseudo-legal moves of one piece by stepping
 * from square to square in file and rank coordinates. It shares no code and no tables with the engine's
 * generators, and uses no bitboard arithmetic, so a step can never wrap around the edge of the board.
 * It is slow, and it does not generate castling.
 *
 * @author Johan Dykstrom
 */
public final class NaiveGenerator {

    /** A direction on the board, as a step in files and ranks. */
    public enum Direction {
        N(0, 1), NE(1, 1), E(1, 0), SE(1, -1), S(0, -1), SW(-1, -1), W(-1, 0), NW(-1, 1);

        private final int files;
        private final int ranks;

        Direction(int files, int ranks) {
            this.files = files;
            this.ranks = ranks;
        }
    }

    public static final List<Direction> ROOK_DIRECTIONS = List.of(Direction.N, Direction.E, Direction.S, Direction.W);
    public static final List<Direction> BISHOP_DIRECTIONS = List.of(Direction.NE, Direction.SE, Direction.SW, Direction.NW);
    public static final List<Direction> QUEEN_DIRECTIONS = List.of(Direction.values());

    /** The eight knight jumps, as steps in files and ranks. */
    private static final int[][] KNIGHT_JUMPS = {{1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}};

    /** Returned by {@link #step} when the step leaves the board. */
    private static final int OFF_BOARD = -1;

    private NaiveGenerator() { }

    /**
     * Returns the indices of the squares from square {@code from} to the edge of the board in the given
     * direction, nearest first. The list does not include {@code from}.
     */
    public static List<Integer> ray(int from, Direction direction) {
        List<Integer> squares = new ArrayList<>();
        for (int to = step(from, direction); to != OFF_BOARD; to = step(to, direction)) {
            squares.add(to);
        }
        return squares;
    }

    /**
     * Returns the moves of the rook, bishop or queen on square {@code from}.
     */
    public static List<Integer> slidingMoves(Position position, int from) {
        int piece = position.getPiece(Square.indexToId(from));
        List<Integer> moves = new ArrayList<>();
        for (Direction direction : directionsOf(piece)) {
            for (int to : ray(from, direction)) {
                addMoveUnlessFriend(position, piece, from, to, moves);
                if (isOccupied(position, to)) {
                    break;
                }
            }
        }
        return moves;
    }

    /**
     * Returns a bitboard of the squares attacked by the rook, bishop or queen on square {@code from}.
     * The piece attacks every square up to and including the first occupied one in each direction,
     * whatever the colour of the piece on that square.
     */
    public static long slidingAttacks(Position position, int from) {
        int piece = position.getPiece(Square.indexToId(from));
        long attacks = 0;
        for (Direction direction : directionsOf(piece)) {
            for (int to : ray(from, direction)) {
                attacks |= Square.indexToId(to);
                if (isOccupied(position, to)) {
                    break;
                }
            }
        }
        return attacks;
    }

    /**
     * Returns the moves of the knight on square {@code from}.
     */
    public static List<Integer> knightMoves(Position position, int from) {
        List<Integer> moves = new ArrayList<>();
        for (int[] jump : KNIGHT_JUMPS) {
            int to = step(from, jump[0], jump[1]);
            if (to != OFF_BOARD) {
                addMoveUnlessFriend(position, KNIGHT, from, to, moves);
            }
        }
        return moves;
    }

    /**
     * Returns the moves of the king on square {@code from}, castling excluded. The moves include those
     * to attacked squares, which the engine's generator leaves out.
     */
    public static List<Integer> kingMoves(Position position, int from) {
        List<Integer> moves = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            int to = step(from, direction);
            if (to != OFF_BOARD) {
                addMoveUnlessFriend(position, KING, from, to, moves);
            }
        }
        return moves;
    }

    /**
     * Returns the moves of the pawn on square {@code from}: pushes, captures, promotions, and an
     * 'en passant' capture if the 'en passant' square of {@code position} allows one.
     */
    public static List<Integer> pawnMoves(Position position, int from) {
        boolean isWhite = position.getColor(Square.indexToId(from)) == Color.WHITE;
        int forward = isWhite ? 1 : -1;
        int startRank = isWhite ? 1 : 6;
        List<Integer> moves = new ArrayList<>();

        // Pushes
        int oneAhead = step(from, 0, forward);
        if (oneAhead != OFF_BOARD && !isOccupied(position, oneAhead)) {
            addPawnMove(position, from, oneAhead, moves);
            int twoAhead = step(oneAhead, 0, forward);
            if (from / 8 == startRank && !isOccupied(position, twoAhead)) {
                moves.add(Move.create(PAWN, from, twoAhead));
            }
        }

        // Captures
        for (int sideways = -1; sideways <= 1; sideways += 2) {
            int to = step(from, sideways, forward);
            if (to == OFF_BOARD) {
                continue;
            }
            if (isFoe(position, from, to)) {
                addPawnMove(position, from, to, moves);
            } else if (Square.indexToId(to) == position.getEnPassantSquare() && isFoePawn(position, from, step(from, sideways, 0))) {
                moves.add(Move.createEnPassant(from, to));
            }
        }
        return moves;
    }

    /**
     * Returns a bitboard of the squares attacked by the pawn on square {@code from}: the one or two
     * squares diagonally ahead of it, whatever stands on them.
     */
    public static long pawnAttacks(Position position, int from) {
        int forward = position.getColor(Square.indexToId(from)) == Color.WHITE ? 1 : -1;
        long attacks = 0;
        for (int sideways = -1; sideways <= 1; sideways += 2) {
            int to = step(from, sideways, forward);
            if (to != OFF_BOARD) {
                attacks |= Square.indexToId(to);
            }
        }
        return attacks;
    }

    // ------------------------------------------------------------------------

    /**
     * Adds the pawn move between the given squares to {@code moves}. A move to the last rank becomes
     * four moves, one for each piece to promote to.
     */
    private static void addPawnMove(Position position, int from, int to, List<Integer> moves) {
        int captured = position.getPiece(Square.indexToId(to));
        boolean isLastRank = to / 8 == 0 || to / 8 == 7;
        if (!isLastRank) {
            moves.add(captured == 0 ? Move.create(PAWN, from, to) : Move.createCapture(PAWN, from, to, captured));
            return;
        }
        for (int promoted : new int[]{BISHOP, KNIGHT, QUEEN, ROOK}) {
            moves.add(captured == 0
                    ? Move.createPromotion(from, to, promoted)
                    : Move.createCapturePromotion(from, to, captured, promoted));
        }
    }

    /**
     * Adds the move of {@code piece} between the given squares to {@code moves}, as a capture if a piece
     * of the other colour stands on square {@code to}. Adds nothing if a piece of the same colour does.
     */
    private static void addMoveUnlessFriend(Position position, int piece, int from, int to, List<Integer> moves) {
        if (isFoe(position, from, to)) {
            moves.add(Move.createCapture(piece, from, to, position.getPiece(Square.indexToId(to))));
        } else if (!isOccupied(position, to)) {
            moves.add(Move.create(piece, from, to));
        }
    }

    private static List<Direction> directionsOf(int piece) {
        return switch (piece) {
            case ROOK -> ROOK_DIRECTIONS;
            case BISHOP -> BISHOP_DIRECTIONS;
            case QUEEN -> QUEEN_DIRECTIONS;
            default -> throw new IllegalArgumentException("not a sliding piece: " + piece);
        };
    }

    private static boolean isOccupied(Position position, int index) {
        return position.getColor(Square.indexToId(index)) != null;
    }

    /**
     * Returns {@code true} if the piece on square {@code to} has the other colour than the piece on square {@code from}.
     */
    private static boolean isFoe(Position position, int from, int to) {
        Color color = position.getColor(Square.indexToId(to));
        return color != null && color != position.getColor(Square.indexToId(from));
    }

    private static boolean isFoePawn(Position position, int from, int index) {
        return isFoe(position, from, index) && position.getPiece(Square.indexToId(index)) == PAWN;
    }

    private static int step(int from, Direction direction) {
        return step(from, direction.files, direction.ranks);
    }

    /**
     * Returns the index of the square that is the given number of files and ranks away from square
     * {@code from}, or {@link #OFF_BOARD} if that square is outside the board.
     */
    private static int step(int from, int files, int ranks) {
        int file = from % 8 + files;
        int rank = from / 8 + ranks;
        boolean isOnBoard = file >= 0 && file < 8 && rank >= 0 && rank < 8;
        return isOnBoard ? rank * 8 + file : OFF_BOARD;
    }
}
