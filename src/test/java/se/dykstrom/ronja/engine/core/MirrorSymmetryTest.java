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

import java.text.ParseException;

import org.junit.jupiter.api.Test;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.test.Mirror;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks the mirror symmetry properties for few games, so the test is fast enough for `mvn test`.
 * {@link MirrorSymmetryIT} checks the same properties for many games. This class also tests
 * {@link Mirror} with fixed positions.
 *
 * @author Johan Dykstrom
 */
class MirrorSymmetryTest extends MirrorSymmetryProperties {

    @Override
    protected int tries() {
        return 300;
    }

    @Override
    protected int searchTries() {
        return 100;
    }

    @Test
    void mirrorOfPerftPosition4IsTheMirroredPerftPosition() throws ParseException {
        Position expected = FenParser.parse(FEN_PERFT_4_MIRRORED);
        Position actual = Mirror.mirror(FenParser.parse(FEN_PERFT_4));
        assertEquals(FEN_PERFT_4_MIRRORED, FenParser.format(actual));
        assertEquals(expected, actual);
        assertEquals(expected.whiteAttack(), actual.whiteAttack());
        assertEquals(expected.blackAttack(), actual.blackAttack());
    }

    @Test
    void mirrorOfStartPositionIsStartPositionWithBlackToMove() {
        Position expected = Position.start();
        expected.setActiveColor(Color.BLACK);
        Position actual = Mirror.mirror(Position.start());
        assertEquals(expected, actual);
        assertEquals(expected.whiteAttack(), actual.whiteAttack());
        assertEquals(expected.blackAttack(), actual.blackAttack());
    }
}
