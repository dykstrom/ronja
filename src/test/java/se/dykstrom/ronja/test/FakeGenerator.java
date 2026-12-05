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

import java.util.List;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.engine.core.MoveGenerator;

/**
 * A move generator for tests that returns the moves a {@link ScriptedTree} scripts.
 * It ignores the position. It reads the path from the root in {@code game.getMoves()},
 * so the game must hold no moves when the search starts.
 */
public final class FakeGenerator implements MoveGenerator {

    private final ScriptedTree tree;
    private final Game game;
    private final int[][] moves = new int[MAX_POSITIONS][MAX_MOVES];

    public FakeGenerator(final ScriptedTree tree, final Game game) {
        this.tree = tree;
        this.game = game;
    }

    /**
     * Fills the move list for {@code depth} with the scripted children of the current path.
     *
     * @throws AssertionError If the current path has no scripted moves, or if a move in
     *                        the game is not a child of the node it was made from.
     */
    @Override
    public int generateMoves(final Position position, final int depth) {
        final String path = tree.path(game.getMoves());
        final List<String> labels = tree.children(path);
        if (labels == null) {
            throw new AssertionError("no moves scripted for path \"" + path + "\"");
        }
        for (int index = 0; index < labels.size(); index++) {
            moves[depth][index] = ScriptedTree.move(index);
        }
        return labels.size();
    }

    @Override
    public int[] moves(final int depth) {
        return moves[depth];
    }
}
