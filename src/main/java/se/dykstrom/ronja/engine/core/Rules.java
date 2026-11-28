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

import se.dykstrom.ronja.common.model.Game;

/**
 * The chess rules the search checks at every node before it evaluates or searches
 * deeper. {@link ChessRules} is the implementation the engine plays with. Tests can
 * pass their own rules to {@link AlphaBetaFinder}.
 *
 * @author Johan Dykstrom
 */
public interface Rules {

    /**
     * Returns {@code true} if the side that just moved left its own king in check
     * in the current position of the given game.
     */
    boolean isIllegalCheck(Game game);

    /**
     * Returns {@code true} if the current position of the given game is a draw.
     */
    boolean isDraw(Game game);
}
