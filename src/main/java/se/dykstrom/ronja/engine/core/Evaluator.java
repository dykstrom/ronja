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
 * Scores positions for the search. {@link MaterialEvaluator} is the evaluator the
 * engine plays with. Tests can pass their own evaluator to {@link AlphaBetaFinder}.
 *
 * @author Johan Dykstrom
 */
public interface Evaluator {

    /** Value returned if the side to move is in check, which is illegal. */
    int ILLEGAL_CHECK_VALUE = 2000000;

    /** Value returned if the side to move is checkmated. */
    int CHECK_MATE_VALUE = -1000000;

    /** Value returned if the position is a draw. */
    int DRAW_VALUE = 0;

    /**
     * Evaluates the given position, and returns a score. The score will be
     * positive if the side to move is in the lead.
     *
     * @param position The position to evaluate.
     */
    int evaluate(Position position);
}
