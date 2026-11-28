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

import se.dykstrom.ronja.common.model.Position;

/**
 * Generates the moves the search tries. {@link FullMoveGenerator} is the generator
 * the engine plays with. Tests can pass their own generator to {@link AlphaBetaFinder}.
 *
 * <p>The generator keeps one move list for each search depth. A call to
 * {@link #generateMoves(Position, int)} fills the list for that depth, and
 * {@link #moves(int)} returns it.
 *
 * @author Johan Dykstrom
 */
public interface MoveGenerator {

    /** The number of move lists, one for each search depth. */
    int MAX_POSITIONS = 50;

    /** The maximum number of moves in one move list. */
    int MAX_MOVES = 200;

    /**
     * Generates the moves for the given position into the move list for the given depth,
     * and returns the number of moves generated.
     *
     * @param position The position to generate moves for.
     * @param depth The current depth in the search tree.
     * @return The number of moves generated.
     */
    int generateMoves(Position position, int depth);

    /**
     * Returns the move list for the given depth. The returned array is the list itself,
     * not a copy, so the search can sort it in place. Only the first entries are valid,
     * as many as the last call to {@link #generateMoves(Position, int)} returned for
     * this depth.
     *
     * @param depth The depth in the search tree.
     */
    int[] moves(int depth);
}
