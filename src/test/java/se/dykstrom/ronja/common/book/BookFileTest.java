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
import se.dykstrom.ronja.common.book.BookChecker.Violation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the opening book that ships with Ronja. The mistakes that the book is known to have are listed in
 * {@code known-book-violations.txt}. The test fails if the book has a mistake that is not in the list, and
 * also if the list has a mistake that is no longer in the book.
 *
 * @author Johan Dykstrom
 * @see BookChecker
 */
public class BookFileTest {

    private static final Path BOOK = Path.of("src/main/scripts/book.csv");
    private static final Path KNOWN_VIOLATIONS = Path.of("src/test/resources/known-book-violations.txt");

    @Test
    public void shouldOnlyHaveKnownViolations() throws IOException {
        List<String> fixed = new ArrayList<>(Files.readAllLines(KNOWN_VIOLATIONS)
                                                  .stream()
                                                  .filter(line -> !line.isBlank() && !line.startsWith("#"))
                                                  .toList());
        List<Violation> added = new ArrayList<>();
        for (Violation violation : BookChecker.check(Files.readAllLines(BOOK))) {
            // Remove one known violation for each one found, so that a second mistake with the same text is reported
            if (!fixed.remove(violation.description())) {
                added.add(violation);
            }
        }

        assertTrue(added.isEmpty() && fixed.isEmpty(), () -> message(added, fixed));
    }

    private static String message(List<Violation> added, List<String> fixed) {
        StringBuilder builder = new StringBuilder();
        if (!added.isEmpty()) {
            builder.append("\nNew mistakes in ").append(BOOK).append(", fix them:\n");
            added.forEach(violation -> builder.append("  ").append(violation).append("\n"));
        }
        if (!fixed.isEmpty()) {
            builder.append("\nNo longer in ").append(BOOK).append(", remove from ").append(KNOWN_VIOLATIONS).append(":\n");
            fixed.forEach(description -> builder.append("  ").append(description).append("\n"));
        }
        return builder.toString();
    }
}
