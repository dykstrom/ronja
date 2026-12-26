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

package se.dykstrom.ronja.common.book;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import se.dykstrom.ronja.common.book.BookChecker.Violation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests class {@code BookChecker}.
 *
 * @author Johan Dykstrom
 * @see BookChecker
 */
public class BookCheckerTest {

    @Test
    public void shouldAcceptValidLines() {
        assertViolations(List.of(
                "# A comment",
                "",
                ";e2e4/100;B00 King's Pawn Opening",
                ";d2d4/50;",
                "e2e4;e7e5/100;C20 King's Pawn Game"));
    }

    @Test
    public void shouldReportRepeatedLine() {
        assertViolations(List.of("# A comment", ";e2e4/100;", ";d2d4/100;", ";e2e4/50;"),
                new Violation("Duplicate move: ;e2e4 = ;e2e4", List.of(2, 4)));
    }

    @Test
    public void shouldReportDuplicateInDifferentNotations() {
        assertViolations(List.of("e2e4;g8f6/100;", "e4;Nf6/100;"),
                new Violation("Duplicate move: e2e4;g8f6 = e4;Nf6", List.of(1, 2)));
    }

    @Test
    public void shouldReportDuplicateThroughAnotherMoveOrder() {
        assertViolations(List.of("d2d4 d7d6 e2e4 g8f6;b1c3/100;", "e2e4 d7d6 d2d4 g8f6;b1c3/100;"),
                new Violation("Duplicate move: d2d4 d7d6 e2e4 g8f6;b1c3 = e2e4 d7d6 d2d4 g8f6;b1c3", List.of(1, 2)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "e7e5;e7e5/100;",   // Illegal opening move
            "e2e4;d2d4/100;",   // Illegal book move
            "e2e5;e7e5/100;",   // Illegal opening move that the parser accepts
            "e2e4;e7e4/100;",   // Illegal book move that the parser accepts
            "e2e4 e7e5 d2d3 f8b4;a2a3/100;",    // The book move leaves the king in check
            "e2e4;e7e5/foo;",   // Bad weight
            "e2e4;e7e5;",       // No weight
            "e2e4;;",           // No book move
            "e2e4;e7e5/100",    // Too few fields
            "e2e4;e7e5/100;;"   // Too many fields
    })
    public void shouldReportUnusableLine(String line) {
        assertViolations(List.of(line), new Violation("Unusable line: " + line, List.of(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"King's Gambit", "F00 King's Gambit", "C3 King's Gambit", "C30King's Gambit", "C30"})
    public void shouldReportNameWithoutEcoCode(String name) {
        assertViolations(List.of(";e2e4/100;" + name), new Violation("No ECO code: " + name, List.of(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"C18 French, 6... c7", "C18 French, 6...c7", "C18 French, 6.", "C18 French, 6.Xc7", "C18 French, 2.e2"})
    public void shouldReportBadMoveInName(String name) {
        assertViolations(List.of(";e2e4/100;" + name), new Violation("Bad move in name: " + name, List.of(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "C08 French, Tarrasch, Open, 4.ed ed",
            "C17 French, Winawer, Advance, 5. a3",
            "C18 French, Winawer, 6...Qc7",
            "C78 Ruy Lopez, 5.O-O",
            "B12 Caro-Kann, 3.Nd2, 4.Ngxf3",
            "B30 Sicilian, Nimzovich-Rossolimo Attack (Without ...d6)"
    })
    public void shouldAcceptMoveInName(String name) {
        assertViolations(List.of(";e2e4/100;" + name));
    }

    private static void assertViolations(List<String> lines, Violation... expected) {
        assertEquals(List.of(expected), BookChecker.check(lines));
    }
}
