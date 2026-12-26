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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Piece;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.engine.core.AlphaBetaFinder;

import static se.dykstrom.ronja.engine.core.MoveGenerator.MAX_MOVES;

/**
 * A game tree for tests, which {@link FakeGenerator} and {@link FakeEvaluator} serve to
 * {@link AlphaBetaFinder}. A test names each move with a label, unique among its siblings.
 * A path is the labels from the root, separated by single spaces, such as {@code "a c"}.
 * The root path is {@code ""}.
 *
 * <p>The tree holds the labels of the child moves for each scripted path, and a score for
 * each scored path. A path can have both, so a test can score a node for one search depth
 * and search below it for another. Scores are from the view of the side to move at the root.
 *
 * <p>The child at index {@code i} of a node is the move {@link #move(int) move(i)}. The moves
 * are knight moves whose integer values fall as the index grows. The finder searches the
 * highest integer first, so it searches the children in the order the test listed them.
 * The moves are not legal chess moves, so the search must use {@link FakeRules}. No move
 * starts or ends on e1 or e8, so the kings of the start position stay on the board, and
 * {@code Position.makeMoveFromPosition} can still compute the attacked squares.
 */
public final class ScriptedTree {

    /** The order of the children in a {@link #uniform(int, int, Ordering) uniform} tree. */
    public enum Ordering {
        /** The first child is the strictly best move for the side to move at every node. */
        BEST_FIRST,
        /** The last child is the strictly best move for the side to move at every node. */
        BEST_LAST
    }

    /** The move for each child index, highest first. */
    private static final int[] MOVES = createMoves();

    /** The child index of each move in {@link #MOVES}. */
    private static final Map<Integer, Integer> INDEXES = createIndexes();

    private final Map<String, List<String>> children;
    private final Map<String, Integer> scores;

    private ScriptedTree(final Map<String, List<String>> children, final Map<String, Integer> scores) {
        this.children = Map.copyOf(children);
        this.scores = Map.copyOf(scores);
    }

    /**
     * Returns a builder for a tree that the test scripts path by path.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns a tree with one move per node, labelled {@code "0"}, down to one leaf
     * {@code depth} plies below the root, scored {@code score}.
     */
    public static ScriptedTree forcedLine(final int depth, final int score) {
        final var builder = builder();
        String path = "";
        for (int ply = 0; ply < depth; ply++) {
            builder.moves(path, "0");
            path = child(path, "0");
        }
        return builder.score(path, score).build();
    }

    /**
     * Returns a tree with {@code n} root moves, labelled {@code "0"} to {@code "n-1"},
     * each a leaf scored {@code score}.
     */
    public static ScriptedTree equalMoves(final int n, final int score) {
        final var builder = builder().moves("", labels(n));
        for (int index = 0; index < n; index++) {
            builder.score(String.valueOf(index), score);
        }
        return builder.build();
    }

    /**
     * Returns a tree where every node has {@code branching} children, labelled {@code "0"}
     * and up, down to leaves {@code depth} plies below the root. The ordering decides
     * whether the first or the last child is the best move at every node.
     *
     * <p>The score of a leaf, from the root view, is the sum over the plies {@code k} of
     * {@code s(k) * index(k)}. With {@link Ordering#BEST_FIRST}, {@code s(k)} is -1 at even
     * plies and +1 at odd plies. {@link Ordering#BEST_LAST} flips every sign.
     */
    public static ScriptedTree uniform(final int branching, final int depth, final Ordering ordering) {
        final var builder = builder();
        addUniform(builder, "", 0, 0, branching, depth, ordering == Ordering.BEST_FIRST ? -1 : 1);
        return builder.build();
    }

    private static void addUniform(final Builder builder, final String path, final int ply, final int score,
                                   final int branching, final int depth, final int evenSign) {
        if (ply == depth) {
            builder.score(path, score);
            return;
        }
        builder.moves(path, labels(branching));
        final int sign = (ply % 2 == 0) ? evenSign : -evenSign;
        for (int index = 0; index < branching; index++) {
            addUniform(builder, child(path, String.valueOf(index)), ply + 1, score + sign * index,
                       branching, depth, evenSign);
        }
    }

    private static String[] labels(final int n) {
        final var labels = new String[n];
        for (int index = 0; index < n; index++) {
            labels[index] = String.valueOf(index);
        }
        return labels;
    }

    private static String child(final String path, final String label) {
        return path.isEmpty() ? label : path + " " + label;
    }

    /**
     * Returns {@code MAX_MOVES} knight moves, highest first, that neither start nor end on e1 or e8.
     */
    private static int[] createMoves() {
        final int[] moves = new int[MAX_MOVES];
        int index = 0;
        for (int from = 63; index < MAX_MOVES; from--) {
            for (int to = 63; to >= 0 && index < MAX_MOVES; to--) {
                if (!isKingSquare(from) && !isKingSquare(to)) {
                    moves[index++] = Move.create(Piece.KNIGHT, from, to);
                }
            }
        }
        return moves;
    }

    private static boolean isKingSquare(final int square) {
        return square == Square.E1_IDX || square == Square.E8_IDX;
    }

    private static Map<Integer, Integer> createIndexes() {
        final Map<Integer, Integer> indexes = new HashMap<>();
        for (int index = 0; index < MAX_MOVES; index++) {
            indexes.put(MOVES[index], index);
        }
        return Map.copyOf(indexes);
    }

    /**
     * Returns the move for the child at {@code index} of any node.
     */
    public static int move(final int index) {
        return MOVES[index];
    }

    /**
     * Returns the child index of {@code move}, or -1 if no child index gives this move.
     */
    private static int index(final int move) {
        return INDEXES.getOrDefault(move, -1);
    }

    /**
     * Returns a search over this tree: a new game, a {@link FakeGenerator} and a {@link FakeEvaluator}
     * for that game, {@link FakeRules}, and an {@link AlphaBetaFinder} that uses them and {@code clock}.
     */
    public ScriptedSearch search(final LongSupplier clock) {
        final var game = new Game(OpeningBook.DEFAULT);
        final var evaluator = new FakeEvaluator(this, game);
        final var finder = new AlphaBetaFinder(game, clock, new FakeGenerator(this, game), evaluator, new FakeRules());
        return new ScriptedSearch(this, finder, evaluator);
    }

    /**
     * Returns the labels of the children of {@code path}, or {@code null} if the path has no scripted moves.
     */
    List<String> children(final String path) {
        return children.get(path);
    }

    /**
     * Returns the root-view score of {@code path}, or {@code null} if the path has no scripted score.
     */
    Integer score(final String path) {
        return scores.get(path);
    }

    /**
     * Returns the label of {@code move} as a child of the root.
     *
     * @throws AssertionError If {@code move} is not a child of the root.
     */
    String rootLabel(final int move) {
        return label("", move);
    }

    /**
     * Returns the path of the moves made from the root.
     *
     * @throws AssertionError If a move is not a child of the node it was made from.
     */
    String path(final int[] moves) {
        String path = "";
        for (final int move : moves) {
            path = child(path, label(path, move));
        }
        return path;
    }

    private String label(final String path, final int move) {
        final List<String> labels = children.get(path);
        if (labels == null) {
            throw new AssertionError("a move was made at path \"" + path + "\", which has no scripted moves");
        }
        final int index = index(move);
        if (index < 0 || index >= labels.size()) {
            throw new AssertionError("move " + move + " is not a child of path \"" + path + "\"");
        }
        return labels.get(index);
    }

    /**
     * Scripts a {@link ScriptedTree} path by path.
     */
    public static final class Builder {

        private final List<Map.Entry<String, List<String>>> moves = new ArrayList<>();
        private final List<Map.Entry<String, Integer>> scores = new ArrayList<>();

        private Builder() { }

        /**
         * Scripts the child moves of {@code path}, in the order the finder searches them.
         * With no labels, the path is a node with no moves.
         */
        public Builder moves(final String path, final String... labels) {
            moves.add(Map.entry(path, List.of(labels)));
            return this;
        }

        /**
         * Scripts the score of {@code path}, from the view of the side to move at the root.
         */
        public Builder score(final String path, final int score) {
            scores.add(Map.entry(path, score));
            return this;
        }

        /**
         * Returns the scripted tree.
         *
         * @throws IllegalArgumentException If a label is empty or contains a space, if siblings share
         *                                  a label, if a node has more than {@code MAX_MOVES} children,
         *                                  or if a path has its moves or its score scripted twice.
         */
        public ScriptedTree build() {
            final Map<String, List<String>> childMap = new HashMap<>();
            for (final var entry : moves) {
                final String path = entry.getKey();
                final List<String> labels = entry.getValue();
                if (labels.size() > MAX_MOVES) {
                    throw new IllegalArgumentException("path \"" + path + "\" has " + labels.size()
                                                       + " moves, more than " + MAX_MOVES);
                }
                final Set<String> seen = new HashSet<>();
                for (final String label : labels) {
                    if (label.isEmpty() || label.contains(" ")) {
                        throw new IllegalArgumentException("path \"" + path + "\" has the label \"" + label
                                                           + "\", which is empty or contains a space");
                    }
                    if (!seen.add(label)) {
                        throw new IllegalArgumentException("path \"" + path + "\" has the label \"" + label + "\" twice");
                    }
                }
                if (childMap.put(path, labels) != null) {
                    throw new IllegalArgumentException("path \"" + path + "\" has its moves scripted twice");
                }
            }
            final Map<String, Integer> scoreMap = new HashMap<>();
            for (final var entry : scores) {
                if (scoreMap.put(entry.getKey(), entry.getValue()) != null) {
                    throw new IllegalArgumentException("path \"" + entry.getKey() + "\" has its score scripted twice");
                }
            }
            return new ScriptedTree(childMap, scoreMap);
        }
    }
}
