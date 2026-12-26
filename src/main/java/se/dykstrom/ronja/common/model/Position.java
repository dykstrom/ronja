/*
 * Copyright (C) 2016 Johan Dykstrom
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

package se.dykstrom.ronja.common.model;

import se.dykstrom.ronja.common.parser.IllegalMoveException;
import se.dykstrom.ronja.common.parser.MoveParser;
import se.dykstrom.ronja.engine.core.AttackGenerator;

import java.util.Arrays;
import java.util.List;

import static se.dykstrom.ronja.common.model.Piece.BISHOP;
import static se.dykstrom.ronja.common.model.Piece.KING;
import static se.dykstrom.ronja.common.model.Piece.KNIGHT;
import static se.dykstrom.ronja.common.model.Piece.PAWN;
import static se.dykstrom.ronja.common.model.Piece.QUEEN;
import static se.dykstrom.ronja.common.model.Piece.ROOK;

/**
 * Represents a chess position, including the move number, the active color,
 * castling rights, and a possible 'en passant' target square.
 * <p>
 * A position is mutable, so that the search can reuse the same instances instead of
 * allocating one for every move. Methods that return {@code void} change this position.
 * No method shares state between two positions. Use {@link #copy()} to keep a position
 * that someone else may change, for example the current position of a {@link Game}.
 * <p>
 * Rules:
 * <p>
 * - A number of longs (bitboards) are used to store the positions.
 * - Bit 00 corresponds to square a1,
 * 01                       b1,
 * 07                       h1,
 * 08                       a2,
 * 56                       a8,
 * 62                       g8,
 * 63                       h8.
 * - The toString() method draws chess boards with white at the bottom.
 * - This means the board will look like this:
 * <p>
 * a8 b8 c8 d8 e8 f8 g8 h8
 * .  .  .  .  .  .  .  .
 * .  .  .  .  .  .  .  .
 * .  .  .  .  .  .  .  .
 * a2 b2 c2 d2 e2 f2 g2 h2
 * a1 b1 c1 d1 e1 f1 g1 h1
 * <p>
 * or:
 * <p>
 * 56 57 58 59 60 61 62 63
 * .  .  .  .  .  .  .  .
 * .  .  .  .  .  .  .  .
 * .  .  .  .  .  .  .  .
 * 08 09 10 11 12 13 14 15
 * 00 01 02 03 04 05 06 07
 *
 * @author Johan Dykstrom
 */
public class Position {

    /**
     * Bit masks for manipulating castling rights.
     */
    private static final long WKS_CASTLING_MASK = 1L;
    private static final long WQS_CASTLING_MASK = 1L << 1L;
    private static final long BKS_CASTLING_MASK = 1L << 2L;
    private static final long BQS_CASTLING_MASK = 1L << 3L;

    /**
     * Bit mask for manipulating active color.
     */
    private static final long ACTIVE_COLOR_MASK = 1L << 4L;

    /**
     * A bitset of flags that define the values below.
     * <p>
     * - Bit 00-01 - castling rights for white (1 = yes, 0 = no)
     * - Bit 02-03 - castling rights for black (1 = yes, 0 = no)
     * - Bit 04    - active color (1 = white, 0 = black)
     */
    private long flags;

    /**
     * Bitboards representing the squares occupied by different pieces.
     */
    private long bishop;
    private long king;
    private long knight;
    private long pawn;
    private long queen;
    private long rook;

    /**
     * Bitboards representing the squares occupied by white/black pieces.
     */
    private long white;
    private long black;

    /**
     * Bitboards representing the squares attacked by white/black pieces.
     */
    private long whiteAttack;
    private long blackAttack;

    /**
     * The ID of the 'en passant' target square, or 0 if 'en passant' is not allowed in this position.
     */
    private long enPassantSquare;

    /**
     * The number of the full move, starts at 1.
     */
    private int fullMoveNumber;

    /**
     * The number of half moves since the last pawn advance or capture.
     */
    private int halfMoveClock;

    /**
     * Used to find attacked squares.
     */
    private static final AttackGenerator ATTACK_GENERATOR = new AttackGenerator();

    private Position() { }

    /**
     * Returns a new position with no pieces, no castling rights and no 'en passant' square, and with
     * white to move. The attack bitboards are empty.
     */
    public static Position empty() {
        Position position = new Position();
        position.fullMoveNumber = 1;
        position.flags = ACTIVE_COLOR_MASK;
        return position;
    }

    /**
     * Returns a new instance of the start position.
     */
    public static Position start() {
        Position position = new Position();
        position.bishop = Square.C1 | Square.F1 | Square.C8 | Square.F8;
        position.king = Square.E1 | Square.E8;
        position.knight = Square.B1 | Square.G1 | Square.B8 | Square.G8;
        position.pawn = Board.RANK_2 | Board.RANK_7;
        position.queen = Square.D1 | Square.D8;
        position.rook = Square.A1 | Square.A8 | Square.H1 | Square.H8;
        position.white = Board.RANK_1 | Board.RANK_2;
        position.black = Board.RANK_7 | Board.RANK_8;
        position.fullMoveNumber = 1;
        position.flags = WKS_CASTLING_MASK | WQS_CASTLING_MASK | BKS_CASTLING_MASK | BQS_CASTLING_MASK | ACTIVE_COLOR_MASK;
        position.updateAttackBitboards();
        return position;
    }

    /**
     * Creates a new position by making the given moves. The first move must
     * be a white move, the second must be a black move etc.
     *
     * @param moves The moves to make after setting up the initial position.
     * @throws IllegalMoveException If any of the given moves is illegal.
     */
    public static Position of(String[] moves) throws IllegalMoveException {
        return Position.of(Arrays.asList(moves));
    }

    /**
     * Creates a new position by making the given moves. The first move must
     * be a white move, the second must be a black move etc.
     *
     * @param moves The moves to make after setting up the initial position.
     * @throws IllegalMoveException If any of the given moves is illegal.
     */
    public static Position of(List<String> moves) throws IllegalMoveException {
        Position position = Position.start();
        for (String move : moves) {
            position.makeMove(MoveParser.parse(move, position));
        }
        return position;
    }

    /**
     * Returns a new position that is equal to this one. Later changes to one of them do not affect the other.
     */
    public Position copy() {
        Position position = new Position();
        position.copyFrom(this);
        return position;
    }

    /**
     * Changes this position to be equal to the given position, which remains unchanged.
     */
    public void copyFrom(Position source) {
        bishop = source.bishop;
        king = source.king;
        knight = source.knight;
        pawn = source.pawn;
        queen = source.queen;
        rook = source.rook;
        white = source.white;
        black = source.black;
        whiteAttack = source.whiteAttack;
        blackAttack = source.blackAttack;
        enPassantSquare = source.enPassantSquare;
        fullMoveNumber = source.fullMoveNumber;
        halfMoveClock = source.halfMoveClock;
        flags = source.flags;
    }

    /**
     * Makes the given move in this position. There is no way to unmake the move. To be able to
     * go back, make the move in another instance with {@link #makeMoveFromPosition(Position, int)}.
     *
     * @param move The move to make.
     */
    public void makeMove(int move) {
        makeMoveFromPosition(this, move);
    }

    /**
     * Changes this position to the position that arises when making the given move in {@code source}.
     * The previous contents of this position are lost. The {@code source} remains unchanged, unless it
     * is this position.
     *
     * @param source The position to make the move in.
     * @param move The move to make.
     */
    // The switches update six local bitboards. Splitting them into methods would need an array
    // or a holder object for every move made during the search.
    @SuppressWarnings("checkstyle:CyclomaticComplexity")
    public void makeMoveFromPosition(Position source, int move) {
        long from = Move.getFrom(move);
        long to = Move.getTo(move);
        boolean isWhiteMove = source.isWhiteMove();

        int fromPiece = Move.getPiece(move);
        int toPiece = source.getPiece(to);

        long white = source.white;
        long black = source.black;
        long bishop = source.bishop;
        long king = source.king;
        long knight = source.knight;
        long queen = source.queen;
        long pawn = source.pawn;
        long rook = source.rook;

        // Update white/black bitboards
        if (isWhiteMove) {
            white = white ^ from | to;
        } else {
            black = black ^ from | to;
        }

        // Move the piece
        switch (fromPiece) {
            case BISHOP:
                bishop = bishop ^ from | to;
                break;
            case KING:
                king = king ^ from | to;
                break;
            case KNIGHT:
                knight = knight ^ from | to;
                break;
            case PAWN:
                pawn = pawn ^ from | to;
                break;
            case QUEEN:
                queen = queen ^ from | to;
                break;
            case ROOK:
                rook = rook ^ from | to;
                break;
            default:
                break;
        }

        // If there was a piece on the to square (a capture)
        if (toPiece != 0) {
            // Update white/black bitboards to remove the piece that has been captured
            if (isWhiteMove) {
                black = black ^ to;
            } else {
                white = white ^ to;
            }

            // If the captured piece was not the same as the capturing piece, remove it
            if (toPiece != fromPiece) {
                switch (toPiece) {
                    case BISHOP:
                        bishop = bishop ^ to;
                        break;
                    case KING:
                        king = king ^ to;
                        break;
                    case KNIGHT:
                        knight = knight ^ to;
                        break;
                    case PAWN:
                        pawn = pawn ^ to;
                        break;
                    case QUEEN:
                        queen = queen ^ to;
                        break;
                    case ROOK:
                        rook = rook ^ to;
                        break;
                    default:
                        break;
                }
            }
        }

        // Promotion
        if (Move.isPromotion(move)) {
            // Remove the pawn
            pawn = pawn ^ to;

            // Add promotion piece
            switch (Move.getPromoted(move)) {
                case Piece.BISHOP:
                    bishop = bishop | to;
                    break;
                case Piece.KNIGHT:
                    knight = knight | to;
                    break;
                case Piece.QUEEN:
                    queen = queen | to;
                    break;
                case Piece.ROOK:
                    rook = rook | to;
                    break;
                default:
                    throw new IllegalArgumentException("invalid promotion piece: " + Move.getPromoted(move));
            }
        }

        // Castling
        else if (Move.isCastling(move)) {
            if (to == Square.G1) {          // White king-side castling
                rook = rook ^ Square.H1 | Square.F1;
                white = white ^ Square.H1 | Square.F1;
            } else if (to == Square.C1) {   // White queen-side castling
                rook = rook ^ Square.A1 | Square.D1;
                white = white ^ Square.A1 | Square.D1;
            } else if (to == Square.G8) {   // Black king-side castling
                rook = rook ^ Square.H8 | Square.F8;
                black = black ^ Square.H8 | Square.F8;
            } else if (to == Square.C8) {   // Black queen-side castling
                rook = rook ^ Square.A8 | Square.D8;
                black = black ^ Square.A8 | Square.D8;
            } else {
                throw new IllegalArgumentException("invalid castling square: " + Square.idToName(to));
            }
        }

        // En passant
        else if (Move.isEnPassant(move)) {
            // Update white/black bitboards to remove the pawn that has been captured
            // This pawn is not on the 'to' square, but one square closer to the
            // center of the board, so we shift the 'to' square towards the center
            if (isWhiteMove) {
                black = black ^ Square.south(to);
                pawn = pawn ^ Square.south(to);
            } else {
                white = white ^ Square.north(to);
                pawn = pawn ^ Square.north(to);
            }
        }

        // Store the result. The source can be this position, so read each source field before writing it
        this.bishop = bishop;
        this.king = king;
        this.knight = knight;
        this.pawn = pawn;
        this.queen = queen;
        this.rook = rook;
        this.white = white;
        this.black = black;
        this.enPassantSquare = calculateEnPassantSquare(isWhiteMove, fromPiece, from, to);
        this.fullMoveNumber = isWhiteMove ? source.fullMoveNumber : source.fullMoveNumber + 1;
        this.halfMoveClock = isPawnMoveOrCapture(fromPiece, toPiece) ? 0 : source.halfMoveClock + 1;

        // Update castling rights and flip sides
        this.flags = calculateCastlingRights(from, to, source.flags) ^ ACTIVE_COLOR_MASK;

        updateAttackBitboards();
    }

    /**
     * Computes the attack bitboards from the pieces. The position must have both kings.
     * Call this method after placing pieces with {@link #setPieceAndColor(long, int, Color)},
     * which leaves the attack bitboards as they are.
     */
    public void updateAttackBitboards() {
        whiteAttack = ATTACK_GENERATOR.getAttackedSquares(Color.WHITE, this);
        blackAttack = ATTACK_GENERATOR.getAttackedSquares(Color.BLACK, this);
    }

    /**
     * Returns a bitboard of the squares occupied by bishops of both colors.
     */
    public long bishop() {
        return bishop;
    }

    /**
     * Returns a bitboard of the squares occupied by the kings.
     */
    public long king() {
        return king;
    }

    /**
     * Returns a bitboard of the squares occupied by knights of both colors.
     */
    public long knight() {
        return knight;
    }

    /**
     * Returns a bitboard of the squares occupied by pawns of both colors.
     */
    public long pawn() {
        return pawn;
    }

    /**
     * Returns a bitboard of the squares occupied by queens of both colors.
     */
    public long queen() {
        return queen;
    }

    /**
     * Returns a bitboard of the squares occupied by rooks of both colors.
     */
    public long rook() {
        return rook;
    }

    /**
     * Returns a bitboard of the squares occupied by white pieces.
     */
    public long white() {
        return white;
    }

    /**
     * Returns a bitboard of the squares occupied by black pieces.
     */
    public long black() {
        return black;
    }

    /**
     * Returns a bitboard of the squares attacked by white pieces.
     */
    public long whiteAttack() {
        return whiteAttack;
    }

    /**
     * Returns a bitboard of the squares attacked by black pieces.
     */
    public long blackAttack() {
        return blackAttack;
    }

    /**
     * Sets the active color.
     *
     * @param color The new active color, {@code WHITE} or {@code BLACK}.
     */
    public void setActiveColor(Color color) {
        setFlag(ACTIVE_COLOR_MASK, color == Color.WHITE);
    }

    /**
     * Returns the active color, that is, the color to move next: {@code WHITE} or {@code BLACK}.
     *
     * @return The active color.
     */
    public Color getActiveColor() {
        return (isWhiteMove()) ? Color.WHITE : Color.BLACK;
    }

    /**
     * Returns {@code true} if it is white's move, {@code false} otherwise.
     */
    public boolean isWhiteMove() {
        return (flags & ACTIVE_COLOR_MASK) != 0;
    }

    /**
     * Returns {@code true} if this move is a pawn move or a capture, based on the
     * {@code fromPiece} and the {@code toPiece}.
     */
    private static boolean isPawnMoveOrCapture(int fromPiece, int toPiece) {
        return (fromPiece == Piece.PAWN) || (toPiece != 0);
    }

    /**
     * Calculates the new 'en passant' square if the given piece is a pawn that has made a two-square move.
     * Otherwise, this method returns 0, which means 'en passant' not allowed.
     */
    private static long calculateEnPassantSquare(boolean isWhiteMove, int piece, long from, long to) {
        if (isWhiteMove) {
            if ((piece == Piece.PAWN) && ((from & Board.RANK_2) != 0) && ((to & Board.RANK_4) != 0)) {
                return Square.north(from);
            } else {
                return 0;
            }
        } else {
            if ((piece == Piece.PAWN) && ((from & Board.RANK_7) != 0) && ((to & Board.RANK_5) != 0)) {
                return Square.south(from);
            } else {
                return 0;
            }
        }
    }

    /**
     * Returns {@code flags} updated with new castling rights, given that a move was made from square {@code from}
     * to square {@code to}. Moving the king or a rook from its home square clears the matching rights. So does
     * moving to a rook's home square, because that captures the rook, if it is still there.
     */
    private static long calculateCastlingRights(long from, long to, long flags) {
        long fromOrTo = from | to;
        if (((from & Square.E1) | (fromOrTo & Square.H1)) != 0) {
            flags = flags & ~WKS_CASTLING_MASK;
        }
        if (((from & Square.E1) | (fromOrTo & Square.A1)) != 0) {
            flags = flags & ~WQS_CASTLING_MASK;
        }
        if (((from & Square.E8) | (fromOrTo & Square.H8)) != 0) {
            flags = flags & ~BKS_CASTLING_MASK;
        }
        if (((from & Square.E8) | (fromOrTo & Square.A8)) != 0) {
            flags = flags & ~BQS_CASTLING_MASK;
        }
        return flags;
    }

    /**
     * Sets the number of the full move in progress.
     */
    public void setFullMoveNumber(int fullMoveNumber) {
        this.fullMoveNumber = fullMoveNumber;
    }

    /**
     * Returns the number of the full move in progress. This number starts at 1,
     * and is incremented after each black move.
     */
    public int getFullMoveNumber() {
        return fullMoveNumber;
    }

    /**
     * Sets the number of half moves since the last pawn advance or capture.
     */
    public void setHalfMoveClock(int halfMoveClock) {
        this.halfMoveClock = halfMoveClock;
    }

    /**
     * Returns the number of half moves since the last pawn advance or capture.
     */
    public int getHalfMoveClock() {
        return halfMoveClock;
    }

    /**
     * Returns the color of the piece that occupies the given square,
     * or {@code null} if the square is unoccupied.
     *
     * @return The color of the piece that occupies the given square.
     */
    public Color getColor(long square) {
        if ((square & white) != 0) {
            return Color.WHITE;
        } else if ((square & black) != 0) {
            return Color.BLACK;
        } else {
            return null;
        }
    }

    /**
     * Returns the piece that occupies the specified square, or 0 if the square is unoccupied.
     */
    public int getPiece(long square) {
        if ((square & bishop) != 0) {
            return Piece.BISHOP;
        } else if ((square & king) != 0) {
            return Piece.KING;
        } else if ((square & knight) != 0) {
            return Piece.KNIGHT;
        } else if ((square & pawn) != 0) {
            return Piece.PAWN;
        } else if ((square & queen) != 0) {
            return Piece.QUEEN;
        } else if ((square & rook) != 0) {
            return Piece.ROOK;
        } else {
            return 0;
        }
    }

    /**
     * Sets the piece and color on the given square, and replaces any piece that stands there.
     * This method does not update the attack bitboards. See {@link #updateAttackBitboards()}.
     *
     * @param square The square to change.
     * @param piece  The piece to place on the square, may be 0.
     * @param color  The color of the piece, may be {@code null}.
     */
    public void setPieceAndColor(long square, int piece, Color color) {
        // Remove old piece and color
        bishop &= ~square;
        king &= ~square;
        knight &= ~square;
        pawn &= ~square;
        queen &= ~square;
        rook &= ~square;
        white &= ~square;
        black &= ~square;

        // Set new piece
        switch (piece) {
            case BISHOP -> bishop |= square;
            case KING -> king |= square;
            case KNIGHT -> knight |= square;
            case PAWN -> pawn |= square;
            case QUEEN -> queen |= square;
            case ROOK -> rook |= square;
            default -> { }
        }

        // Set new color
        if (color == Color.WHITE) {
            white |= square;
        } else if (color == Color.BLACK) {
            black |= square;
        }
    }

    /**
     * Returns {@code true} if king-side castling is allowed for the given color.
     */
    public boolean isKingSideCastlingAllowed(Color color) {
        if (color == Color.WHITE) {
            return ((flags & WKS_CASTLING_MASK) != 0);
        } else {
            return ((flags & BKS_CASTLING_MASK) != 0);
        }
    }

    /**
     * Returns {@code true} if queen-side castling is allowed for the given color.
     */
    public boolean isQueenSideCastlingAllowed(Color color) {
        if (color == Color.WHITE) {
            return ((flags & WQS_CASTLING_MASK) != 0);
        } else {
            return ((flags & BQS_CASTLING_MASK) != 0);
        }
    }

    /**
     * Sets whether king-side castling is allowed for the given color.
     */
    public void setKingSideCastlingAllowed(Color color, boolean isAllowed) {
        setFlag(color == Color.WHITE ? WKS_CASTLING_MASK : BKS_CASTLING_MASK, isAllowed);
    }

    /**
     * Sets whether queen-side castling is allowed for the given color.
     */
    public void setQueenSideCastlingAllowed(Color color, boolean isAllowed) {
        setFlag(color == Color.WHITE ? WQS_CASTLING_MASK : BQS_CASTLING_MASK, isAllowed);
    }

    /**
     * Sets or clears the flag defined by {@code mask}.
     */
    private void setFlag(long mask, boolean isSet) {
        flags = isSet ? flags | mask : flags & ~mask;
    }

    /**
     * Sets the 'en passant' target square, or 0 if 'en passant' is not allowed.
     */
    public void setEnPassantSquare(long enPassantSquare) {
        this.enPassantSquare = enPassantSquare;
    }

    /**
     * Returns the 'en passant' target square, or 0 if 'en passant' is not allowed
     * in this position. The 'en passant' target square is the square the pawn can
     * move to when doing an 'en passant' capture. For example, if the last pawn
     * move was e2-e4, the 'en passant' target square will be e3.
     */
    public long getEnPassantSquare() {
        return enPassantSquare;
    }

    /**
     * Returns {@code true} if side {@code color} is in check in this position.
     */
    public boolean isCheck(Color color) {
        if (color == Color.WHITE) {
            return (white & king & blackAttack) != 0;
        } else {
            return (black & king & whiteAttack) != 0;
        }
    }

    /**
     * Returns {@code true} if the player that just moved is in check in this position.
     */
    public boolean isIllegalCheck() {
        return isCheck(isWhiteMove() ? Color.BLACK : Color.WHITE);
    }

    /**
     * Returns a hash code that depends on the pieces. A position that is used as a key in a map must therefore not change.
     */
    @Override
    public int hashCode() {
        return (int) (((white) ^
                (black) ^
                (bishop << 1) ^
                (king << 2) ^
                (knight << 3) ^
                (pawn << 4) ^
                (queen << 5) ^
                (rook << 6)) >> 32);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Position that = (Position) obj;
        return ((this.fullMoveNumber == that.fullMoveNumber) &&
                (this.halfMoveClock == that.halfMoveClock) &&
                equalTo(that));
    }

    /**
     * Returns {@code true} if this position is equal to the given position if the full move number
     * and half move clock are ignored.
     *
     * @param that The position to compare with.
     * @return True if the positions are equal.
     */
    public boolean equalTo(Position that) {
        return ((this.flags == that.flags) &&
                (this.enPassantSquare == that.enPassantSquare) &&
                (this.white == that.white) &&
                (this.black == that.black) &&
                (this.bishop == that.bishop) &&
                (this.king == that.king) &&
                (this.knight == that.knight) &&
                (this.pawn == that.pawn) &&
                (this.queen == that.queen) &&
                (this.rook == that.rook));
    }

    @Override
    public String toString() {
        StringBuilder[] ranks = new StringBuilder[8];

        // For each rank
        for (int r = 0; r < 8; r++) {
            ranks[r] = new StringBuilder();
            // For each file
            for (int f = 0; f < 8; f++) {
                long square = Board.getSquareId(f + 1, r + 1);

                // Get piece and color
                int piece = getPiece(square);
                Color color = getColor(square);
                if (color != null) {
                    ranks[r].append(Piece.toSymbol(piece, color)).append(" ");
                } else {
                    ranks[r].append(". ");
                }
            }
        }

        // Turn board upside down, and add a border
        StringBuilder builder = new StringBuilder();
        builder.append(getActiveColor()).append(" ").append(getFullMoveNumber());
        if (getEnPassantSquare() != 0) {
            builder.repeat(" ", 18 - builder.length()).append(Square.idToName(getEnPassantSquare()));
        }
        builder.append("\n");
        builder.append("  -----------------\n");
        for (int r = 7; r >= 0; r--) {
            builder.append(r + 1).append("| ").append(ranks[r].toString()).append("|\n");
        }
        builder.append("  -----------------\n");
        builder.append("   a b c d e f g h");
        return builder.toString();
    }
}
