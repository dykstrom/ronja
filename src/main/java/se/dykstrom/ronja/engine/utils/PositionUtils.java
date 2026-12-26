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

package se.dykstrom.ronja.engine.utils;

import se.dykstrom.ronja.common.model.Board;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.engine.core.FullMoveGenerator;

/**
 * Utility methods related to class {@link Position}.
 *
 * @author Johan Dykstrom
 */
public final class PositionUtils {

    private static final FullMoveGenerator MOVE_GENERATOR = new FullMoveGenerator();

    /** Reused for trying out moves, to avoid an allocation per move in the search. */
    private static final Position TMP_POS = Position.empty();

    private PositionUtils() { }

    /**
     * Returns {@code true} if the given position is legal, that is, the board
     * contains exactly one white king and one black king.
     */
    public static boolean isLegal(Position position) {
        return (Board.popCount(position.king() & position.white()) == 1) && (Board.popCount(position.king() & position.black()) == 1);
    }

    /**
     * Returns {@code true} if the game is over, that is, if the given position is draw or checkmate.
     */
    public static boolean isGameOver(Position position, Game game) {
        return isCheckMate(position) || isDraw(position, game);
    }

    /**
     * Returns {@code true} if the side to move is checkmated in the given position.
     */
    public static boolean isCheckMate(Position position) {
        Color color = position.getActiveColor();

        // If player is not in check, it is not checkmate
        if (!position.isCheck(color)) {
            return false;
        }

        // If we can find a move out of check, it is not checkmate
        int numberOfMoves = MOVE_GENERATOR.generateMoves(position, 0);
        for (int moveIndex = 0; moveIndex < numberOfMoves; moveIndex++) {
            int move = MOVE_GENERATOR.moves[0][moveIndex];
            TMP_POS.makeMoveFromPosition(position, move);
            if (!TMP_POS.isCheck(color)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Returns {@code true} if the given position is a draw.
     */
    public static boolean isDraw(Position position, Game game) {
        return getDrawType(position, game) != null;
    }

    /**
     * Returns a string describing the type of draw in the given position, or {@code null}
     * if the given position is not a draw at all.
     */
    public static String getDrawType(Position position, Game game) {
        if (isDrawByFiftyMoveRule(position)) {
            return "Fifty move rule";
        }

        if (isDrawByLackOfMatingMaterial(position)) {
            return "Insufficient mating material";
        }

        if (isDrawByThreefoldRepetition(position, game)) {
            return "Threefold repetition";
        }

        if (isDrawByStalemate(position)) {
            return "Stalemate";
        }

        return null;
    }

    /**
     * Returns {@code true} if the given position is a draw by stalemate.
     */
    private static boolean isDrawByStalemate(Position position) {
        Color color = position.getActiveColor();

        // If player is in check, it is not stalemate
        if (position.isCheck(color)) {
            return false;
        }

        // If the king can step to a square that is neither occupied by its own pieces nor
        // attacked, it is not stalemate. This check is cheap, and saves generating all
        // moves in almost every position. The attack bitboard is exact for the squares
        // around the king, because a king that is not in check blocks no enemy attack
        if (hasSafeKingSquare(position, color)) {
            return false;
        }

        // If we find a move that is not check, it is not stalemate
        int numberOfMoves = MOVE_GENERATOR.generateMoves(position, 0);
        for (int moveIndex = 0; moveIndex < numberOfMoves; moveIndex++) {
            int move = MOVE_GENERATOR.moves[0][moveIndex];
            TMP_POS.makeMoveFromPosition(position, move);
            if (!TMP_POS.isCheck(color)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns {@code true} if the king of side {@code color} has a neighbouring square that
     * is neither occupied by its own pieces nor attacked by the enemy.
     */
    private static boolean hasSafeKingSquare(Position position, Color color) {
        final long friend = (color == Color.WHITE) ? position.white() : position.black();
        final long attacked = (color == Color.WHITE) ? position.blackAttack() : position.whiteAttack();
        final long king = position.king() & friend;

        // The king and the squares beside it, then the ranks above and below
        final long rank = king | Square.west(king & ~Board.FILE_A) | Square.east(king & ~Board.FILE_H);
        final long neighbours = (rank | Square.north(rank) | Square.south(rank)) & ~king;

        return (neighbours & ~friend & ~attacked) != 0;
    }

    /**
     * Returns {@code true} if the given position is a draw by threefold repetition of position.
     *
     * @param position The position to check.
     * @param game A reference to the current game that contains all positions that have occurred so far.
     * @return True if a draw was found.
     */
    private static boolean isDrawByThreefoldRepetition(Position position, Game game) {
        // The given position is the current one in the game. It can only repeat a position with
        // the same side to move, which is every second one. And it cannot repeat a position from
        // before the last pawn move or capture, which is as far back as the half move clock counts.
        final int last = game.getPositionCount() - 1;
        final int oldest = Math.max(0, last - game.getPosition().getHalfMoveClock());

        int count = 1;
        int index = last - 2;
        while (index >= oldest && count < 3) {
            if (position.equalTo(game.getPositionAt(index))) {
                count++;
            }
            index -= 2;
        }

        return count >= 3;
    }

    /**
     * Returns {@code true} if the given position is a draw by lack of mating material.
     * That is the case if the board has, besides the kings, only bishops that all stand
     * on squares of one colour, whichever side they belong to, or only a single knight.
     */
    private static boolean isDrawByLackOfMatingMaterial(Position position) {
        if (position.pawn() == 0 && position.queen() == 0 && position.rook() == 0) {
            if (position.knight() == 0
                    && ((position.bishop() & Board.LIGHT_SQUARES) == 0 || (position.bishop() & Board.DARK_SQUARES) == 0)) {
                return true;
            }
            return position.bishop() == 0 && Board.popCount(position.knight()) <= 1;
        }
        return false;
    }

    /**
     * Returns {@code true} if the given position is a draw by the fifty move rule.
     */
    private static boolean isDrawByFiftyMoveRule(Position position) {
        return position.getHalfMoveClock() >= 100;
    }
}
