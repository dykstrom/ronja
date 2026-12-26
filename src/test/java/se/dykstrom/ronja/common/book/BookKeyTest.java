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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.test.AbstractTestCase;

import java.text.ParseException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Tests class {@code BookKey}.
 *
 * @author Johan Dykstrom
 * @see BookKey
 */
public class BookKeyTest extends AbstractTestCase {

    /** Compares two positions given as moves from the start position. */
    @ParameterizedTest
    @CsvSource({
            "d2d4 g8f6 g1f3 g7g6 c2c4, d2d4 g8f6 c2c4 g7g6 g1f3",           // Only one order ends with a two-square pawn move
            "c2c4 e7e6 g1f3 d7d5 d2d4 g8f6, d2d4 d7d5 c2c4 e7e6 g1f3 g8f6", // Different half move clocks
            "e2e4 e7e5, e2e3 e7e6 e3e4 e6e5"                                // Different full move numbers
    })
    public void shouldBeEqualForAnotherMoveOrder(String first, String second) throws Exception {
        assertEquals(BookKey.of(Position.of(first.split(" "))), BookKey.of(Position.of(second.split(" "))));
    }

    @Test
    public void shouldNotDependOnMoveCounters() throws Exception {
        Position position = Position.start();
        position.setHalfMoveClock(12);
        position.setFullMoveNumber(34);

        assertEquals(BookKey.of(Position.start()), BookKey.of(position));
    }

    @Test
    public void shouldNotChangeWithPosition() {
        Position position = Position.start();
        BookKey key = BookKey.of(position);

        position.makeMove(MOVE_E2E4);

        assertEquals(BookKey.of(Position.start()), key);
    }

    /** Compares the start position with positions that differ from it in one respect. */
    @ParameterizedTest
    @CsvSource({
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR b KQkq - 0 1", // Side to move
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w Qkq - 0 1",  // Castling rights
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w Kkq - 0 1",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQq - 0 1",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQk - 0 1",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBRN w KQkq - 0 1", // Pieces
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBnR w KQkq - 0 1"  // Color of a piece
    })
    public void shouldDifferFromStartPosition(String fen) throws Exception {
        assertNotEquals(BookKey.of(Position.start()), BookKey.of(FenParser.parse(fen)));
    }

    @ParameterizedTest
    @CsvSource({
            "4k3/8/8/3Pp3/8/8/8/4K3 w - e6 0 1",    // White pawn to the west
            "4k3/8/8/4pP2/8/8/8/4K3 w - e6 0 1",    // White pawn to the east
            "4k3/8/8/8/3pP3/8/8/4K3 b - e3 0 1",    // Black pawn to the west
            "4k3/8/8/8/4Pp2/8/8/4K3 b - e3 0 1",    // Black pawn to the east
            "3rk3/8/8/3PpP2/8/8/8/3K4 w - e6 0 1"   // One pawn is pinned, but the other is not
    })
    public void shouldDependOnPossibleEnPassant(String fen) throws Exception {
        assertNotEquals(keyWithoutEnPassant(fen), BookKey.of(FenParser.parse(fen)));
    }

    @ParameterizedTest
    @CsvSource({
            "4k3/8/8/4p3/8/8/8/4K3 w - e6 0 1",         // No white pawn
            "4k3/8/8/3Np3/8/8/8/4K3 w - e6 0 1",        // Another piece beside the pawn
            "4k3/8/8/3pp3/8/8/8/4K3 w - e6 0 1",        // A pawn of the wrong color beside the pawn
            "4k3/8/7P/p7/8/8/8/4K3 w - a6 0 1",         // A pawn on the other side of the board
            "4k3/8/8/p7/7P/8/8/4K3 w - a6 0 1",
            "4k3/8/8/P6p/8/8/8/4K3 w - h6 0 1",
            "4k3/8/P7/7p/8/8/8/4K3 w - h6 0 1",
            "3rk3/8/8/3Pp3/8/8/8/3K4 w - e6 0 1",       // The pawn is pinned on its file
            "4k3/8/8/K2Pp2r/8/8/8/8 w - e6 0 1"         // Capturing removes both pawns between the king and the rook
    })
    public void shouldNotDependOnImpossibleEnPassant(String fen) throws Exception {
        assertEquals(keyWithoutEnPassant(fen), BookKey.of(FenParser.parse(fen)));
    }

    private static BookKey keyWithoutEnPassant(String fen) throws ParseException {
        Position position = FenParser.parse(fen);
        position.setEnPassantSquare(0);
        return BookKey.of(position);
    }
}
