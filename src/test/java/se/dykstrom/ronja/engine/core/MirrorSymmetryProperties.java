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

package se.dykstrom.ronja.engine.core;

import java.util.List;

import org.junit.jupiter.api.Test;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.CanParser;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.common.parser.SanParser;
import se.dykstrom.ronja.test.AbstractTestCase;
import se.dykstrom.ronja.test.Mirror;
import se.dykstrom.ronja.test.RandomGameRunner;
import se.dykstrom.ronja.test.RandomGames;
import se.dykstrom.ronja.test.RandomGames.RandomGame;
import se.dykstrom.ronja.test.TestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.engine.core.AlphaBetaFinder.ALPHA_START;
import static se.dykstrom.ronja.engine.core.AlphaBetaFinder.BETA_START;

/**
 * Properties that compare every position of a random legal game with its colour mirror, see
 * {@link Mirror}. The move generator, the attack generator and {@code Position.makeMoveFromPosition} have
 * separate code for white and black, and the mirror gives both the same input. Each test checks
 * one property with {@link RandomGameRunner}. The subclasses {@link MirrorSymmetryTest} and
 * {@link MirrorSymmetryIT} decide how many games to check.
 *
 * @author Johan Dykstrom
 */
abstract class MirrorSymmetryProperties extends AbstractTestCase {

    /** The depth of the searches that the best move property compares. */
    private static final int SEARCH_DEPTH = 2;

    private final FullMoveGenerator generator = new FullMoveGenerator();
    private final Evaluator evaluator = new MaterialEvaluator();

    /**
     * Returns the number of random games to check for each property, except the best move property.
     */
    protected abstract int tries();

    /**
     * Returns the number of random games to check for the best move property, which searches
     * every position and takes much more time per game than the other properties.
     */
    protected abstract int searchTries();

    @Test
    void mirroringTwiceGivesSamePosition() {
        RandomGameRunner.check("mirroringTwiceGivesSamePosition", tries(), this::mirrorTwice);
    }

    @Test
    void attackBitboardsAreMirrored() {
        RandomGameRunner.check("attackBitboardsAreMirrored", tries(), this::attackBitboards);
    }

    @Test
    void legalMovesAreMirrored() {
        RandomGameRunner.check("legalMovesAreMirrored", tries(), this::legalMoves);
    }

    @Test
    void makeMoveIsMirrored() {
        RandomGameRunner.check("makeMoveIsMirrored", tries(), this::makeMove);
    }

    @Test
    void evaluationIsMirrored() {
        RandomGameRunner.check("evaluationIsMirrored", tries(), this::evaluation);
    }

    @Test
    void bestMoveScoreIsMirrored() {
        RandomGameRunner.check("bestMoveScoreIsMirrored", searchTries(), this::bestMoveScore);
    }

    private void mirrorTwice(RandomGame game) {
        List<Position> positions = game.positions();
        for (int i = 0; i < positions.size(); i++) {
            Position p = positions.get(i);
            Position twice = Mirror.mirror(Mirror.mirror(p));
            assertEquals(p, twice, () -> FenParser.format(p));
            assertEquals(p.whiteAttack(), twice.whiteAttack(), () -> "white attacks: " + FenParser.format(p));
            assertEquals(p.blackAttack(), twice.blackAttack(), () -> "black attacks: " + FenParser.format(p));
            for (int move : game.legalMoves().get(i)) {
                assertEquals(move, Mirror.mirror(Mirror.mirror(move)), () -> describe(p, move));
            }
        }
    }

    private void attackBitboards(RandomGame game) {
        for (Position p : game.positions()) {
            Position m = Mirror.mirror(p);
            assertEquals(Mirror.flip(p.blackAttack()), m.whiteAttack(),
                    () -> "white attacks in mirror of: " + FenParser.format(p));
            assertEquals(Mirror.flip(p.whiteAttack()), m.blackAttack(),
                    () -> "black attacks in mirror of: " + FenParser.format(p));
        }
    }

    private void legalMoves(RandomGame game) {
        List<Position> positions = game.positions();
        for (int i = 0; i < positions.size(); i++) {
            Position p = positions.get(i);
            List<Integer> expected = game.legalMoves().get(i).stream().sorted().toList();
            List<Integer> actual = RandomGames.legalMoves(Mirror.mirror(p), generator).stream()
                    .map(Mirror::mirror)
                    .sorted()
                    .toList();
            assertEquals(expected, actual, () -> "legal moves of the mirror, mirrored back, in "
                    + FenParser.format(p) + ", as CAN: " + can(expected) + " and " + can(actual));
        }
    }

    // The two positions differ in full move number, which increases after a black move,
    // so this property compares them with equalTo and not with equals.
    private void makeMove(RandomGame game) {
        List<Position> positions = game.positions();
        for (int i = 0; i < positions.size(); i++) {
            Position p = positions.get(i);
            Position m = Mirror.mirror(p);
            for (int move : game.legalMoves().get(i)) {
                Position expected = Mirror.mirror(TestUtils.makeMoveFromPosition(p, move));
                Position actual = TestUtils.makeMoveFromPosition(m, Mirror.mirror(move));
                assertTrue(expected.equalTo(actual), () -> describe(p, move)
                        + ", expected " + FenParser.format(expected) + ", got " + FenParser.format(actual));
                assertEquals(expected.getHalfMoveClock(), actual.getHalfMoveClock(),
                        () -> "half move clock: " + describe(p, move));
                assertEquals(expected.whiteAttack(), actual.whiteAttack(), () -> "white attacks: " + describe(p, move));
                assertEquals(expected.blackAttack(), actual.blackAttack(), () -> "black attacks: " + describe(p, move));
            }
        }
    }

    private void evaluation(RandomGame game) {
        for (Position p : game.positions()) {
            assertEquals(evaluator.evaluate(p), evaluator.evaluate(Mirror.mirror(p)), () -> FenParser.format(p));
        }
    }

    // The finder keeps the first of several moves with the same score, and mirroring changes
    // the move order. So the two best moves can differ, but their scores cannot.
    private void bestMoveScore(RandomGame game) {
        List<Position> positions = game.positions();
        for (int i = 0; i < positions.size(); i++) {
            // The finders require that the game is not over
            if (game.legalMoves().get(i).isEmpty()) {
                continue;
            }
            Position p = positions.get(i);
            Position m = Mirror.mirror(p);

            int best = findBestMove(p);
            int mirrorBest = findBestMove(m);
            int bestScore = score(p, best);

            assertEquals(bestScore, score(m, mirrorBest), () -> "score of best move "
                    + SanParser.format(p, best) + ", and of best move in mirror "
                    + SanParser.format(m, mirrorBest) + ": " + FenParser.format(p));
            assertEquals(bestScore, score(p, Mirror.mirror(mirrorBest)), () -> "score of best move "
                    + SanParser.format(p, best) + ", and of best move in mirror, mirrored back, "
                    + SanParser.format(p, Mirror.mirror(mirrorBest)) + ": " + FenParser.format(p));
        }
    }

    private static String describe(Position position, int move) {
        return SanParser.format(position, move) + " in " + FenParser.format(position);
    }

    private static List<String> can(List<Integer> moves) {
        return moves.stream().map(CanParser::format).toList();
    }

    private static int findBestMove(Position position) {
        return new AlphaBetaFinder(gameAt(position)).findBestMove(SEARCH_DEPTH);
    }

    /**
     * Returns the exact score of {@code move} in {@code position} for the side to move,
     * searched to {@link #SEARCH_DEPTH}. A search with the full window does not depend on the move order.
     */
    private static int score(Position position, int move) {
        Game game = gameAt(position);
        game.makeMove(move);
        return -new AlphaBetaFinder(game).alphaBeta(SEARCH_DEPTH - 1, ALPHA_START, BETA_START);
    }

    private static Game gameAt(Position position) {
        Game game = new Game(OpeningBook.DEFAULT);
        game.setPosition(position);
        return game;
    }
}
