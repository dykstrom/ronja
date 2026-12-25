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

package se.dykstrom.ronja.engine.core;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.test.AbstractTestCase;
import se.dykstrom.ronja.test.NaiveGenerator;
import se.dykstrom.ronja.test.TestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static se.dykstrom.ronja.common.model.Piece.KNIGHT;
import static se.dykstrom.ronja.common.model.Square.*;

/**
 * This class is for testing knight moves with the generator classes using JUnit.
 *
 * @author Johan Dykstrom
 * @see AttackGenerator
 * @see FullMoveGenerator
 */
public class GeneratorKnightTest extends AbstractTestCase {

    private static final AttackGenerator ATTACK_GENERATOR = new AttackGenerator();

    private static final FullMoveGenerator MOVE_GENERATOR = new FullMoveGenerator();

	// ------------------------------------------------------------------------

    /**
     * Test generating knight moves from position {@link #FEN_START}.
     */
    @Test
    public void testPositionStart() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_START), 0);

        MOVE_GENERATOR.generateKnightMoves();
        assertEquals(4, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KNIGHT, B1_IDX, A3_IDX),
                                             Move.create(KNIGHT, B1_IDX, C3_IDX),
                                             Move.create(KNIGHT, G1_IDX, F3_IDX),
                                             Move.create(KNIGHT, G1_IDX, H3_IDX));
    }

    // -----------------------------------------------------------------------

    /**
     * Tests finding squares attacked by a knight in position {@link #FEN_START}.
     */
    @Test
    public void testAttackPositionStart() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_START));
        assertEquals(Square.A3 | Square.C3 | Square.D2 | Square.E2 | Square.F3 | Square.H3,
                ATTACK_GENERATOR.getAllKnightAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_START));
        assertEquals(Square.A6 | Square.C6 | Square.D7 | Square.E7 | Square.F6 | Square.H6,
                ATTACK_GENERATOR.getAllKnightAttacks());
    }

    // -----------------------------------------------------------------------

    /** The number of moves of a lone knight on each square, from a1 to h8. */
    private static final int[] KNIGHT_MOVE_COUNTS = {
        2, 3, 4, 4, 4, 4, 3, 2,
        3, 4, 6, 6, 6, 6, 4, 3,
        4, 6, 8, 8, 8, 8, 6, 4,
        4, 6, 8, 8, 8, 8, 6, 4,
        4, 6, 8, 8, 8, 8, 6, 4,
        4, 6, 8, 8, 8, 8, 6, 4,
        3, 4, 6, 6, 6, 6, 4, 3,
        2, 3, 4, 4, 4, 4, 3, 2
    };

    /**
     * Tests a lone knight on each square of an empty board.
     */
    @ParameterizedTest
    @EnumSource(Color.class)
    public void testSquareSweep(Color color) {
        for (int from = 0; from < MAX_SQUARES; from++) {
            Position position = TestUtils.withPiece(emptyPosition(color), indexToId(from), KNIGHT, color);
            List<Integer> expectedMoves = NaiveGenerator.knightMoves(position, from);

            MOVE_GENERATOR.setup(position, 0);
            MOVE_GENERATOR.generateKnightMoves();
            assertExactlyGeneratedMoves(expectedMoves, MOVE_GENERATOR, position);
            assertEquals(KNIGHT_MOVE_COUNTS[from], MOVE_GENERATOR.getMoveIndex(), FenParser.format(position));

            ATTACK_GENERATOR.setup(color, position);
            assertEquals(toSquares(expectedMoves), ATTACK_GENERATOR.getAllKnightAttacks(), FenParser.format(position));
        }
    }
}
