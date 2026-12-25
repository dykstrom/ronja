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

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.test.AbstractTestCase;
import se.dykstrom.ronja.test.NaiveGenerator;
import se.dykstrom.ronja.test.NaiveGenerator.Direction;
import se.dykstrom.ronja.test.TestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static se.dykstrom.ronja.common.model.Piece.*;
import static se.dykstrom.ronja.common.model.Square.*;

/**
 * This class is for testing bishop moves with the generator classes using JUnit.
 *
 * @author Johan Dykstrom
 * @see AttackGenerator
 * @see FullMoveGenerator
 */
public class GeneratorBishopTest extends AbstractTestCase {

    private static final FullMoveGenerator MOVE_GENERATOR = new FullMoveGenerator();

    private static final AttackGenerator ATTACK_GENERATOR = new AttackGenerator();

    // ------------------------------------------------------------------------

    /**
     * Tests generating bishop moves from position {@link #FEN_START}.
     */
    @Test
    public void testPositionStart() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_START), 0);

        // There should be no moves in this position
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(0, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_E4_E5}.
     */
    @Test
    public void testPosition0() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_E4_E5), 0);

        // There should be 5 moves: Be2, Bd3, Bc4, Bb5, Ba6
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(5, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(BISHOP, F1_IDX, E2_IDX),
                                             Move.create(BISHOP, F1_IDX, D3_IDX),
                                             Move.create(BISHOP, F1_IDX, C4_IDX),
                                             Move.create(BISHOP, F1_IDX, B5_IDX),
                                             Move.create(BISHOP, F1_IDX, A6_IDX));
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_E4_E5_BC4}.
     */
    @Test
    public void testPosition1() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_E4_E5_BC4), 0);

        // There should be 5 moves: Be7, Bd6, Bc5, Bb4, Ba3
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(5, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(BISHOP, F8_IDX, E7_IDX),
                                             Move.create(BISHOP, F8_IDX, D6_IDX),
                                             Move.create(BISHOP, F8_IDX, C5_IDX),
                                             Move.create(BISHOP, F8_IDX, B4_IDX),
                                             Move.create(BISHOP, F8_IDX, A3_IDX));
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_E4_E5_BC4_BA3}.
     */
    @Test
    public void testPosition2() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_E4_E5_BC4_BA3), 0);

        // There should be 9 moves: Ba6, Bb5, Bb3, Bd5, Be6, Bxf7, Bd3, Be2, Bf1
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(9, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_E4_E5_BC4_BA3_B4}.
     */
    @Test
    public void testPosition3() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_E4_E5_BC4_BA3_B4), 0);

        // There should be 3 moves: Bxb4, Bb2, Bxc1
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(3, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.createCapture(BISHOP, A3_IDX, B4_IDX, PAWN),
                                             Move.create(BISHOP, A3_IDX, B2_IDX),
                                             Move.createCapture(BISHOP, A3_IDX, C1_IDX, BISHOP));
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_END_GAME_1}.
     */
    @Test
    public void testPositionEndGame1() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_END_GAME_1), 0);

        // There should be 13 moves: Ba8, Bb7, Bc6, Ba2, Bb3, Bc4, Be6, Bf7, Bg8, Be4, Bf3, Bg2, Bh1
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(13, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_END_GAME_2}.
     */
    @Test
    public void testPositionEndGame2() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_END_GAME_2), 0);

        // There should be 13 moves: Bb8, Bc7, Bd6, Ba1, Bb2, Bc3, Bd4, Bf6, Bg7, Bh8, Bf4, Bg3, Bh2
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(13, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_OPENING_0}.
     */
    @Test
    public void testOpening0() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_OPENING_0), 0);

        // There should be 12 moves: Ba6, Ba4, Bxc6, Bc4, Bd3, Be2, Bf1, Bd2, Be3, Bf4, Bg5, Bh6
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(12, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Tests generating bishop moves from position {@link #FEN_CAPTURE_IN_CORNER}.
     */
    @Test
    public void testCaptureInCorner() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_CAPTURE_IN_CORNER), 0);

        // There should be 5 moves: Bxa8, Bb7, Bxb5, Bxd7, Bd5
        MOVE_GENERATOR.generateBishopMoves();
        assertEquals(5, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.createCapture(BISHOP, C6_IDX, A8_IDX, ROOK),
                                             Move.create(BISHOP, C6_IDX, B7_IDX),
                                             Move.createCapture(BISHOP, C6_IDX, B5_IDX, PAWN),
                                             Move.createCapture(BISHOP, C6_IDX, D7_IDX, BISHOP),
                                             Move.create(BISHOP, C6_IDX, D5_IDX));
    }

    // ------------------------------------------------------------------------

    /**
     * Tests finding squares attacked by a bishop in position {@link #FEN_START}.
     */
    @Test
    public void testAttackPositionStart() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_START));
        assertEquals(Square.B2 | Square.D2 | Square.E2 | Square.G2,
                ATTACK_GENERATOR.getAllBishopAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_START));
        assertEquals(Square.B7 | Square.D7 | Square.E7 | Square.G7,
                ATTACK_GENERATOR.getAllBishopAttacks());
    }

    /**
     * Tests finding squares attacked by a bishop in position {@link #FEN_MIDDLE_GAME_0}.
     */
    @Test
    public void testAttackPositionMiddleGame0() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_MIDDLE_GAME_0));
        assertEquals(Square.E2 | Square.D3 | Square.C4 | Square.G2 |
                        Square.F4 | Square.E3 | Square.F6 | Square.H6 | Square.H4,
                ATTACK_GENERATOR.getAllBishopAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_MIDDLE_GAME_0));
        assertEquals(Square.A6 | Square.A8 | Square.C8 | Square.C6 | Square.D5 |
                        Square.E7 | Square.G7,
                ATTACK_GENERATOR.getAllBishopAttacks());
    }

    // ------------------------------------------------------------------------

    /**
     * Tests a lone bishop on each square of an empty board. It has 7 moves on the edge,
     * and two more for each step towards the centre.
     */
    @ParameterizedTest
    @EnumSource(Color.class)
    public void testSquareSweep(Color color) {
        for (int from = 0; from < MAX_SQUARES; from++) {
            Position position = TestUtils.withPiece(emptyPosition(color), indexToId(from), BISHOP, color);
            assertBishopMovesAndAttacks(position, from);
            assertEquals(7 + 2 * distanceToEdge(from), MOVE_GENERATOR.getMoveIndex(), FenParser.format(position));
        }
    }

    /**
     * Tests a bishop with every pattern of blockers along one ray: each square of the ray is empty,
     * or holds a knight of either colour. The rest of the board is empty.
     */
    @ParameterizedTest(name = "{0} bishop on {1}, blockers to the {2}")
    @MethodSource("blockerRays")
    public void testSlidingBlockers(Color color, String origin, Direction direction) {
        int from = nameToIndex(origin);
        Position base = TestUtils.withPiece(emptyPosition(color), indexToId(from), BISHOP, color);
        for (Position position : blockerPatterns(base, NaiveGenerator.ray(from, direction))) {
            assertBishopMovesAndAttacks(position, from);
        }
    }

    static Stream<Arguments> blockerRays() {
        return blockerRaysFor(NaiveGenerator.BISHOP_DIRECTIONS);
    }

    /**
     * Asserts that both generators agree with {@link NaiveGenerator} on the bishop on square {@code from},
     * which must be the only bishop of the side to move.
     */
    private static void assertBishopMovesAndAttacks(Position position, int from) {
        MOVE_GENERATOR.setup(position, 0);
        MOVE_GENERATOR.generateBishopMoves();
        assertExactlyGeneratedMoves(NaiveGenerator.slidingMoves(position, from), MOVE_GENERATOR, position);

        ATTACK_GENERATOR.setup(position.getActiveColor(), position);
        assertEquals(NaiveGenerator.slidingAttacks(position, from), ATTACK_GENERATOR.getAllBishopAttacks(),
                () -> FenParser.format(position));
    }

    /**
     * Returns the number of squares between square {@code index} and the nearest edge of the board:
     * 0 for a square on the edge, and 3 for the four centre squares.
     */
    private static int distanceToEdge(int index) {
        int file = index % 8;
        int rank = index / 8;
        return Math.min(Math.min(file, 7 - file), Math.min(rank, 7 - rank));
    }
}
