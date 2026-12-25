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

package se.dykstrom.ronja.common.parser;

import se.dykstrom.ronja.common.model.Board;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Piece;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.engine.core.FullMoveGenerator;
import se.dykstrom.ronja.engine.utils.PositionUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static se.dykstrom.ronja.common.model.Board.getFile;
import static se.dykstrom.ronja.common.model.Board.getFileChar;
import static se.dykstrom.ronja.common.model.Board.getRank;
import static se.dykstrom.ronja.common.model.Color.WHITE;
import static se.dykstrom.ronja.common.model.Piece.PAWN;

/**
 * A class that can parse and format moves specified in Standard Algebraic Notation (SAN).
 *
 * @author Johan Dykstrom
 */
public class SanParser extends AbstractMoveParser {

    private static final Logger TLOG = Logger.getLogger(SanParser.class.getName());

    private static final FullMoveGenerator MOVE_GENERATOR = new FullMoveGenerator();

    /**
     * A piece move: the piece, an optional from file, an optional from rank, an optional
     * capture mark, the to square, and an optional check or mate mark.
     */
    private static final Pattern PIECE_MOVE = Pattern.compile("([BKNRQ])([a-h])?([1-8])?(x)?([a-h][1-8])[+#]?");

    /**
     * Returns {@code true} if the given string of characters is a syntactically
     * valid chess move in standard algebraic notation.
     *
     * @param move The move to validate.
     * @return True if the given string is a syntactically valid move.
     */
    public static boolean isMove(String move) {
        return move.matches("[BKNRQ][a-h]?[1-8]?x?[a-h][1-8][+#]?") ||   // Piece move
               move.matches("([a-h]x)?[a-h][2-7][+#]?") ||               // Pawn move
               move.matches("([a-h]x)?[a-h][18]=[BNRQ][+#]?") ||         // Promotion
               move.matches("O-O(-O)?[+#]?");                            // Castling
    }

    // -----------------------------------------------------------------------
    // Parsing:
    // -----------------------------------------------------------------------

    /**
     * Parses and validates a move specified in SAN format in the given {@code Position}.
     *
     * @param move The move in SAN format.
     * @param position The position when the move is made.
     * @return The parsed move.
     * @throws IllegalMoveException If the given string cannot be parsed as a legal move in SAN format.
     */
    public static int parse(String move, Position position) throws IllegalMoveException {
        TLOG.finest("move: " + move + " position: \n" + position);
        if (isKingSideCastling(move)) {
            return parseCastling(position, Square.G1, Square.G8);
        } else if (isQueenSideCastling(move)) {
            return parseCastling(position, Square.C1, Square.C8);
        } else if (isPieceMove(move)) {
            return parsePieceMove(move, position);
        } else {
            return parsePawnMove(move, position);
        }
    }

    /**
     * Parses a castling move, where the king moves to {@code whiteTo} or {@code blackTo}
     * depending on the active color.
     */
    private static int parseCastling(Position position, long whiteTo, long blackTo) throws IllegalMoveException {
        boolean isWhite = position.getActiveColor() == WHITE;
        long from = isWhite ? Square.E1 : Square.E8;
        long to = isWhite ? whiteTo : blackTo;
        return validateAndCreate(position, from, to, 0, 0);
    }

    /**
     * Parses a move by a knight, bishop, rook, queen or king. The move is the only legal move
     * of that piece to the to square, from the file and rank given, if any. Castling does not
     * count as a king move.
     */
    private static int parsePieceMove(String move, Position position) throws IllegalMoveException {
        Matcher matcher = PIECE_MOVE.matcher(move);
        if (!matcher.matches()) {
            throw new IllegalMoveException("syntax error");
        }
        int piece = Piece.valueOf(matcher.group(1).charAt(0));
        String fromFile = matcher.group(2);
        String fromRank = matcher.group(3);
        boolean captureMark = matcher.group(4) != null;
        long to = Square.nameToId(matcher.group(5));

        List<Integer> candidates = legalPieceMovesTo(piece, to, position).stream()
                .filter(candidate -> isFrom(candidate, fromFile, fromRank))
                .toList();

        String toName = Square.idToName(to);
        if (candidates.isEmpty()) {
            throw new IllegalMoveException("illegal move, no " + Piece.name(piece) + " can move to " + toName);
        }
        if (candidates.size() > 1) {
            throw new IllegalMoveException("ambiguous move, " + candidates.size() + " " + Piece.name(piece) + "s can move to " + toName);
        }
        int result = candidates.getFirst();
        validateCaptureMark(result, captureMark, toName);
        return result;
    }

    /**
     * Returns the legal moves of {@code piece} to {@code to} in this position. A move is legal if it
     * does not leave the king in check, so a pinned piece only counts if it moves along the pin.
     * Castling does not count as a king move.
     */
    private static List<Integer> legalPieceMovesTo(int piece, long to, Position position) {
        List<Integer> moves = new ArrayList<>();
        int numberOfMoves = MOVE_GENERATOR.generateMoves(position, 0);
        for (int moveIndex = 0; moveIndex < numberOfMoves; moveIndex++) {
            int move = MOVE_GENERATOR.moves[0][moveIndex];
            if (Move.getPiece(move) == piece && Move.getTo(move) == to && !Move.isCastling(move) && !isIllegalCheckAfter(move, position)) {
                moves.add(move);
            }
        }
        return moves;
    }

    /**
     * Returns {@code true} if making {@code move} in {@code position} leaves the mover's king in check.
     */
    private static boolean isIllegalCheckAfter(int move, Position position) {
        Position newPosition = position.copy();
        newPosition.makeMove(move);
        return newPosition.isIllegalCheck();
    }

    /**
     * Returns {@code true} if {@code move} starts on {@code fromFile} and {@code fromRank}.
     * A {@code null} file or rank matches any file or rank.
     */
    private static boolean isFrom(int move, String fromFile, String fromRank) {
        long from = Move.getFrom(move);
        return (fromFile == null || getFileChar(from) == fromFile.charAt(0))
               && (fromRank == null || getRank(from) == fromRank.charAt(0) - '0');
    }

    /**
     * Verifies that the move has a capture mark if, and only if, it is a capture.
     */
    private static void validateCaptureMark(int move, boolean captureMark, String toName) throws IllegalMoveException {
        if (captureMark && !Move.isCapture(move)) {
            throw new IllegalMoveException("illegal capture on " + toName);
        }
        if (!captureMark && Move.isCapture(move)) {
            throw new IllegalMoveException("missing capture mark, the move captures on " + toName);
        }
    }

    /**
     * Parses a pawn move.
     */
    private static int parsePawnMove(String move, Position position) throws IllegalMoveException {
        long from;

        // True if the move is a capture
        boolean capture = false;

        if (move.contains("x")) {
            // Pawn capture
            final var fromFileChar = move.charAt(0);
            // Remove from file and 'x'
            move = move.substring(2);
            capture = true;
            from = getPawnCaptureFrom(fromFileChar, move, position);
        } else {
            // Pawn move
            from = getPawnMoveFrom(Square.nameToId(move.substring(0, 2)), position);
        }

        // Get to square
        long to = Square.nameToId(move.substring(0, 2));

        // If capture, verify that there is a piece to capture
        int capturedPiece = capture ? getCapturedPiece(to, position) : 0;

        // Remove check and check mate symbols
        if (move.endsWith("+") || move.endsWith("#")) {
            move = move.substring(0, move.length() - 1);
        }

        // Promotion
        int promotedPiece = 0;
        if (move.contains("=")) {
            promotedPiece = getPromotionPiece(position, from, move.charAt(move.indexOf("=") + 1));
        }

        return validateAndCreate(position, from, to, capturedPiece, promotedPiece);
    }

    /**
     * Returns the from square of a pawn capture. The {@code move} starts with the to square.
     */
    private static long getPawnCaptureFrom(char fromFileChar, String move, Position position)
            throws IllegalMoveException {
        final var toRank = Integer.parseInt(move.substring(1, 2));
        final int fromRank;
        if (position.getActiveColor() == WHITE) {
            fromRank = toRank - 1;
        } else {
            fromRank = toRank + 1;
        }
        final long from = Square.nameToId("" + fromFileChar + fromRank);
        if (position.getPiece(from) != PAWN) {
            throw new IllegalMoveException("illegal pawn move, no pawn on " + Square.idToName(from));
        }
        return from;
    }

    /**
     * Returns the from square of a pawn move that is not a capture.
     */
    private static long getPawnMoveFrom(long to, Position position) throws IllegalMoveException {
        final boolean isWhite = position.getActiveColor() == WHITE;

        // Is there a pawn one rank back?
        long from = isWhite ? Square.south(to) : Square.north(to);
        if (position.getPiece(from) == PAWN) {
            return from;
        }

        // Is there a pawn two ranks back?
        from = isWhite ? Square.south(from) : Square.north(from);
        if (position.getPiece(from) == PAWN) {
            return from;
        }

        throw new IllegalMoveException("illegal pawn move");
    }

    /**
     * Returns the piece captured on square {@code to}, and verifies that the capture is legal.
     */
    private static int getCapturedPiece(long to, Position position) throws IllegalMoveException {
        if (to == position.getEnPassantSquare()) {
            // 'En passant' capture
            return PAWN;
        }

        // Normal capture
        int capturedPiece = position.getPiece(to);

        // The to square must contain a piece,
        // it must not be the king,
        // and it must be of the opposite color
        if ((capturedPiece == 0) || (capturedPiece == Piece.KING) || (position.getColor(to) == position.getActiveColor())) {
            throw new IllegalMoveException("illegal capture");
        }
        return capturedPiece;
    }

    private static int validateAndCreate(Position position, long from, long to, int capturedPiece, int promotedPiece)
            throws IllegalMoveException {
        int piece = position.getPiece(from);
        boolean isCastling = isCastling(piece, from, to);
        boolean isEnPassant = isEnPassant(piece, to, position);

        validate(position, from, to, isCastling);

        // Create the new move
        return create(piece, from, to, capturedPiece, promotedPiece, isCastling, isEnPassant);
    }

    private static boolean isQueenSideCastling(String move) {
        return move.equals("O-O-O");
    }

    private static boolean isKingSideCastling(String move) {
        return move.equals("O-O");
    }

    private static boolean isPieceMove(String move) {
        return !move.isEmpty() && Character.isUpperCase(move.charAt(0));
    }

    // -----------------------------------------------------------------------
    // Formatting:
    // -----------------------------------------------------------------------
    
    /**
     * Formats the given array of moves in SAN format in the context of the given start position.
     *
     * @param startPosition The position of the first move.
     * @param moves The moves to format.
     * @return The formatted moves.
     */
    public static List<String> format(Position startPosition, int... moves) {
        List<String> formattedMoves = new ArrayList<>(moves.length);
        Position position = startPosition.copy();
        for (int move : moves) {
            formattedMoves.add(format(position, move));
            position.makeMove(move);
        }
        return formattedMoves;
    }

    /**
     * Formats the given move in SAN format in the context of the given position.
     * 
     * @param position The current position.
     * @param move The move to format.
     * @return The formatted move.
     */
    public static String format(Position position, int move) {
        if (Move.isCastling(move)) {
            return formatCastlingMove(move);
        } else if (Move.getPiece(move) == PAWN) {
            return formatPawnMove(move, position);
        } else {
            return formatPieceMove(move, position);
        }
    }

    private static String formatCastlingMove(int move) {
        if (Move.getTo(move) == Square.G1 || Move.getTo(move) == Square.G8) {
            return "O-O";
        } else {
            return "O-O-O";
        }
    }

    private static String formatPawnMove(int move, Position position) {
        String fromFile = formatFromFile(move);
        String capture = formatCapture(move);
        String toSquare = formatToSquare(move);
        String promotion = formatPromotion(move);
        String check = formatCheck(move, position);
        return fromFile + capture + toSquare + promotion + check;
    }

    private static String formatPieceMove(int move, Position position) {
        String piece = Character.toString(Piece.toSymbol(Move.getPiece(move)));
        String fromFileOrRank = fileOrRank(move, position);
        String capture = formatCapture(move);
        String toSquare = formatToSquare(move);
        String check = formatCheck(move, position);
        return piece + fromFileOrRank + capture + toSquare + check;
    }

    /**
     * Formats the file or rank specifier for a piece move. This is used when more than one piece of this type
     * can move to the to square.
     */
    private static String fileOrRank(int move, Position position) {
        // Find all squares that a piece of this type could have started from to end up at this to square
        Set<Long> allFromSquares = getAllFromSquares(Move.getPiece(move), Move.getTo(move), position);

        // If there is more than one legal from square, that is, more than one piece that could move to this to square,
        // we must specify the file or rank of the real from square
        if (allFromSquares.size() > 1) {
            long fromSquare = Move.getFrom(move);
            if (isFileUnique(fromSquare, allFromSquares)) {
                return Character.toString(getFileChar(fromSquare));
            } else if (isRankUnique(fromSquare, allFromSquares)) {
                return Integer.toString(getRank(fromSquare));
            } else {
                return Character.toString(getFileChar(fromSquare)) + getRank(fromSquare);
            }
        } else {
            return "";
        }
    }

    /**
     * Returns all squares from which a piece of the given type has a legal move to the given to square,
     * in this position.
     *
     * @param piece The piece to move.
     * @param toSquare The square to move to.
     * @param position The current position.
     * @return All legal from squares.
     */
    static Set<Long> getAllFromSquares(int piece, long toSquare, Position position) {
        Set<Long> squares = new HashSet<>();
        for (int move : legalPieceMovesTo(piece, toSquare, position)) {
            squares.add(Move.getFrom(move));
        }
        return squares;
    }

    /**
     * Returns {@code true} if the file of {@code fromSquare} is unique within all from squares.
     */
    static boolean isFileUnique(Long fromSquare, Set<Long> allFromSquares) {
        int fromFile = getFile(fromSquare);
        return allFromSquares.stream()
                .filter(square -> !square.equals(fromSquare))
                .map(Board::getFile)
                .noneMatch(file -> file == fromFile);
    }

    /**
     * Returns {@code true} if the rank of {@code fromSquare} is unique within all from squares.
     */
    static boolean isRankUnique(Long fromSquare, Set<Long> allFromSquares) {
        int fromRank = getRank(fromSquare);
        return allFromSquares.stream()
                .filter(square -> !square.equals(fromSquare))
                .map(Board::getRank)
                .noneMatch(rank -> rank == fromRank);
    }

    /**
     * Formats the from file for a pawn move. Returns the from file for capture moves,
     * or an empty string for normal moves.
     */
    private static String formatFromFile(int move) {
        return Move.isCapture(move) ? Character.toString(getFileChar(Move.getFrom(move))) : "";
    }

    private static String formatCapture(int move) {
        return Move.isCapture(move) ? "x" : "";
    }

    private static String formatToSquare(int move) {
        return Square.idToName(Move.getTo(move));
    }

    private static String formatPromotion(int move) {
        if (Move.isPromotion(move)) {
            return "=" + Piece.toSymbol(Move.getPromoted(move));
        } else {
            return "";
        }
    }

    private static String formatCheck(int move, Position position) {
        try {
            Position newPosition = position.copy();
            newPosition.makeMove(move);
            if (PositionUtils.isCheckMate(newPosition)) {
                return "#";
            } else if (newPosition.isCheck(newPosition.getActiveColor())) {
                return "+";
            }
        } catch (Exception e) {
            // We failed to make the move, so we don't know the check status here
            return "?";
        }
        return "";
    }
}
