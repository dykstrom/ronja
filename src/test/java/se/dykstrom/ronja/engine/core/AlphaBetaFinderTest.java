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

import java.text.ParseException;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Piece;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.engine.utils.PositionUtils;
import se.dykstrom.ronja.test.AbstractTestCase;
import se.dykstrom.ronja.test.FakeClock;
import se.dykstrom.ronja.test.TestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.common.model.Piece.BISHOP;
import static se.dykstrom.ronja.common.model.Piece.KING;
import static se.dykstrom.ronja.common.model.Piece.KNIGHT;
import static se.dykstrom.ronja.common.model.Piece.PAWN;
import static se.dykstrom.ronja.common.model.Piece.QUEEN;
import static se.dykstrom.ronja.common.model.Piece.ROOK;
import static se.dykstrom.ronja.common.model.Square.A1_IDX;
import static se.dykstrom.ronja.common.model.Square.A2_IDX;
import static se.dykstrom.ronja.common.model.Square.A3_IDX;
import static se.dykstrom.ronja.common.model.Square.A7_IDX;
import static se.dykstrom.ronja.common.model.Square.A8_IDX;
import static se.dykstrom.ronja.common.model.Square.B2_IDX;
import static se.dykstrom.ronja.common.model.Square.B4_IDX;
import static se.dykstrom.ronja.common.model.Square.B5_IDX;
import static se.dykstrom.ronja.common.model.Square.B8_IDX;
import static se.dykstrom.ronja.common.model.Square.C1_IDX;
import static se.dykstrom.ronja.common.model.Square.C4_IDX;
import static se.dykstrom.ronja.common.model.Square.C6_IDX;
import static se.dykstrom.ronja.common.model.Square.C7_IDX;
import static se.dykstrom.ronja.common.model.Square.D1_IDX;
import static se.dykstrom.ronja.common.model.Square.D2_IDX;
import static se.dykstrom.ronja.common.model.Square.D4_IDX;
import static se.dykstrom.ronja.common.model.Square.E1_IDX;
import static se.dykstrom.ronja.common.model.Square.E6_IDX;
import static se.dykstrom.ronja.common.model.Square.E7_IDX;
import static se.dykstrom.ronja.common.model.Square.E8_IDX;
import static se.dykstrom.ronja.common.model.Square.F3_IDX;
import static se.dykstrom.ronja.common.model.Square.F4_IDX;
import static se.dykstrom.ronja.common.model.Square.F7_IDX;
import static se.dykstrom.ronja.common.model.Square.G8_IDX;
import static se.dykstrom.ronja.common.model.Square.H1_IDX;
import static se.dykstrom.ronja.common.model.Square.H2_IDX;
import static se.dykstrom.ronja.common.model.Square.H4_IDX;
import static se.dykstrom.ronja.common.model.Square.H6_IDX;
import static se.dykstrom.ronja.common.model.Square.H8_IDX;
import static se.dykstrom.ronja.test.TestUtils.assertFindMoveAtDepth;

/**
 * This class is for testing class {@code AlphaBetaFinder} using JUnit.
 *
 * @author Johan Dykstrom
 * @see AlphaBetaFinder
 */
public class AlphaBetaFinderTest extends AbstractTestCase {

    @Test
    public void testAlphaBeta_Evaluate() throws Exception {
        assertTrue(alphaBeta(FEN_START, 3) >= 0);
        assertTrue(alphaBeta(FEN_QUEEN_IN_CORNER, 3) > 0);
        assertTrue(alphaBeta(FEN_TWO_QUEENS, 3) > 0);
        assertTrue(alphaBeta(FEN_FORK_0, 3) < 0);
        assertTrue(alphaBeta(FEN_MIDDLE_GAME_2, 3) < 0);
    }

    /**
     * Tests calling alphaBeta with positions that are already checkmate.
     */
    @Test
    public void testAlphaBeta_CheckmateInZero() throws Exception {
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_SCHOLARS_MATE, 1));
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_0, 1));
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_1_3, 1));
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_2_9, 1));
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_3_3, 1));
    }

    /**
     * Tests calling alphaBeta with positions that are already draw.
     */
    @Test
    public void testAlphaBeta_DrawInZero() throws Exception {
        assertEquals(Evaluator.DRAW_VALUE, alphaBeta(FEN_DRAW_1_2, 1));
        assertEquals(Evaluator.DRAW_VALUE, alphaBeta(FEN_DRAW_2_5, 1));
    }

    /**
     * Tests calling alphaBeta with positions that result in forced checkmate in one move.
     */
    @Test
    public void testAlphaBeta_CheckmateInOne() throws Exception {
        assertEquals(-Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_1_2, 2));
        assertEquals(-Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_2_8, 2));
        assertEquals(-Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_3_2, 2));
    }

    /**
     * Tests calling alphaBeta with positions that result in draw in one move.
     */
    @Test
    public void testAlphaBeta_DrawInOne() throws Exception {
        assertEquals(Evaluator.DRAW_VALUE, alphaBeta(FEN_DRAW_1_1, 2));
        // FEN_DRAW_2_4 is a draw in one move but without QS, alphaBeta cannot see that.
        // Be5 gives the bishop better mobility, so that move is chosen instead.
        assertEquals(Evaluator.DRAW_VALUE, alphaBeta(FEN_DRAW_2_4, 3));
    }

    /**
     * Tests calling alphaBeta with positions that result in forced checkmate in two moves.
     */
    @Test
    public void testAlphaBeta_CheckmateInTwo() throws Exception {
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_1_1, 3));
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_2_7, 3));
        assertEquals(Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_3_1, 3));
    }

    /**
     * Tests calling alphaBeta with positions that result in forced draw in two moves.
     */
    @Test
    public void testAlphaBeta_DrawInTwo() throws Exception {
        assertEquals(Evaluator.DRAW_VALUE, alphaBeta(FEN_DRAW_1_0, 3));
        assertEquals(Evaluator.DRAW_VALUE, alphaBeta(FEN_DRAW_2_4, 3));
    }

    /**
     * Tests calling findBestMove with positions that result in forced checkmate in one move.
     */
    @Test
    public void testFindBestMove_CheckmateInOne() throws Exception {
        assertFindMoveAtDepth(Move.createCapture(ROOK, A1_IDX, C1_IDX, BISHOP), FEN_CHECKMATE_1_2, 1);
        assertFindMoveAtDepth(Move.create(KNIGHT, H6_IDX, F7_IDX), FEN_CHECKMATE_2_8, 1);
        assertFindMoveAtDepth(Move.create(BISHOP, B4_IDX, A3_IDX), FEN_CHECKMATE_3_2, 1);
    }

    /**
     * Tests calling findBestMove with positions that result in draw in one move.
     */
    @Test
    public void testFindBestMove_DrawInOne() throws Exception {
        assertFindMoveAtDepth(Move.createCapture(BISHOP, F3_IDX, H1_IDX, ROOK), FEN_DRAW_1_1, 1);
        // FEN_DRAW_2_4 is a draw in one move but without QS, alphaBeta cannot see that.
        // Be5 gives the bishop better mobility, so that move is chosen instead.
        assertFindMoveAtDepth(Move.createCapture(BISHOP, F4_IDX, H2_IDX, PAWN), FEN_DRAW_2_4, 2);
    }

    /**
     * Tests calling findBestMove with positions that result in forced checkmate in two moves.
     */
    @Test
    public void testFindBestMove_CheckmateInTwo() throws Exception {
        assertFindMoveAtDepth(Move.create(BISHOP, F4_IDX, C1_IDX), FEN_CHECKMATE_1_1, 2);
        assertFindMoveAtDepth(Move.createCapture(ROOK, E8_IDX, G8_IDX, QUEEN), FEN_CHECKMATE_2_7, 2);

        int actual = findBestMoveWithDepth(FEN_CHECKMATE_3_1, 2);
        int f3d1 = Move.create(QUEEN, F3_IDX, D1_IDX);
        int c1b2 = Move.create(KING, C1_IDX, B2_IDX);
        assertTrue(actual == f3d1 || actual == c1b2);
    }

    /**
     * Tests calling findBestMove with positions that result in forced draw in two moves.
     */
    @Test
    public void testFindBestMove_DrawInTwo() throws Exception {
        assertFindMoveAtDepth(Move.create(ROOK, H4_IDX, H1_IDX), FEN_DRAW_1_0, 2);

        int actual = findBestMoveWithDepth(FEN_DRAW_2_3, 2);
        assertEquals(KING, Move.getPiece(actual));
        assertEquals(Square.B8, Move.getFrom(actual));
        // We don't care about the to-square since there are some alternatives
    }

    /**
     * Tests calling findBestMove with positions that where a stalemate is the best alternative.
     */
    @Test
    public void testFindBestMove_StalemateIsBest() throws Exception {
        assertFindMoveAtDepth(Move.createCapture(ROOK, A2_IDX, B2_IDX, PAWN), FEN_STALEMATE_BEST, 3);
    }

    /**
     * Tests calling findBestMove with positions that result in mate in three moves.
     */
    @Test
    public void testFindBestMove_CheckmateInThree() throws Exception {
        assertFindMoveAtDepth(Move.create(ROOK, A8_IDX, A1_IDX), FEN_CHECKMATE_1_0, 3);
        assertFindMoveAtDepth(Move.create(QUEEN, C4_IDX, G8_IDX), FEN_CHECKMATE_2_6, 3);
        assertFindMoveAtDepth(Move.create(QUEEN, E7_IDX, E1_IDX), FEN_CHECKMATE_3_0, 3);
    }

    /**
     * Tests calling findBestMove with positions that result in draw in three moves.
     */
    @Test
    public void testFindBestMove_DrawInThree() throws Exception {
        assertFindMoveAtDepth(Move.create(ROOK, H4_IDX, H1_IDX), FEN_DRAW_1_0, 3);
        assertFindMoveAtDepth(Move.create(BISHOP, D2_IDX, F4_IDX), FEN_DRAW_2_2, 3);
    }

    /**
     * Tests calling findBestMove with positions that result in a (executed) fork in three moves.
     */
    @Test
    public void testFindBestMove_ForkInThree() throws Exception {
        assertFindMoveAtDepth(Move.createCapture(KNIGHT, B5_IDX, C7_IDX, PAWN), FEN_FORK_0, 3);
        assertFindMoveAtDepth(Move.createCapture(KNIGHT, D4_IDX, E6_IDX, PAWN), FEN_FORK_1, 3);
    }

    /**
     * Tests calling findBestMove with positions that result in mate in four moves.
     */
    @Test
    public void testFindBestMove_CheckmateInFour() throws Exception {
        assertFindMoveAtDepth(Move.create(KING, G8_IDX, H8_IDX), FEN_CHECKMATE_2_5, 4);
    }

    /**
     * Tests calling findBestMove with positions that result in draw in four moves.
     */
    @Test
    public void testFindBestMove_DrawInFour() throws Exception {
        assertFindMoveAtDepth(Move.createCapture(KING, A7_IDX, B8_IDX, QUEEN), FEN_DRAW_2_1, 4);
    }

    /**
     * Tests calling findBestMove with positions that result in mate in five moves.
     */
    @Test
    public void testFindBestMove_CheckmateInFive() throws Exception {
        assertFindMoveAtDepth(Move.create(KNIGHT, F7_IDX, H6_IDX), FEN_CHECKMATE_2_4, 5);
    }

    /**
     * Tests calling findBestMove with positions that result in draw in five moves.
     */
    @Test
    public void testFindBestMove_DrawInFive() throws Exception {
        int actual = findBestMoveWithDepth(FEN_DRAW_2_0, 5);
        assertEquals(Piece.PAWN, Move.getPiece(actual));
        assertEquals(Square.B7, Move.getFrom(actual));
        assertEquals(Square.B8, Move.getTo(actual));
        // Any promotion piece will do as the piece will be taken anyway
    }

    /**
     * Tests calling findBestMove with positions that result in mate in six moves.
     */
    @Test
    public void testFindBestMove_CheckmateInSix() throws Exception {
        assertFindMoveAtDepth(Move.create(KING, H8_IDX, G8_IDX), FEN_CHECKMATE_2_3, 6);
    }

    /**
     * Tests calling findBestMoveWithinTime with positions that result in forced checkmate in one move.
     */
    @Test
    public void shouldFindBestMoveWithinTime_CheckmateInOne() throws Exception {
        assertEquals(Move.createCapture(ROOK, A1_IDX, C1_IDX, BISHOP), findBestMoveWithTime(FEN_CHECKMATE_1_2, 50));
        assertEquals(Move.create(KNIGHT, H6_IDX, F7_IDX), findBestMoveWithTime(FEN_CHECKMATE_2_8, 50));
        assertEquals(Move.create(BISHOP, B4_IDX, A3_IDX), findBestMoveWithTime(FEN_CHECKMATE_3_2, 50));
    }

    @Test
    public void shouldFindBestMoveWithinTime() throws Exception {
        final long budget = budgetForDepth(rootMoves(FEN_FORK_0), 3);
        assertEquals(Move.createCapture(KNIGHT, B5_IDX, C7_IDX, PAWN), findBestMoveWithTime(FEN_FORK_0, budget));
    }

    /**
     * When the time runs out in the middle of a depth, the finder returns the best move
     * from the last depth it finished. The budget lets depth 3 start, and the clock then
     * jumps after the first root move of depth 3.
     */
    @Test
    public void shouldKeepPreviousDepthMoveWhenOutOfTimeDuringDepth() throws Exception {
        final int rootMoves = rootMoves(FEN_E4_C5_NF3);
        // One read at the start, four for depth 1, and four plus one per root move for depth 2.
        // Then three reads in depth 3: at the start of the depth, of the root move loop, and
        // of the time check before the first root move.
        final int callsBeforeSwitch = 1 + 4 + (4 + rootMoves) + 3;
        final var clock = new FakeClock(1, callsBeforeSwitch, 1_000_000);
        final var finder = TestUtils.setupFinder(FEN_E4_C5_NF3, clock);

        final int move = finder.findBestMoveWithinTime(budgetForDepth(rootMoves, 3));

        assertTrue(clock.calls() > callsBeforeSwitch);
        assertEquals(findBestMoveWithDepth(FEN_E4_C5_NF3, 2), move);
        assertNotEquals(findBestMoveWithDepth(FEN_E4_C5_NF3, 3), move);
    }

    /**
     * The finder starts the next depth only if three times the time of the last depth
     * fits in the time left. The first budget fits depth 1, but not the estimate for
     * depth 2. The second budget fits depth 2, which shows that the finder deepens
     * when the estimate fits.
     */
    @Test
    public void shouldStopDeepeningWhenNextDepthWillNotFit() throws Exception {
        final int rootMoves = rootMoves(FEN_E4_C5_NF3);

        final int depthOneMove = findBestMoveWithTime(FEN_E4_C5_NF3, budgetForDepth(rootMoves, 1));
        assertEquals(findBestMoveWithDepth(FEN_E4_C5_NF3, 1), depthOneMove);

        final int depthTwoMove = findBestMoveWithTime(FEN_E4_C5_NF3, budgetForDepth(rootMoves, 2));
        assertEquals(findBestMoveWithDepth(FEN_E4_C5_NF3, 2), depthTwoMove);
        assertNotEquals(depthOneMove, depthTwoMove);
    }

    /**
     * Depth 1 always finishes, so the finder returns a move even when the time is out
     * before the search starts.
     */
    @Test
    public void shouldFinishDepthOneWhenOutOfTime() throws Exception {
        final var finder = TestUtils.setupFinder(FEN_E4_C5_NF3, new FakeClock(1_000));

        final int move = finder.findBestMoveWithinTime(100);

        assertNotEquals(0, move);
        assertEquals(findBestMoveWithDepth(FEN_E4_C5_NF3, 1), move);
    }

    @Disabled("Quiescence search not implemented")
    @Test
    public void shouldFindBestMoveInNonQuietPositionAtMaxDepth1() throws Exception {
        assertFindMoveAtDepth(Move.create(KNIGHT, B4_IDX, C6_IDX), FEN_NON_QUIET, 1);
        assertFindMoveAtDepth(Move.createCapture(BISHOP, F4_IDX, H2_IDX, PAWN), FEN_DRAW_2_4, 1);
    }

    @Disabled("Quiescence search not implemented")
    @Test
    public void shouldFindBestMoveInNonQuietPositionAtMaxDepth2() throws Exception {
        assertFindMoveAtDepth(Move.create(KNIGHT, B4_IDX, C6_IDX), FEN_NON_QUIET, 2);
    }

    /**
     * Pins today's mate scoring, which is not the intended behaviour. The same mate in one scores
     * {@code -CHECK_MATE_VALUE} at search depth 2, where the mated position is a leaf that the
     * evaluator scores. From search depth 3, the mated position is searched, every move from it
     * leaves the king in check, and it scores {@code -ILLEGAL_CHECK_VALUE} instead. Update this
     * test when mate scoring is made consistent.
     */
    @Test
    public void pinInconsistentMateScore_CheckmateInOne() throws Exception {
        assertEquals(-Evaluator.CHECK_MATE_VALUE, alphaBeta(FEN_CHECKMATE_1_2, 2));
        assertEquals(Evaluator.ILLEGAL_CHECK_VALUE, alphaBeta(FEN_CHECKMATE_1_2, 3));
        assertEquals(Evaluator.ILLEGAL_CHECK_VALUE, alphaBeta(FEN_CHECKMATE_1_2, 4));
        assertEquals(Evaluator.ILLEGAL_CHECK_VALUE, alphaBeta(FEN_CHECKMATE_1_2, 5));
    }

    /**
     * Pins the finder's precondition: the game must not be over. When the side to move is
     * already checkmated, the finder returns a move that leaves its king in check. The commands
     * check {@code isGameOver} before asking for a move, so this never reaches XBoard.
     */
    @Test
    public void pinPrecondition_CheckmatedReturnsIllegalMove() throws Exception {
        Position position = FenParser.parse(FEN_CHECKMATE_0);
        assertTrue(PositionUtils.isCheckMate(position));

        int timedMove = findBestMoveWithTime(FEN_CHECKMATE_0, 50);
        assertNotEquals(0, timedMove);
        assertTrue(position.withMove(timedMove).isIllegalCheck());

        int depthMove = findBestMoveWithDepth(FEN_CHECKMATE_0, 2);
        assertNotEquals(0, depthMove);
        assertTrue(position.withMove(depthMove).isIllegalCheck());
    }

    /**
     * Pins the finder's precondition: the game must not be over. When the side to move is
     * stalemated, the finder returns 0, which is not a move. The commands check
     * {@code isGameOver} before asking for a move, so this never reaches XBoard.
     */
    @Test
    public void pinPrecondition_StalematedReturnsZero() throws Exception {
        Position position = FenParser.parse(FEN_STALEMATED);
        assertFalse(position.isCheck(position.getActiveColor()));
        assertEquals(0, new FullMoveGenerator().generateMoves(position, 0));

        assertEquals(0, findBestMoveWithTime(FEN_STALEMATED, 50));
        assertEquals(0, findBestMoveWithDepth(FEN_STALEMATED, 2));
    }

    /**
     * The finder scores positions with the injected evaluator, not with its own.
     */
    @Test
    public void injectedEvaluatorDecidesTheScores() throws Exception {
        assertNotEquals(MOVE_H2H3, findBestMoveWithDepth(FEN_START, 1));

        assertEquals(MOVE_H2H3, TestUtils.setupFinder(FEN_START, new FullMoveGenerator(), PREFERS_H3, new ChessRules()).findBestMove(1));
    }

    /**
     * The finder searches the moves from the injected generator, not from its own.
     */
    @Test
    public void injectedGeneratorDecidesTheMoves() throws Exception {
        final int a2a3 = Move.create(PAWN, A2_IDX, A3_IDX);
        assertNotEquals(a2a3, findBestMoveWithDepth(FEN_START, 1));

        final var generator = onlyMoveAtRoot(a2a3);
        assertEquals(a2a3, TestUtils.setupFinder(FEN_START, generator, new MaterialEvaluator(), new ChessRules()).findBestMove(1));
    }

    /**
     * The finder asks the injected rules whether a position is an illegal check.
     */
    @Test
    public void injectedRulesDecideIllegalChecks() throws Exception {
        final Rules forbidsH3 = new Rules() {
            @Override
            public boolean isIllegalCheck(final Game game) {
                return hasWhitePawnOnH3(game.getPosition());
            }

            @Override
            public boolean isDraw(final Game game) {
                return false;
            }
        };

        final var move = TestUtils.setupFinder(FEN_START, new FullMoveGenerator(), PREFERS_H3, forbidsH3).findBestMove(1);
        assertNotEquals(MOVE_H2H3, move);
        assertNotEquals(0, move);
    }

    /** Scores a white pawn on h3 as one pawn ahead for white, and every other position as equal. */
    private static final Evaluator PREFERS_H3 = position -> {
        final int score = hasWhitePawnOnH3(position) ? 1000 : 0;
        return position.isWhiteMove() ? score : -score;
    };

    private static boolean hasWhitePawnOnH3(final Position position) {
        return (position.pawn & position.white & Square.H3) != 0;
    }

    /**
     * Returns a generator that generates the real moves, except at the root, where it keeps only {@code move}.
     */
    private static MoveGenerator onlyMoveAtRoot(final int move) {
        final var generator = new FullMoveGenerator();
        return new MoveGenerator() {
            @Override
            public int generateMoves(final Position position, final int depth) {
                final int numberOfMoves = generator.generateMoves(position, depth);
                if (depth > 0) {
                    return numberOfMoves;
                }
                final int[] moves = generator.moves(0);
                for (int i = 0; i < numberOfMoves; i++) {
                    if (moves[i] == move) {
                        moves[0] = move;
                        return 1;
                    }
                }
                throw new IllegalStateException("move not generated at the root");
            }

            @Override
            public int[] moves(final int depth) {
                return generator.moves(depth);
            }
        };
    }

    /**
     * Calls findBestMoveWithinTime with the position specified by {@code fen} and the maximum
     * search time. The finder reads the time from a fake clock that advances 1 ms on each read.
     */
    private int findBestMoveWithTime(final String fen, final long maxTime) throws ParseException {
        AlphaBetaFinder finder = TestUtils.setupFinder(fen, new FakeClock(1));
        return finder.findBestMoveWithinTime(maxTime);
    }

    /**
     * Returns the number of legal moves in the position specified by {@code fen}.
     */
    private static int rootMoves(final String fen) throws ParseException {
        return new FullMoveGenerator().generateMoves(FenParser.parse(fen), 0);
    }

    /**
     * Returns the largest time budget that lets findBestMoveWithinTime finish {@code depth},
     * but not start the next depth, when the clock advances 1 ms on each read.
     * <p>
     * The finder reads the clock once when it starts. For each depth, it reads the clock four
     * times: at the start of the depth, at the start of the root move loop, at the end of the
     * depth, and to compute the time used so far. From depth 2, it also reads the clock once
     * per root move, to check the time. After each depth, it starts the next depth only if
     * three times the time of the last depth is less than the time left.
     */
    private static long budgetForDepth(final int rootMoves, final int depth) {
        long usedTime = 4;
        long depthTime = 2;
        for (int d = 2; d <= depth; d++) {
            usedTime += 4 + rootMoves;
            depthTime = 2 + rootMoves;
        }
        return usedTime + 3 * depthTime;
    }

    /**
     * Calls findBestMove with the position specified by {@code fen} and the maximum search depth.
     */
    private int findBestMoveWithDepth(final String fen, final int depth) throws ParseException {
        AlphaBetaFinder finder = TestUtils.setupFinder(fen);
        return finder.findBestMove(depth);
    }

    /**
     * Calls the alphaBeta method with the position specified by {@code fen} and the given depth.
     */
    private int alphaBeta(final String fen, final int depth) throws ParseException {
        AlphaBetaFinder finder = TestUtils.setupFinder(fen);
        finder.setMaxDepth(depth);
        return finder.alphaBeta(depth - 1, AlphaBetaFinder.ALPHA_START, AlphaBetaFinder.BETA_START);
    }
}
