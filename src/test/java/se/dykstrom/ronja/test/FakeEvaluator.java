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
import java.util.List;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.engine.core.Evaluator;

/**
 * An evaluator for tests that returns the scores a {@link ScriptedTree} scripts, and records
 * the paths it scores. It ignores the position. It reads the path from the root in
 * {@code game.getMoves()}, so the game must hold no moves when the search starts.
 */
public final class FakeEvaluator implements Evaluator {

    private final ScriptedTree tree;
    private final Game game;
    private final List<String> leaves = new ArrayList<>();

    public FakeEvaluator(final ScriptedTree tree, final Game game) {
        this.tree = tree;
        this.game = game;
    }

    /**
     * Returns the scripted score of the current path for the side to move. That is the
     * root-view score at an even number of plies below the root, and its negation at an odd number.
     *
     * @throws AssertionError If the current path has no scripted score, or if a move in
     *                        the game is not a child of the node it was made from.
     */
    @Override
    public int evaluate(final Position position) {
        final int[] moves = game.getMoves();
        final String path = tree.path(moves);
        final Integer score = tree.score(path);
        if (score == null) {
            throw new AssertionError("no score scripted for path \"" + path + "\"");
        }
        leaves.add(path);
        return (moves.length % 2 == 0) ? score : -score;
    }

    /**
     * Returns the paths this evaluator has scored, in the order it scored them.
     */
    public List<String> leaves() {
        return List.copyOf(leaves);
    }
}
