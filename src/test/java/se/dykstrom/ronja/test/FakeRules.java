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

import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.engine.core.Rules;

/**
 * Rules for tests that never report an illegal check or a draw. A {@link ScriptedTree}
 * search needs them, because its moves leave a board that is not a real chess position.
 */
public final class FakeRules implements Rules {

    @Override
    public boolean isIllegalCheck(final Game game) {
        return false;
    }

    @Override
    public boolean isDraw(final Game game) {
        return false;
    }
}
