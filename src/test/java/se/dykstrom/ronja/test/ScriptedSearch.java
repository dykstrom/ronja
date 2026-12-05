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

import se.dykstrom.ronja.engine.core.AlphaBetaFinder;

/**
 * A search over a {@link ScriptedTree}, which {@link ScriptedTree#search} returns.
 *
 * @param tree The tree the finder searches.
 * @param finder The finder, which uses a {@link FakeGenerator}, the {@code evaluator}, and {@link FakeRules}.
 * @param evaluator The evaluator the finder scores leaves with.
 */
public record ScriptedSearch(ScriptedTree tree, AlphaBetaFinder finder, FakeEvaluator evaluator) {

    /**
     * Returns the label of {@code move} as a child of the root, for example the move the finder returned.
     *
     * @throws AssertionError If {@code move} is not a child of the root.
     */
    public String label(final int move) {
        return tree.rootLabel(move);
    }
}
