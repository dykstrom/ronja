/*
 * Copyright (C) 2016 Johan Dykstrom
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
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.test.AbstractTestCase;

import static org.junit.jupiter.api.Assertions.*;

/**
 * This class is for testing class {@code MaterialEvaluator} using JUnit.
 *
 * @author Johan Dykstrom
 * @see MaterialEvaluator
 */
public class MaterialEvaluatorTest extends AbstractTestCase {

    private final MaterialEvaluator evaluator = new MaterialEvaluator();

    // ------------------------------------------------------------------------

    @Test
    public void testEvaluate() throws Exception {
        int score = evaluator.evaluate(FenParser.parse(FEN_START));
        assertTrue(score >= 0);
    }

    @Test
    public void testCalculatePieceValues() throws Exception {
        assertEquals(0, evaluator.calculatePieceValues(FenParser.parse(FEN_START)));
        assertEquals(-5500, evaluator.calculatePieceValues(FenParser.parse(FEN_TWO_QUEENS)));
        assertEquals(-2000, evaluator.calculatePieceValues(FenParser.parse(FEN_END_GAME_3)));
    }

    /**
     * Even the most material a side can have scores far below a mate. See the rule "Mate scores"
     * in docs/architecture/search.md.
     */
    @Test
    public void maxMaterialScoresBelowTheMateThreshold() throws Exception {
        final int white = evaluator.evaluate(FenParser.parse(FEN_MAX_MATERIAL_WHITE));
        final int black = evaluator.evaluate(FenParser.parse(FEN_MAX_MATERIAL_BLACK));

        assertTrue(white > 100_000 && white < AlphaBetaFinder.MATE_THRESHOLD, "white " + white);
        assertTrue(black > 100_000 && black < AlphaBetaFinder.MATE_THRESHOLD, "black " + black);
    }

    @Test
    public void testCalculateAttackedSquares() throws Exception {
        assertEquals(0, evaluator.calculateAttackedSquares(FenParser.parse(FEN_START)));
        assertEquals(-20, evaluator.calculateAttackedSquares(FenParser.parse(FEN_END_GAME_3)));
    }
}
