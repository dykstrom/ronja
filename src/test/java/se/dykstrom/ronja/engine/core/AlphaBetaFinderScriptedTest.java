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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import se.dykstrom.ronja.test.FakeClock;
import se.dykstrom.ronja.test.ScriptedSearch;
import se.dykstrom.ronja.test.ScriptedTree;
import se.dykstrom.ronja.test.ScriptedTree.Ordering;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.engine.core.AlphaBetaFinder.ALPHA_START;
import static se.dykstrom.ronja.engine.core.AlphaBetaFinder.BETA_START;
import static se.dykstrom.ronja.engine.core.AlphaBetaFinder.MATE_THRESHOLD;
import static se.dykstrom.ronja.engine.core.Evaluator.CHECK_MATE_VALUE;
import static se.dykstrom.ronja.engine.core.Evaluator.DRAW_VALUE;
import static se.dykstrom.ronja.engine.core.Evaluator.ILLEGAL_CHECK_VALUE;
import static se.dykstrom.ronja.engine.core.MoveGenerator.MAX_MOVES;
import static se.dykstrom.ronja.engine.core.MoveGenerator.MAX_POSITIONS;
import static se.dykstrom.ronja.test.TestUtils.budgetForDepth;

/**
 * Tests {@link AlphaBetaFinder} on scripted trees, with exact assertions on the root score,
 * the best move, and the leaves the finder scores. The FEN-based tests in
 * {@link AlphaBetaFinderTest} test the finder together with the real move generator and evaluator.
 */
public class AlphaBetaFinderScriptedTest {

    // -----------------------------------------------------------------------
    // The textbook tree
    // -----------------------------------------------------------------------

    /**
     * The depth-2 tree from Russell and Norvig, "Artificial Intelligence: A Modern Approach".
     * After "a" scores 3, the first leaf of "b" shows that "b" scores at most 2, so the finder
     * skips the rest of "b". The last leaf of "c" is the first that shows "c" is worse than "a".
     */
    @Test
    public void textbookTree() {
        final var tree = ScriptedTree.builder()
                .moves("", "a", "b", "c")
                .moves("a", "0", "1", "2")
                .moves("b", "0", "1", "2")
                .moves("c", "0", "1", "2")
                .score("a 0", 3).score("a 1", 12).score("a 2", 8)
                .score("b 0", 2).score("b 1", 4).score("b 2", 6)
                .score("c 0", 14).score("c 1", 5).score("c 2", 2)
                .build();
        final var search = tree.search(new FakeClock(1));

        assertEquals("a", search.label(search.finder().findBestMove(2)));
        assertEquals(List.of("a 0", "a 1", "a 2", "b 0", "c 0", "c 1", "c 2"), search.evaluator().leaves());
        assertEquals(3, rootScore(tree, 2));
    }

    // -----------------------------------------------------------------------
    // Leaf counts on uniform trees
    // -----------------------------------------------------------------------

    /**
     * With the best move first at every node, alpha-beta scores the fewest leaves possible:
     * b^⌈d/2⌉ + b^⌊d/2⌋ − 1.
     */
    @ParameterizedTest(name = "branching {0}, depth {1}")
    @MethodSource("branchingAndDepth")
    public void bestFirstScoresTheMinimalTree(final int branching, final int depth) {
        final var tree = ScriptedTree.uniform(branching, depth, Ordering.BEST_FIRST);
        final var search = tree.search(new FakeClock(1));

        assertEquals("0", search.label(search.finder().findBestMove(depth)));
        final int expected = pow(branching, (depth + 1) / 2) + pow(branching, depth / 2) - 1;
        assertEquals(expected, search.evaluator().leaves().size());
        assertEquals(0, rootScore(tree, depth));
    }

    /**
     * With the best move last at every node, no node can cut off on a bound from its parent.
     * Up to depth 3 the finder therefore scores every leaf: b^d. From depth 4, a node can cut off
     * on a bound from two or more plies up, a deep cutoff, and the finder scores fewer leaves.
     * The counts at depth 4 and 5 come from a separate alpha-beta search of the same trees.
     * A search without deep cutoffs scores b^d leaves at every depth.
     */
    @ParameterizedTest(name = "branching {0}, depth {1}")
    @CsvSource(textBlock = """
            2, 1,    2
            2, 2,    4
            2, 3,    8
            2, 4,   16
            2, 5,   32
            3, 1,    3
            3, 2,    9
            3, 3,   27
            3, 4,   79
            3, 5,  231
            4, 1,    4
            4, 2,   16
            4, 3,   64
            4, 4,  244
            4, 5,  928
            """)
    public void bestLastScoresEveryLeafExceptDeepCutoffs(final int branching, final int depth, final int expectedLeaves) {
        final var tree = ScriptedTree.uniform(branching, depth, Ordering.BEST_LAST);
        final var search = tree.search(new FakeClock(1));

        assertEquals(String.valueOf(branching - 1), search.label(search.finder().findBestMove(depth)));
        assertEquals(expectedLeaves, search.evaluator().leaves().size());
        // The root side gains b-1 at each of its own plies, and loses b-1 at each opponent ply
        assertEquals((depth % 2 == 1) ? branching - 1 : 0, rootScore(tree, depth));
    }

    private static Stream<Arguments> branchingAndDepth() {
        return IntStream.rangeClosed(2, 4)
                .boxed()
                .flatMap(branching -> IntStream.rangeClosed(1, 5).mapToObj(depth -> Arguments.of(branching, depth)));
    }

    // -----------------------------------------------------------------------
    // Ties
    // -----------------------------------------------------------------------

    /**
     * The finder takes a move only if it scores strictly more than the best so far,
     * so the first of several equal moves wins.
     */
    @Test
    public void firstOfEqualMovesWins() {
        final var search = ScriptedTree.equalMoves(4, 7).search(new FakeClock(1));

        assertEquals("0", search.label(search.finder().findBestMove(1)));
        assertEquals(List.of("0", "1", "2", "3"), search.evaluator().leaves());
    }

    /**
     * Both root moves score 5 at depth 2. The first leaf of "b" equals the score of "a",
     * which is enough to cut off the rest of "b", and "a" stays the best move.
     */
    @Test
    public void firstOfEqualMovesWinsAtDepthTwo() {
        final var tree = ScriptedTree.builder()
                .moves("", "a", "b")
                .moves("a", "c", "d")
                .moves("b", "e", "f")
                .score("a c", 5).score("a d", 7).score("b e", 5).score("b f", 9)
                .build();
        final var search = tree.search(new FakeClock(1));

        assertEquals("a", search.label(search.finder().findBestMove(2)));
        assertEquals(List.of("a c", "a d", "b e"), search.evaluator().leaves());
        assertEquals(5, rootScore(tree, 2));
    }

    // -----------------------------------------------------------------------
    // Scores near the search bounds, see docs/architecture/search.md
    // -----------------------------------------------------------------------

    /**
     * The constants make this test always pass today. It fails if someone later changes
     * a constant in {@link Evaluator} or the bounds so that they break the rule.
     */
    @SuppressWarnings("ConstantValue")
    @Test
    public void evaluatorConstantsLieInsideTheBounds() {
        assertEquals(-BETA_START, ALPHA_START);
        for (final int value : new int[]{ILLEGAL_CHECK_VALUE, CHECK_MATE_VALUE, DRAW_VALUE}) {
            assertTrue(ALPHA_START < -Math.abs(value) && Math.abs(value) < BETA_START, "value " + value);
        }
    }

    /**
     * Scores one point inside the bounds still order the moves correctly.
     */
    @Test
    public void scoresJustInsideTheBounds() {
        final var tree = ScriptedTree.builder()
                .moves("", "a", "b")
                .moves("a", "c")
                .moves("b", "d")
                .score("a c", ALPHA_START + 1).score("b d", BETA_START - 1)
                .build();
        final var search = tree.search(new FakeClock(1));

        assertEquals("b", search.label(search.finder().findBestMove(2)));
        assertEquals(BETA_START - 1, rootScore(tree, 2));
    }

    /**
     * Even when every move scores one point above the lower bound, the finder takes the first one.
     */
    @Test
    public void lowestScoreInsideTheBoundsStillGivesAMove() {
        final var search = ScriptedTree.equalMoves(3, ALPHA_START + 1).search(new FakeClock(1));

        assertEquals("0", search.label(search.finder().findBestMove(1)));
    }

    /**
     * Pins what happens when a score reaches the lower bound: no move beats the starting
     * alpha, so the finder returns 0, which is not a move. The rule in
     * docs/architecture/search.md exists to prevent this.
     */
    @Test
    public void pinBoundScore_ReturnsZero() {
        final var search = ScriptedTree.equalMoves(3, ALPHA_START).search(new FakeClock(1));

        assertEquals(0, search.finder().findBestMove(1));
    }

    // -----------------------------------------------------------------------
    // The depth and move-count limits
    // -----------------------------------------------------------------------

    /**
     * A forced line down to the deepest node the finder can search, where the root side
     * chooses between two leaves. Ply 48 is a root-side ply, so it takes the higher score.
     */
    @Test
    public void choiceAtTheDepthLimit() {
        final int depth = MAX_POSITIONS - 1;
        final var builder = ScriptedTree.builder();
        final String line = line(depth - 1);
        String path = "";
        for (int ply = 0; ply < depth - 1; ply++) {
            builder.moves(path, "0");
            path = line(ply + 1);
        }
        final var tree = builder.moves(line, "x", "y").score(line + " x", 4).score(line + " y", 7).build();
        final var search = tree.search(new FakeClock(1));

        assertEquals("0", search.label(search.finder().findBestMove(depth)));
        assertEquals(List.of(line + " x", line + " y"), search.evaluator().leaves());
        assertEquals(7, rootScore(tree, depth));
    }

    /**
     * With a clock that never advances, iterative deepening goes on until the depth limit,
     * and stops there without an error.
     */
    @Test
    public void iterativeDeepeningStopsAtTheDepthLimit() {
        final int maxDepth = MAX_POSITIONS - 1;
        final var builder = ScriptedTree.builder();
        final List<String> expectedLeaves = new ArrayList<>();
        for (int ply = 0; ply < maxDepth; ply++) {
            builder.moves(line(ply), "0");
            builder.score(line(ply + 1), 1);
            expectedLeaves.add(line(ply + 1));
        }
        final var search = builder.build().search(new FakeClock(0));

        assertEquals("0", search.label(search.finder().findBestMoveWithinTime(1_000)));
        assertEquals(expectedLeaves, search.evaluator().leaves());
    }

    /**
     * Two root moves with the most children a node can have. The opponent's best reply is the
     * last child, so the finder searches every child of both moves. "a" is worth 1 and "b" 101.
     */
    @Test
    public void fullMoveListsBelowTheRoot() {
        final var builder = ScriptedTree.builder().moves("", "a", "b");
        final var labels = new String[MAX_MOVES];
        for (int index = 0; index < MAX_MOVES; index++) {
            labels[index] = String.valueOf(index);
            builder.score("a " + index, MAX_MOVES - index);
            builder.score("b " + index, MAX_MOVES + 100 - index);
        }
        final var tree = builder.moves("a", labels).moves("b", labels).build();
        final var search = tree.search(new FakeClock(1));

        assertEquals("b", search.label(search.finder().findBestMove(2)));
        assertEquals(2 * MAX_MOVES, search.evaluator().leaves().size());
        assertEquals(101, rootScore(tree, 2));
    }

    // -----------------------------------------------------------------------
    // Iterative deepening
    // -----------------------------------------------------------------------

    /**
     * Depth 1 finds "c" best, so depth 2 searches "c" first, then the other moves in their
     * listed order. Depth 2 finds "a" best. The budget lets depth 2 finish but not depth 3
     * start. Depth 3 would fail, because the tree scripts no moves below depth 2.
     */
    @Test
    public void iterativeDeepeningSearchesThePreviousBestMoveFirst() {
        final var tree = ScriptedTree.builder()
                .moves("", "a", "b", "c")
                .moves("a", "x", "y")
                .moves("b", "x", "y")
                .moves("c", "x", "y")
                .score("a", 1).score("b", 2).score("c", 3)
                .score("a x", 5).score("a y", 4)
                .score("b x", 2).score("b y", 3)
                .score("c x", 0).score("c y", -1)
                .build();
        final var search = tree.search(new FakeClock(1));

        final int move = search.finder().findBestMoveWithinTime(budgetForDepth(3, 2));

        assertEquals("a", search.label(move));
        assertEquals(List.of("a", "b", "c", "c x", "c y", "a x", "a y", "b x"), search.evaluator().leaves());
    }

    // -----------------------------------------------------------------------
    // Mate scores, see docs/architecture/search.md
    // -----------------------------------------------------------------------

    // A node with no scripted moves is mated, because FakeRules never reports a draw.
    // At the depth limit, the evaluator scores it instead, so the tests script a mate score too.

    /**
     * A forced line to a mated node at {@code ply}. The search scores the node as
     * {@code CHECK_MATE_VALUE + ply}, whether the node lies at the depth limit or above it.
     */
    @ParameterizedTest(name = "mated at ply {0}, depth {1}")
    @MethodSource("matedPlyAndDepth")
    public void mateScoresTheSameAtEveryDepth(final int ply, final int depth) {
        final var tree = ScriptedTree.builder();
        for (int p = 0; p < ply; p++) {
            tree.moves(line(p), "0");
        }
        tree.moves(line(ply)).score(line(ply), mateAtLeaf(ply));

        assertEquals(rootView(ply, CHECK_MATE_VALUE + ply), rootScore(tree.build(), depth));
    }

    private static Stream<Arguments> matedPlyAndDepth() {
        return IntStream.rangeClosed(1, 4).boxed()
                .flatMap(ply -> IntStream.rangeClosed(ply, ply + 2).mapToObj(depth -> Arguments.of(ply, depth)));
    }

    /**
     * The root side can mate at ply 3 with "long" or at ply 1 with "short". The finder
     * searches "long" first, and still picks "short".
     */
    @ParameterizedTest(name = "depth {0}")
    @CsvSource({"3", "4"})
    public void winningSidePicksTheShorterMate(final int depth) {
        final var tree = ScriptedTree.builder()
                .moves("", "long", "short")
                .moves("long", "x")
                .moves("long x", "m")
                .moves("long x m").score("long x m", mateAtLeaf(3))
                .moves("short").score("short", mateAtLeaf(1))
                .build();
        final var search = tree.search(new FakeClock(1));

        assertEquals("short", search.label(search.finder().findBestMove(depth)));
        assertEquals(-(CHECK_MATE_VALUE + 1), rootScore(tree, depth));
    }

    /**
     * Every root move loses. After "a" the root side is mated at ply 2, after "b" at ply 4.
     * The finder picks "b", which holds out longer.
     */
    @ParameterizedTest(name = "depth {0}")
    @CsvSource({"4", "5"})
    public void losingSidePicksTheLongerMate(final int depth) {
        final var tree = ScriptedTree.builder()
                .moves("", "a", "b")
                .moves("a", "x")
                .moves("a x").score("a x", mateAtLeaf(2))
                .moves("b", "x")
                .moves("b x", "y")
                .moves("b x y", "z")
                .moves("b x y z").score("b x y z", mateAtLeaf(4))
                .build();
        final var search = tree.search(new FakeClock(1));

        assertEquals("b", search.label(search.finder().findBestMove(depth)));
        assertEquals(CHECK_MATE_VALUE + 4, rootScore(tree, depth));
    }

    /**
     * Depth 1 finds that "a" mates, so iterative deepening stops, although the clock never
     * advances. Depth 2 would fail, because the tree scripts no moves below depth 1.
     */
    @Test
    public void iterativeDeepeningStopsWhenTheRootSideMates() {
        final var tree = ScriptedTree.builder()
                .moves("", "a", "b")
                .score("a", mateAtLeaf(1)).score("b", 0)
                .build();
        final var search = tree.search(new FakeClock(0));

        assertEquals("a", search.label(search.finder().findBestMoveWithinTime(1_000)));
        assertEquals(List.of("a", "b"), search.evaluator().leaves());
    }

    /**
     * Depth 2 finds that the root side is mated after its only move, so iterative deepening
     * stops, although the clock never advances. Depth 3 would fail, because the tree scripts
     * no moves below depth 2.
     */
    @Test
    public void iterativeDeepeningStopsWhenTheRootSideIsMated() {
        final var tree = ScriptedTree.builder()
                .moves("", "a")
                .moves("a", "x")
                .score("a", 0).score("a x", mateAtLeaf(2))
                .build();
        final var search = tree.search(new FakeClock(0));

        assertEquals("a", search.label(search.finder().findBestMoveWithinTime(1_000)));
        assertEquals(List.of("a", "a x"), search.evaluator().leaves());
    }

    /**
     * The constants make this test always pass today. It fails if someone later changes a
     * constant so that a mate score leaves the bounds, or falls below the mate threshold.
     */
    @SuppressWarnings("ConstantValue")
    @Test
    public void mateScoresLieBetweenTheThresholdAndTheBounds() {
        for (int ply = 0; ply < MAX_POSITIONS; ply++) {
            final int score = Math.abs(CHECK_MATE_VALUE + ply);
            assertTrue(score >= MATE_THRESHOLD, "ply " + ply);
            assertTrue(score < ILLEGAL_CHECK_VALUE && score < BETA_START, "ply " + ply);
        }
        assertTrue(Math.abs(DRAW_VALUE) < MATE_THRESHOLD);
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Returns the root score of {@code tree} searched to {@code depth}, from a new search.
     * The root sits at ply 0, like the root of a real search.
     */
    private static int rootScore(final ScriptedTree tree, final int depth) {
        final ScriptedSearch search = tree.search(new FakeClock(1));
        search.finder().setMaxDepth(depth);
        return search.finder().alphaBeta(depth, ALPHA_START, BETA_START);
    }

    /**
     * Returns the score to script for a mated leaf at {@code ply}, from the root view, so that
     * {@code FakeEvaluator} returns {@code CHECK_MATE_VALUE} for the mated side.
     */
    private static int mateAtLeaf(final int ply) {
        return rootView(ply, CHECK_MATE_VALUE);
    }

    /**
     * Converts {@code score}, from the view of the side to move at {@code ply}, to the root view.
     */
    private static int rootView(final int ply, final int score) {
        return (ply % 2 == 0) ? score : -score;
    }

    /**
     * Returns the path of {@code plies} moves labelled "0".
     */
    private static String line(final int plies) {
        return "0 ".repeat(plies).trim();
    }

    private static int pow(final int base, final int exponent) {
        int result = 1;
        for (int i = 0; i < exponent; i++) {
            result *= base;
        }
        return result;
    }
}
