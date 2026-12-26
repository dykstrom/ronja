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

package se.dykstrom.ronja.test;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.test.ScriptedTree.Ordering;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.common.model.Piece.PAWN;
import static se.dykstrom.ronja.common.model.Square.E2_IDX;
import static se.dykstrom.ronja.common.model.Square.E4_IDX;
import static se.dykstrom.ronja.engine.core.MoveGenerator.MAX_MOVES;
import static se.dykstrom.ronja.engine.core.MoveGenerator.MAX_POSITIONS;

/**
 * Tests the fixtures {@link ScriptedTree}, {@link FakeGenerator} and {@link FakeEvaluator}.
 */
public class ScriptedTreeTest {

    /** The tree from the {@link ScriptedTree} example: the finder cuts off after "b e". */
    private static final ScriptedTree EXAMPLE = ScriptedTree.builder()
            .moves("", "a", "b")
            .moves("a", "c", "d")
            .moves("b", "e", "f")
            .score("a c", 3).score("a d", 5).score("b e", 2).score("b f", 9)
            .build();

    private final Game game = new Game(OpeningBook.DEFAULT);

    // -----------------------------------------------------------------------
    // FakeGenerator and FakeEvaluator
    // -----------------------------------------------------------------------

    @Test
    public void generatorReturnsTheScriptedChildrenOfEachPath() {
        final var generator = new FakeGenerator(EXAMPLE, game);

        assertMoves(generator, 0, 2);
        game.makeMove(ScriptedTree.move(1));
        assertMoves(generator, 1, 2);
        assertEquals("b", EXAMPLE.path(game.getMoves()));
        game.makeMove(ScriptedTree.move(0));
        assertEquals("b e", EXAMPLE.path(game.getMoves()));
    }

    @Test
    public void generatorKeepsOneMoveListPerDepth() {
        final var tree = ScriptedTree.builder().moves("", "a", "b", "c").moves("a", "d").build();
        final var generator = new FakeGenerator(tree, game);

        assertEquals(3, generator.generateMoves(Position.start(), 2));
        game.makeMove(ScriptedTree.move(0));
        assertEquals(1, generator.generateMoves(Position.start(), 1));

        final int[] expected = {ScriptedTree.move(0), ScriptedTree.move(1), ScriptedTree.move(2)};
        assertArrayEquals(expected, Arrays.copyOf(generator.moves(2), 3));
        assertEquals(ScriptedTree.move(0), generator.moves(1)[0]);
    }

    @Test
    public void listedOrderIsHighestMoveFirst() {
        for (int index = 1; index < MAX_MOVES; index++) {
            assertTrue(ScriptedTree.move(index - 1) > ScriptedTree.move(index), "index " + index);
        }
    }

    @Test
    public void evaluatorNegatesRootViewScoresAtOddPlies() {
        final var tree = ScriptedTree.builder()
                .moves("", "a").moves("a", "b").moves("a b", "c")
                .score("", 1).score("a", 2).score("a b", 3).score("a b c", 4)
                .build();
        final var evaluator = new FakeEvaluator(tree, game);

        assertEquals(1, evaluator.evaluate(Position.start()));
        game.makeMove(ScriptedTree.move(0));
        assertEquals(-2, evaluator.evaluate(Position.start()));
        game.makeMove(ScriptedTree.move(0));
        assertEquals(3, evaluator.evaluate(Position.start()));
        game.makeMove(ScriptedTree.move(0));
        assertEquals(-4, evaluator.evaluate(Position.start()));
    }

    @Test
    public void evaluatorRecordsLeavesInOrder() {
        final var evaluator = new FakeEvaluator(EXAMPLE, game);

        game.makeMove(ScriptedTree.move(1));
        game.makeMove(ScriptedTree.move(1));
        evaluator.evaluate(Position.start());
        game.unmakeMove();
        game.makeMove(ScriptedTree.move(0));
        evaluator.evaluate(Position.start());
        game.unmakeMove();
        game.unmakeMove();
        game.makeMove(ScriptedTree.move(0));
        game.makeMove(ScriptedTree.move(0));
        evaluator.evaluate(Position.start());

        assertEquals(List.of("b f", "b e", "a c"), evaluator.leaves());
    }

    // -----------------------------------------------------------------------
    // Built-in shapes
    // -----------------------------------------------------------------------

    @Test
    public void forcedLineHasOneMovePerNode() {
        final var tree = ScriptedTree.forcedLine(3, 7);

        assertEquals(List.of("0"), tree.children(""));
        assertEquals(List.of("0"), tree.children("0"));
        assertEquals(List.of("0"), tree.children("0 0"));
        assertNull(tree.children("0 0 0"));
        assertEquals(List.of("0 0 0"), leaves(tree));
        assertEquals(7, tree.score("0 0 0"));
    }

    @Test
    public void equalMovesHasEqualLeavesAtTheRoot() {
        final var tree = ScriptedTree.equalMoves(3, 5);

        assertEquals(List.of("0", "1", "2"), tree.children(""));
        assertEquals(List.of("0", "1", "2"), leaves(tree));
        for (final String leaf : leaves(tree)) {
            assertEquals(5, tree.score(leaf));
        }
    }

    @Test
    public void uniformTreeHasBranchingToTheDepthLeaves() {
        final var tree = ScriptedTree.uniform(3, 4, Ordering.BEST_FIRST);

        final var leaves = leaves(tree);
        assertEquals(81, leaves.size());
        for (final String leaf : leaves) {
            assertEquals(4, leaf.split(" ").length, leaf);
        }
    }

    @Test
    public void uniformBestFirstHasTheBestMoveFirstAtEveryNode() {
        assertBestChildAtEveryNode(ScriptedTree.uniform(3, 4, Ordering.BEST_FIRST), 0);
        assertBestChildAtEveryNode(ScriptedTree.uniform(2, 5, Ordering.BEST_FIRST), 0);
    }

    @Test
    public void uniformBestLastHasTheBestMoveLastAtEveryNode() {
        assertBestChildAtEveryNode(ScriptedTree.uniform(3, 4, Ordering.BEST_LAST), 2);
        assertBestChildAtEveryNode(ScriptedTree.uniform(2, 5, Ordering.BEST_LAST), 1);
    }

    // -----------------------------------------------------------------------
    // Searching with AlphaBetaFinder
    // -----------------------------------------------------------------------

    @Test
    public void finderSearchesMovesInTheListedOrder() {
        final var search = ScriptedTree.equalMoves(4, 0).search(new FakeClock(1));

        search.finder().findBestMove(1);

        assertEquals(List.of("0", "1", "2", "3"), search.evaluator().leaves());
    }

    @Test
    public void finderSearchesTheExampleTree() {
        final var search = EXAMPLE.search(new FakeClock(1));

        final int best = search.finder().findBestMove(2);

        assertEquals("a", search.label(best));
        assertEquals(List.of("a c", "a d", "b e"), search.evaluator().leaves());
    }

    @Test
    public void finderSearchesAForcedLineToTheDepthLimit() {
        final int depth = MAX_POSITIONS - 1;
        final var search = ScriptedTree.forcedLine(depth, 1).search(new FakeClock(1));

        search.finder().findBestMove(depth);

        assertEquals(List.of("0 ".repeat(depth).trim()), search.evaluator().leaves());
    }

    @Test
    public void finderSearchesTheMostMovesAllowed() {
        final var search = ScriptedTree.equalMoves(MAX_MOVES, 0).search(new FakeClock(1));

        search.finder().findBestMove(1);

        assertEquals(MAX_MOVES, search.evaluator().leaves().size());
    }

    // -----------------------------------------------------------------------
    // Failures
    // -----------------------------------------------------------------------

    @Test
    public void generatorFailsOnAPathWithNoScriptedMoves() {
        final var search = ScriptedTree.equalMoves(2, 0).search(new FakeClock(1));

        assertFailsWith("\"0\"", () -> search.finder().findBestMove(2));
    }

    @Test
    public void evaluatorFailsOnAPathWithNoScriptedScore() {
        final var search = ScriptedTree.builder().moves("", "a").build().search(new FakeClock(1));

        assertFailsWith("\"a\"", () -> search.finder().findBestMove(1));
    }

    @Test
    public void fakesFailOnAMoveThatIsNotAChild() {
        final var generator = new FakeGenerator(EXAMPLE, game);
        final var evaluator = new FakeEvaluator(EXAMPLE, game);

        game.makeMove(Move.create(PAWN, E2_IDX, E4_IDX));
        assertFailsWith("\"\"", () -> generator.generateMoves(Position.start(), 1));
        assertFailsWith("\"\"", () -> evaluator.evaluate(Position.start()));

        game.unmakeMove();
        game.makeMove(ScriptedTree.move(2));
        assertFailsWith("\"\"", () -> generator.generateMoves(Position.start(), 1));
    }

    @Test
    public void fakesFailOnAMoveBelowALeaf() {
        final var evaluator = new FakeEvaluator(EXAMPLE, game);

        game.makeMove(ScriptedTree.move(0));
        game.makeMove(ScriptedTree.move(0));
        game.makeMove(ScriptedTree.move(0));

        assertFailsWith("\"a c\"", () -> evaluator.evaluate(Position.start()));
    }

    @Test
    public void buildRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> ScriptedTree.builder().moves("", "a", "a").build());
        assertThrows(IllegalArgumentException.class, () -> ScriptedTree.builder().moves("", "a b").build());
        assertThrows(IllegalArgumentException.class, () -> ScriptedTree.builder().moves("", "").build());
        assertThrows(IllegalArgumentException.class, () -> ScriptedTree.equalMoves(MAX_MOVES + 1, 0));
        assertThrows(IllegalArgumentException.class, () -> ScriptedTree.builder().moves("", "a").moves("", "b").build());
        assertThrows(IllegalArgumentException.class, () -> ScriptedTree.builder().score("a", 1).score("a", 2).build());
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static void assertMoves(final FakeGenerator generator, final int depth, final int expectedCount) {
        final int count = generator.generateMoves(Position.start(), depth);
        assertEquals(expectedCount, count);
        final int[] expected = new int[count];
        Arrays.setAll(expected, ScriptedTree::move);
        assertArrayEquals(expected, Arrays.copyOf(generator.moves(depth), count));
    }

    private static void assertFailsWith(final String expectedInMessage, final Executable executable) {
        final var error = assertThrows(AssertionError.class, executable);
        assertTrue(error.getMessage().contains(expectedInMessage), error.getMessage());
    }

    /**
     * Returns the scored paths of {@code tree} that have no children, in depth-first order.
     */
    private static List<String> leaves(final ScriptedTree tree) {
        final List<String> leaves = new ArrayList<>();
        collectLeaves(tree, "", leaves);
        return leaves;
    }

    private static void collectLeaves(final ScriptedTree tree, final String path, final List<String> leaves) {
        final List<String> children = tree.children(path);
        if (children == null) {
            if (tree.score(path) != null) {
                leaves.add(path);
            }
            return;
        }
        for (final String label : children) {
            collectLeaves(tree, path.isEmpty() ? label : path + " " + label, leaves);
        }
    }

    /**
     * Asserts that at every node of {@code tree}, the child at {@code expectedIndex} is strictly
     * the best for the side to move, by plain minimax over root-view scores.
     */
    private static void assertBestChildAtEveryNode(final ScriptedTree tree, final int expectedIndex) {
        minimax(tree, "", 0, expectedIndex);
    }

    private static int minimax(final ScriptedTree tree, final String path, final int ply, final int expectedIndex) {
        final List<String> children = tree.children(path);
        if (children == null) {
            return tree.score(path);
        }
        final boolean max = ply % 2 == 0;
        int bestIndex = -1;
        int bestValue = 0;
        boolean tied = false;
        for (int index = 0; index < children.size(); index++) {
            final String child = path.isEmpty() ? children.get(index) : path + " " + children.get(index);
            final int value = minimax(tree, child, ply + 1, expectedIndex);
            if (bestIndex == -1 || (max ? value > bestValue : value < bestValue)) {
                bestIndex = index;
                bestValue = value;
                tied = false;
            } else if (value == bestValue) {
                tied = true;
            }
        }
        assertEquals(expectedIndex, bestIndex, "path \"" + path + "\"");
        assertFalse(tied, "tie at path \"" + path + "\"");
        return bestValue;
    }
}
