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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import se.dykstrom.ronja.common.model.Board;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Piece;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.test.AbstractTestCase;
import se.dykstrom.ronja.test.NaiveGenerator;
import se.dykstrom.ronja.test.TestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.common.model.Piece.PAWN;
import static se.dykstrom.ronja.common.model.Square.A2_IDX;
import static se.dykstrom.ronja.common.model.Square.H7_IDX;
import static se.dykstrom.ronja.common.model.Square.MAX_SQUARES;
import static se.dykstrom.ronja.common.model.Square.idToIndex;
import static se.dykstrom.ronja.common.model.Square.indexToId;

/**
 * This class is for testing pawn moves with the generator classes using JUnit.
 *
 * @author Johan Dykstrom
 * @see AttackGenerator
 * @see FullMoveGenerator
 */
public class GeneratorPawnTest extends AbstractTestCase {

    private static final FullMoveGenerator MOVE_GENERATOR = new FullMoveGenerator();

    private static final AttackGenerator ATTACK_GENERATOR = new AttackGenerator();

    // ------------------------------------------------------------------------

    /**
     * Tests generating pawn moves from position {@link #FEN_START}.
     */
    @Test
    public void testPositionStart() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_START), 0);

        // There should be 16 possible pawn moves in this position
        MOVE_GENERATOR.generatePawnMoves();
        assertEquals(16, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Tests 'en passant' captures for White.
     */
    @Test
    public void testEnPassantWhite() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WEP_E5D6), 0);

        // There should be no normal pawn moves
        int count = MOVE_GENERATOR.getNormalPawnMoves(Square.E5);
        assertEquals(0, count);

        // There should be one 'en passant' move: exd6 e.p.
        long square = MOVE_GENERATOR.getEnPassantPawnMove(Square.E5);
        assertEquals(Square.D6, square);
    }

    /**
     * Tests 'en passant' captures for Black.
     */
    @Test
    public void testEnPassantBlack() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BEP_D4C3), 0);

        // There should be one normal move: d3
        int count = MOVE_GENERATOR.getNormalPawnMoves(Square.D4);
        assertEquals(1, count);
        // We cannot check the move, because it is stored in a private field

        // There should be one 'en passant' move: dxc3 e.p.
        long square = MOVE_GENERATOR.getEnPassantPawnMove(Square.D4);
        assertEquals(Square.C3, square);
    }

	/**
	 * Tests promotion moves for White.
	 */
    @Test
	public void testPromotionWhite() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WP_D7D8_OR_D7C8), 0);

        // Get all possible pawn moves
        MOVE_GENERATOR.generatePawnMoves();
        assertTrue(MOVE_GENERATOR.getMoveIndex() > 8);

        // Save the promotion pieces
        Set<Integer> d7d8 = new HashSet<>();
        Set<Integer> d7c8 = new HashSet<>();
        for (int i = 0; i < MOVE_GENERATOR.getMoveIndex(); i++) {
            int move = MOVE_GENERATOR.moves[0][i];
            if ((Move.getFrom(move) == Square.D7) && (Move.getTo(move) == Square.D8)) {
                d7d8.add(Move.getPromoted(move));
            } else if ((Move.getFrom(move) == Square.D7) && (Move.getTo(move) == Square.C8)) {
                d7c8.add(Move.getPromoted(move));
            }
        }

        // There should be exactly 4 promotion pieces
        assertEquals(4, d7d8.size());
        assertEquals(4, d7c8.size());

        assertTrue(d7d8.contains(Piece.BISHOP));
        assertTrue(d7d8.contains(Piece.KNIGHT));
        assertTrue(d7d8.contains(Piece.ROOK));
        assertTrue(d7d8.contains(Piece.QUEEN));

        assertTrue(d7c8.contains(Piece.BISHOP));
        assertTrue(d7c8.contains(Piece.KNIGHT));
        assertTrue(d7c8.contains(Piece.ROOK));
        assertTrue(d7c8.contains(Piece.QUEEN));
	}

    /**
     * Tests promotion moves for Black.
     */
    @Test
    public void testPromotionBlack() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BP_A2A1), 0);

        // Get all possible pawn moves
        MOVE_GENERATOR.generatePawnMoves();
        assertTrue(MOVE_GENERATOR.getMoveIndex() > 4);

        // Save the promotion pieces
        Set<Integer> promotionPieces = new HashSet<>();
        for (int i = 0; i < MOVE_GENERATOR.getMoveIndex(); i++) {
            int move = MOVE_GENERATOR.moves[0][i];
            if ((Move.getFrom(move) == Square.A2) && (Move.getTo(move) == Square.A1)) {
                promotionPieces.add(Move.getPromoted(move));
            }
        }

        // There should be exactly 4 promotion pieces
        assertEquals(4, promotionPieces.size());

        assertTrue(promotionPieces.contains(Piece.BISHOP));
        assertTrue(promotionPieces.contains(Piece.KNIGHT));
        assertTrue(promotionPieces.contains(Piece.ROOK));
        assertTrue(promotionPieces.contains(Piece.QUEEN));
    }

    /**
     * Test finding squares attacked by a pawn in position {@link #FEN_START}.
     */
    @Test
    public void testAttackPositionStart() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_START));
        assertEquals(Square.A3 | Square.B3 | Square.C3 | Square.D3 | Square.E3 | Square.F3 | Square.G3 | Square.H3,
                ATTACK_GENERATOR.getAllPawnAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_START));
        assertEquals(Square.A6 | Square.B6 | Square.C6 | Square.D6 | Square.E6 | Square.F6 | Square.G6 | Square.H6,
                ATTACK_GENERATOR.getAllPawnAttacks());
    }

    /**
     * Test finding squares attacked by a pawn in position {@link #FEN_END_GAME_0}.
     */
    @Test
    public void testAttackEndGame0() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_END_GAME_0));
        assertEquals(Square.A5 | Square.C5 | Square.E3 | Square.G3 | Square.E6 | Square.G6 | Square.F4 | Square.H4,
                ATTACK_GENERATOR.getAllPawnAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_END_GAME_0));
        assertEquals(Square.A4 | Square.C4 | Square.B6 | Square.D6 | Square.C5 | Square.E5,
                ATTACK_GENERATOR.getAllPawnAttacks());
    }

    /**
     * Test finding squares attacked by a pawn in position {@link #FEN_END_GAME_3}.
     */
    @Test
    public void testAttackEndGame3() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_END_GAME_3));
        assertEquals(Square.B6 | Square.D6 | Square.G5,
                ATTACK_GENERATOR.getAllPawnAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_END_GAME_3));
        assertEquals(Square.B5 | Square.A1 | Square.C1 | Square.C2 | Square.E2 | Square.G2 | Square.G4,
                ATTACK_GENERATOR.getAllPawnAttacks());
    }

    // ------------------------------------------------------------------------

    /**
     * Tests a lone pawn on each square of an empty board that a pawn can stand on. It has two moves
     * on its start rank, four promotions on the rank before the last, and one move elsewhere.
     */
    @ParameterizedTest
    @EnumSource(Color.class)
    public void testSquareSweep(Color color) {
        for (int from = A2_IDX; from <= H7_IDX; from++) {
            Position position = TestUtils.withPiece(emptyPosition(color), indexToId(from), PAWN, color);

            MOVE_GENERATOR.setup(position, 0);
            MOVE_GENERATOR.generatePawnMoves();
            assertExactlyGeneratedMoves(NaiveGenerator.pawnMoves(position, from), MOVE_GENERATOR, position);
            int relativeRank = relativeRank(color, from / 8 + 1);
            int expectedCount = relativeRank == 2 ? 2 : relativeRank == 7 ? 4 : 1;
            assertEquals(expectedCount, MOVE_GENERATOR.getMoveIndex(), FenParser.format(position));

            ATTACK_GENERATOR.setup(color, position);
            assertEquals(NaiveGenerator.pawnAttacks(position, from), ATTACK_GENERATOR.getAllPawnAttacks(), FenParser.format(position));
        }
    }

    /**
     * Tests one pawn in every combination of its surroundings. The pawn stands on the a-file, the
     * d-file or the h-file, and on its start rank, its fifth rank or its seventh rank, counted from
     * its own side. Around it:
     * <ul>
     * <li>The square ahead is empty, or holds a knight of either colour</li>
     * <li>On the start rank, the same goes for the square two steps ahead</li>
     * <li>The same goes for the two squares that the pawn captures on. The test finds these two squares
     *     by adding to the square index, as the generator does. For a pawn on the a-file or the h-file,
     *     one of them is therefore on the other side of the board, where the pawn must not capture</li>
     * <li>On the fifth rank, there is no 'en passant' square, or an enemy pawn has just made a double
     *     step on any one of the eight files. The test skips a double step that the other pieces make
     *     impossible</li>
     * </ul>
     */
    @ParameterizedTest(name = "{0} pawn on the {1}-file, on its rank {2}")
    @MethodSource("pawnFilesAndRanks")
    public void testPawnMatrix(Color color, char file, int relativeRank) {
        int from = idToIndex(Board.getSquareId(file - 'a' + 1, relativeRank(color, relativeRank)));
        int forward = color == Color.WHITE ? 8 : -8;
        Position lonePawn = TestUtils.withPiece(emptyPosition(color), indexToId(from), PAWN, color);

        List<Integer> squaresAround = new ArrayList<>(List.of(from + forward, from + forward - 1, from + forward + 1));
        if (relativeRank == 2) {
            squaresAround.add(from + 2 * forward);
        }
        squaresAround.removeIf(index -> index < 0 || index >= MAX_SQUARES);

        int numberOfEnPassantMoves = 0;
        for (Position surrounded : blockerPatterns(lonePawn, squaresAround)) {
            for (int doubleStepFile = 0; doubleStepFile <= (relativeRank == 5 ? 8 : 0); doubleStepFile++) {
                Position position = doubleStepFile == 0 ? surrounded : withDoubleStep(surrounded, color.flip(), doubleStepFile);
                if (position == null) {
                    continue;
                }
                List<Integer> expectedMoves = NaiveGenerator.pawnMoves(position, from);

                MOVE_GENERATOR.setup(position, 0);
                MOVE_GENERATOR.generatePawnMoves();
                assertExactlyGeneratedMoves(expectedMoves, MOVE_GENERATOR, position);
                numberOfEnPassantMoves += (int) expectedMoves.stream().filter(Move::isEnPassant).count();
            }
        }

        // A pawn on its fifth rank can capture 'en passant' to each side that has a file, if the square
        // ahead on that side is empty. The two or three other squares around it are then in any of 3 states.
        int numberOfSides = (file == 'a' || file == 'h') ? 1 : 2;
        assertEquals(relativeRank == 5 ? numberOfSides * 9 : 0, numberOfEnPassantMoves);
    }

    static Stream<Arguments> pawnFilesAndRanks() {
        List<Arguments> arguments = new ArrayList<>();
        for (Color color : Color.values()) {
            for (char file : new char[]{'a', 'd', 'h'}) {
                for (int relativeRank : new int[]{2, 5, 7}) {
                    arguments.add(Arguments.of(color, file, relativeRank));
                }
            }
        }
        return arguments.stream();
    }

    /**
     * Returns {@code position} after a pawn of the given colour has made a double step on the given
     * file (1-8): the pawn stands on its fourth rank, and the square behind it is the 'en passant'
     * square. Returns {@code null} if a piece stands on the square that the pawn came from, crossed
     * or landed on, because then the pawn cannot have made that move.
     */
    private static Position withDoubleStep(Position position, Color color, int file) {
        long startSquare = Board.getSquareId(file, relativeRank(color, 2));
        long crossedSquare = Board.getSquareId(file, relativeRank(color, 3));
        long landingSquare = Board.getSquareId(file, relativeRank(color, 4));
        if (((position.white() | position.black()) & (startSquare | crossedSquare | landingSquare)) != 0) {
            return null;
        }
        Position result = TestUtils.withPiece(position, landingSquare, PAWN, color);
        result.setEnPassantSquare(crossedSquare);
        return result;
    }

    /**
     * Returns the rank (1-8) that is rank {@code rank} counted from the home rank of {@code color}.
     * The same method converts the other way.
     */
    private static int relativeRank(Color color, int rank) {
        return color == Color.WHITE ? rank : 9 - rank;
    }
}
