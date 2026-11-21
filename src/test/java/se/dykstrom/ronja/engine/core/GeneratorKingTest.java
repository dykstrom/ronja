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
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import se.dykstrom.ronja.common.model.Board;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.test.AbstractTestCase;
import se.dykstrom.ronja.test.NaiveGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static se.dykstrom.ronja.common.model.Piece.KING;
import static se.dykstrom.ronja.common.model.Piece.KNIGHT;
import static se.dykstrom.ronja.common.model.Piece.ROOK;
import static se.dykstrom.ronja.common.model.Square.*;

/**
 * This class is for testing king moves with the generator classes using JUnit.
 *
 * @author Johan Dykstrom
 * @see AttackGenerator
 * @see FullMoveGenerator
 */
public class GeneratorKingTest extends AbstractTestCase {

    private static final AttackGenerator ATTACK_GENERATOR = new AttackGenerator();

    private static final FullMoveGenerator MOVE_GENERATOR = new FullMoveGenerator();

	// ------------------------------------------------------------------------

    /**
     * Test generating king moves from position {@link #FEN_START}.
     */
    @Test
    public void testPositionStart() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_START), 0);

        // There should be no moves in this position
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(0, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Test king-side castling when it is OK to castle for white.
     */
    @Test
    public void testKSCastlingWhiteOk() throws Exception {
        // WHITE
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WKC_OK), 0);

        // There should be three moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(3, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, E2_IDX), // Ke2
                                             Move.create(KING, E1_IDX, F1_IDX), // Kf1
                                             Move.createCastling(E1_IDX, G1_IDX));  // O-O
    }

    /**
     * Test king-side castling when it is OK to castle for black.
     */
    @Test
    public void testKSCastlingBlackOk() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BKC_OK), 0);

        // There should be four moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(4, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, D7_IDX), // Kd7
                                             Move.create(KING, E8_IDX, E7_IDX), // Ke7
                                             Move.create(KING, E8_IDX, F8_IDX), // Kf8
                                             Move.createCastling(E8_IDX, G8_IDX));  // O-O
    }

    /**
     * Test king-side castling when it is not OK to castle because the king (or rook) has moved.
     */
    @Test
	public void testKSCastlingNokKing() throws Exception {
        // WHITE
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WKC_NOK_K), 0);

		// There should only be two moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, E2_IDX), // Ke2
                                             Move.create(KING, E1_IDX, F1_IDX)); // Kf1

        // BLACK
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BKC_NOK_K), 0);

		// There should only be two moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, E7_IDX), // Ke7
                                             Move.create(KING, E8_IDX, F8_IDX)); // Kf8
    }

    /**
     * Test king-side castling when it is not OK to castle because the rook has been taken.
     * The castling right is still set, so only the missing rook stops the castling move.
     */
    @Test
    public void testKSCastlingNokNoRook() throws Exception {
        // WHITE
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WKC_NOK_NO_ROOK), 0);

        // There should be two moves: Ke2 and Kf1, but not O-O (e1g1)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, E2_IDX), // Ke2
                                             Move.create(KING, E1_IDX, F1_IDX)); // Kf1

        // BLACK
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BKC_NOK_NO_ROOK), 0);

        // There should be three moves: Kd7, Ke7 and Kf8, but not O-O (e8g8)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(3, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, D7_IDX), // Kd7
                                             Move.create(KING, E8_IDX, E7_IDX), // Ke7
                                             Move.create(KING, E8_IDX, F8_IDX)); // Kf8
    }

    /**
     * Test king-side castling when it is not OK to castle because a piece is in the way.
     */
    @Test
	public void testKSCastlingNokPiece() throws Exception {
        // WHITE
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WKC_NOK_P), 0);

		// There should only be two moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, E2_IDX), // Ke2
                                             Move.create(KING, E1_IDX, F1_IDX)); // Kf1

        // BLACK
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BKC_NOK_P), 0);

		// There should only be two moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, E7_IDX), // Ke7
                                             Move.create(KING, E8_IDX, F8_IDX)); // Kf8
    }

    /**
     * Test king-side castling when it is not OK to castle because a square in the middle is checked.
     */
    @Test
    public void testKSCastlingWhiteNokCheck() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WKC_NOK_C), 0);

        // There should be one move: Ke2, but not Kf1 or O-O (e1g1)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(1, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, E2_IDX)); // Ke2
    }

    /**
     * Test king-side castling when it is not OK to castle because the king is in check.
     * The squares that the king moves across are free and not attacked.
     */
    @Test
    public void testKSCastlingNokInCheck() throws Exception {
        // WHITE
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WKC_NOK_IN_CHECK), 0);

        // There should be two moves: Ke2 and Kf1, but not Kd2 or O-O (e1g1)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, E2_IDX), // Ke2
                                             Move.create(KING, E1_IDX, F1_IDX)); // Kf1

        // BLACK
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BKC_NOK_IN_CHECK), 0);

        // There should be two moves: Ke7 and Kf8, but not Kd7 or O-O (e8g8)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, E7_IDX), // Ke7
                                             Move.create(KING, E8_IDX, F8_IDX)); // Kf8
    }

    /**
     * Test king-side castling when it is not OK to castle because a square in the middle is checked.
     */
    @Test
    public void testKSCastlingBlackNokCheck() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BKC_NOK_C), 0);

        // There should be no moves: Ke7, Kf8, and O-O (e8g8) all leave the king in check
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(0, MOVE_GENERATOR.getMoveIndex());
    }

    /**
     * Test queen-side castling when it is OK to castle for white.
     */
    @Test
    public void testQSCastlingWhiteOk() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WQC_OK), 0);

        // There should be two moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, D1_IDX), // Kd1
                                             Move.createCastling(E1_IDX, C1_IDX));  // O-O-O
    }

    /**
     * Test queen-side castling when it is OK to castle for black.
     */
    @Test
    public void testQSCastlingBlackOk() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BQC_OK), 0);

        // There should be three moves
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(3, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, D7_IDX), // Kd7
                                             Move.create(KING, E8_IDX, D8_IDX), // Kd8
                                             Move.createCastling(E8_IDX, C8_IDX));  // O-O-O
    }

    /**
     * Test queen-side castling when is OK to castle for White, even though square B1 is checked.
     */
    @Test
    public void testQSCastlingWhiteOkCheck() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WQC_OK_C_B1), 0);

        // There should be three moves: Kd1 and Ke2, and O-O-O (e1c1)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(3, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, D1_IDX), // Kd1
                                             Move.create(KING, E1_IDX, E2_IDX), // Ke2
                                             Move.createCastling(E1_IDX, C1_IDX)); // O-O-O
    }

    /**
     * Test queen-side castling when is OK to castle for Black, even though square B8 is checked.
     */
    @Test
    public void testQSCastlingBlackOkCheck() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BQC_OK_C_B8), 0);

        // There should be three moves: Kd7 and Kd8, and O-O-O (e8c8)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(3, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, D7_IDX), // Kd7
                                             Move.create(KING, E8_IDX, D8_IDX), // Kd8
                                             Move.createCastling(E8_IDX, C8_IDX)); // O-O-O
    }

    /**
     * Test queen-side castling when it is not OK to castle because the king (or rook) has moved.
     */
    @Test
	public void testQSCastlingNokKing() throws Exception {
        // WHITE
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WQC_NOK_K), 0);

		// There should only be one move
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(1, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, D1_IDX)); // Kd1

        // BLACK
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BQC_NOK_K), 0);

		// There should only be one move
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(1, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, D8_IDX)); // Kd8
    }

    /**
     * Test queen-side castling when it is not OK to castle because a piece is in the way.
     */
    @Test
	public void testQSCastlingNokPiece() throws Exception {
        // WHITE
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WQC_NOK_P), 0);

		// There should only be one move
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(1, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, D1_IDX)); // Kd1

        // BLACK
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BQC_NOK_P), 0);

		// There should only be one move
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(1, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, D8_IDX)); // Kd8
    }

    /**
     * Test queen-side castling when is not OK to castle because a square in
     * the middle is checked.
     */
    @Test
    public void testQSCastlingWhiteNokCheck() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_WQC_NOK_C_C1), 0);

        // There should only be two moves: Kd1 and Ke2, but not O-O-O (e1c1)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(2, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E1_IDX, D1_IDX), // Kd1
                                             Move.create(KING, E1_IDX, E2_IDX)); // Ke2
    }

    /**
     * Test queen-side castling when is not OK to castle because a square in
     * the middle is checked.
     */
    @Test
    public void testQSCastlingBlackNokCheck() throws Exception {
        MOVE_GENERATOR.setup(FenParser.parse(FEN_BQC_NOK_C_C8), 0);

        // There should only be one move: Kd8, but not Kd7 or O-O-O (e8c8)
        MOVE_GENERATOR.generateKingMoves();
        assertEquals(1, MOVE_GENERATOR.getMoveIndex());
        assertGeneratedMoves(MOVE_GENERATOR, Move.create(KING, E8_IDX, D8_IDX)); // Kd8
    }

    // -----------------------------------------------------------------------

    /**
     * Tests finding squares attacked by the king in position {@link #FEN_START}.
     */
    @Test
    public void testAttackPositionStart() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_START));
        assertEquals(Square.D1 | Square.D2 | Square.E2 | Square.F2 | Square.F1,
                ATTACK_GENERATOR.getAllKingAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_START));
        assertEquals(Square.D8 | Square.D7 | Square.E7 | Square.F7 | Square.F8,
                ATTACK_GENERATOR.getAllKingAttacks());
    }

    /**
     * Test finding squares attacked by the king in position {@link #FEN_END_GAME_0}.
     */
    @Test
    public void testAttackEndGame0() throws Exception {
        // WHITE
        ATTACK_GENERATOR.setup(Color.WHITE, FenParser.parse(FEN_END_GAME_0));
        assertEquals(Square.F1 | Square.F2 | Square.G2 | Square.H2 | Square.H1,
                ATTACK_GENERATOR.getAllKingAttacks());

        // BLACK
        ATTACK_GENERATOR.setup(Color.BLACK, FenParser.parse(FEN_END_GAME_0));
        assertEquals(Square.F6 | Square.F7 | Square.F8 | Square.G8 | Square.H8 | Square.H7 | Square.H6 | Square.G6,
                ATTACK_GENERATOR.getAllKingAttacks());
    }

    // ------------------------------------------------------------------------

    /**
     * Tests a lone king on each square of an empty board. It has 3 moves in a corner,
     * 5 moves elsewhere on the edge, and 8 moves on every other square.
     */
    @ParameterizedTest
    @EnumSource(Color.class)
    public void testSquareSweep(Color color) {
        for (int from = 0; from < MAX_SQUARES; from++) {
            Position position = emptyPosition(color).withPieceAndColor(indexToId(from), KING, color);
            List<Integer> expectedMoves = NaiveGenerator.kingMoves(position, from);

            MOVE_GENERATOR.setup(position, 0);
            MOVE_GENERATOR.generateKingMoves();
            assertExactlyGeneratedMoves(expectedMoves, MOVE_GENERATOR, position);
            int filesToMoveTo = (from % 8 == 0 || from % 8 == 7) ? 2 : 3;
            int ranksToMoveTo = (from / 8 == 0 || from / 8 == 7) ? 2 : 3;
            assertEquals(filesToMoveTo * ranksToMoveTo - 1, MOVE_GENERATOR.getMoveIndex(), FenParser.format(position));

            ATTACK_GENERATOR.setup(color, position);
            assertEquals(toSquares(expectedMoves), ATTACK_GENERATOR.getAllKingAttacks(), FenParser.format(position));
        }
    }

    // ------------------------------------------------------------------------

    /** What stands on the corner square that the castling rook starts on. */
    private enum Corner { OWN_ROOK, EMPTY, FOE_ROOK }

    /**
     * Tests castling to one side for one colour, in every combination of these conditions:
     * <ul>
     * <li>The castling right is set, or it is not set while the three other castling rights are</li>
     * <li>No square between the king and the rook is occupied, or one of them holds a knight of either colour</li>
     * <li>No square on the home rank is attacked, or an enemy rook attacks one of the squares from the king's
     *     square to the corner</li>
     * <li>The corner holds a rook of the right colour, no piece, or a rook of the wrong colour</li>
     * </ul>
     * The generator must castle only if the right is set, no square between the king and the rook is occupied,
     * none of the three squares that the king stands on, crosses and lands on is attacked, and the rook is there.
     * An attack on the rook, or on the b-file square in queen-side castling, does not prevent castling.
     */
    @ParameterizedTest(name = "{0}, king side: {1}")
    @CsvSource({"WHITE, true", "WHITE, false", "BLACK, true", "BLACK, false"})
    public void testCastlingMatrix(Color color, boolean isKingSide) {
        int homeRank = color == Color.WHITE ? 1 : 8;
        // The enemy rook attacks from the rank next to the enemy king's home rank
        int attackerRank = color == Color.WHITE ? 7 : 2;
        int foeHomeRank = color == Color.WHITE ? 8 : 1;

        // Files are numbered from 1 (a) to 8 (h), and file 0 stands for 'none'
        int cornerFile = isKingSide ? 8 : 1;
        List<Integer> filesBetween = isKingSide ? List.of(6, 7) : List.of(2, 3, 4);
        List<Integer> kingFiles = isKingSide ? List.of(5, 6, 7) : List.of(3, 4, 5);
        List<Integer> filesToAttack = isKingSide ? List.of(5, 6, 7, 8) : List.of(1, 2, 3, 4, 5);
        long kingSquare = Board.getSquareId(5, homeRank);
        long cornerSquare = Board.getSquareId(cornerFile, homeRank);
        int castlingMove = Move.createCastling(idToIndex(kingSquare), idToIndex(Board.getSquareId(isKingSide ? 7 : 3, homeRank)));

        int numberOfCastlingPositions = 0;
        for (boolean isAllowed : new boolean[]{true, false}) {
            Position kings = emptyPosition(color)
                    .withPieceAndColor(kingSquare, KING, color)
                    .withPieceAndColor(Board.getSquareId(5, foeHomeRank), KING, color.flip())
                    .withKingSideCastlingAllowed(color, isKingSide == isAllowed)
                    .withQueenSideCastlingAllowed(color, isKingSide != isAllowed)
                    .withKingSideCastlingAllowed(color.flip(), !isAllowed)
                    .withQueenSideCastlingAllowed(color.flip(), !isAllowed);

            for (int blockedFile : withNone(filesBetween)) {
                for (Color blockerColor : blockedFile == 0 ? List.of(color) : List.of(Color.values())) {
                    for (int attackedFile : withNone(filesToAttack)) {
                        for (Corner corner : Corner.values()) {
                            Position position = kings;
                            if (blockedFile != 0) {
                                position = position.withPieceAndColor(Board.getSquareId(blockedFile, homeRank), KNIGHT, blockerColor);
                            }
                            if (attackedFile != 0) {
                                position = position.withPieceAndColor(Board.getSquareId(attackedFile, attackerRank), ROOK, color.flip());
                            }
                            // Compute the attacks before placing the piece in the corner. An enemy rook
                            // there would attack the king's squares, and then two conditions would prevent
                            // castling. This way, only the rook condition can.
                            position = withAttackBitboards(position);
                            if (corner != Corner.EMPTY) {
                                position = position.withPieceAndColor(cornerSquare, ROOK, corner == Corner.OWN_ROOK ? color : color.flip());
                            }

                            boolean isCastlingExpected = isAllowed && blockedFile == 0
                                    && !kingFiles.contains(attackedFile) && corner == Corner.OWN_ROOK;
                            List<Integer> expectedMoves = isCastlingExpected ? List.of(castlingMove) : List.of();

                            MOVE_GENERATOR.setup(position, 0);
                            MOVE_GENERATOR.generateKingMoves();
                            List<Integer> castlingMoves = Arrays.stream(MOVE_GENERATOR.moves[0], 0, MOVE_GENERATOR.getMoveIndex())
                                    .filter(Move::isCastling)
                                    .boxed()
                                    .toList();
                            assertEquals(expectedMoves, castlingMoves, FenParser.format(position));
                            numberOfCastlingPositions += isCastlingExpected ? 1 : 0;
                        }
                    }
                }
            }
        }

        // Castling is possible when nothing is attacked, and when only the rook or the b-file square is
        assertEquals(isKingSide ? 2 : 3, numberOfCastlingPositions);
    }

    /**
     * Returns the given file numbers, preceded by 0, which stands for 'none'.
     */
    private static List<Integer> withNone(List<Integer> files) {
        List<Integer> result = new ArrayList<>(List.of(0));
        result.addAll(files);
        return result;
    }
}
