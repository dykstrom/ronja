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

import org.jspecify.annotations.NonNull;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.IllegalMoveException;
import se.dykstrom.ronja.common.parser.MoveParser;
import se.dykstrom.ronja.engine.core.FullMoveGenerator;
import se.dykstrom.ronja.test.RandomGames;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds mistakes in the lines of an opening book file: lines that the parser cannot use, moves that are
 * listed twice for the same position, and malformed opening names. The checker reads the lines with
 * {@link OpeningBookParser}, so two positions are the same here exactly when they are the same in the book.
 * The parser accepts moves that break the rules of how a piece moves, so the checker looks for those itself.
 *
 * @author Johan Dykstrom
 */
final class BookChecker {

    /** An opening name starts with an ECO code. */
    private static final Pattern NAME = Pattern.compile("[A-E]\\d{2} \\S.*");

    /** A move number in an opening name, and the move that follows it. */
    private static final Pattern NUMBERED_MOVE = Pattern.compile("\\d+\\.(?:\\.\\.)?\\s*([^\\s,)]*)");

    /**
     * Castling, a piece move, a pawn capture (possibly abbreviated to two files), or a pawn move. A pawn move in
     * an opening name goes to rank 3-6. If it goes to another rank, the letter of the piece is probably missing.
     */
    private static final Pattern MOVE = Pattern.compile(
            "O-O(-O)?|[KQRBN][a-h]?[1-8]?x?[a-h][1-8]|[a-h]x?[a-h][1-8]?|[a-h][3-6]");

    /**
     * A mistake in the book.
     *
     * @param description Describes the mistake without line numbers, so it stays the same when other lines change.
     * @param lineNumbers The numbers of the lines that cause the mistake, starting at 1.
     */
    record Violation(String description, List<Integer> lineNumbers) {
        @Override
        public @NonNull String toString() {
            return description + "  (line " + lineNumbers.stream().map(String::valueOf).collect(Collectors.joining(", ")) + ")";
        }
    }

    /** One book move in one position. */
    private record Entry(Position position, int move) { }

    /**
     * The fields of a line in the file, without the weight.
     *
     * @param number The line number, starting at 1.
     * @param opening The moves that lead to the position, separated by spaces. Empty for the start position.
     * @param bookMove The book move in that position.
     * @param name The opening name, or an empty string.
     */
    private record Line(int number, String opening, String bookMove, String name) {

        /**
         * Splits a line into its fields. The parser must accept the line.
         */
        static Line of(int number, String text) {
            String[] fields = text.split(";", -1);
            return new Line(number, fields[0].trim(), fields[1].trim().split("/")[0], fields[2].trim());
        }

        /**
         * Returns all moves in the line, including the book move.
         */
        List<String> moves() {
            return List.of((opening + " " + bookMove).trim().split(" "));
        }

        /**
         * Returns the moves as they are written in the file.
         */
        String source() {
            return opening + ";" + bookMove;
        }
    }

    private BookChecker() { }

    /**
     * Checks all lines of an opening book file, including comments and empty lines.
     *
     * @param lines The lines of the file.
     * @return The mistakes found, or an empty list if there are none.
     */
    static List<Violation> check(List<String> lines) {
        List<Violation> violations = new ArrayList<>();
        // The LinkedHashMap keeps the violations in file order
        Map<Entry, List<Line>> linesByEntry = new LinkedHashMap<>();

        for (int i = 0; i < lines.size(); i++) {
            String text = lines.get(i).trim();
            if (text.isEmpty() || text.startsWith("#")) {
                continue;
            }
            int number = i + 1;

            List<Entry> entries = parse(text);
            Line line = entries.isEmpty() ? null : Line.of(number, text);
            if (line == null || !hasOnlyLegalMoves(line)) {
                violations.add(new Violation("Unusable line: " + text, List.of(number)));
                continue;
            }

            for (Entry entry : entries) {
                linesByEntry.computeIfAbsent(entry, _ -> new ArrayList<>()).add(line);
            }
            checkName(line, violations);
        }

        for (List<Line> duplicates : linesByEntry.values()) {
            if (duplicates.size() > 1) {
                violations.add(new Violation(
                        "Duplicate move: " + duplicates.stream().map(Line::source).collect(Collectors.joining(" = ")),
                        duplicates.stream().map(Line::number).toList()
                ));
            }
        }
        return violations;
    }

    /**
     * Parses a single line. Returns an empty list if the line has a syntax error, an illegal move or an illegal weight.
     */
    private static List<Entry> parse(String line) {
        try {
            return OpeningBookParser.parseLines(List.of(line))
                                    .entrySet()
                                    .stream()
                                    .flatMap(e -> e.getValue().stream().map(bm -> new Entry(e.getKey(), bm.move())))
                                    .toList();
        } catch (ParseException | IndexOutOfBoundsException e) {
            // The parser throws IndexOutOfBoundsException if the weight is missing
            return List.of();
        }
    }

    /**
     * Returns {@code true} if all moves in the line, including the book move, are legal.
     */
    private static boolean hasOnlyLegalMoves(Line line) {
        FullMoveGenerator generator = new FullMoveGenerator();
        Position position = Position.start();
        try {
            for (String text : line.moves()) {
                int move = MoveParser.parse(text, position);
                if (!RandomGames.legalMoves(position, generator).contains(move)) {
                    return false;
                }
                position.makeMove(move);
            }
            return true;
        } catch (IllegalMoveException e) {
            return false;
        }
    }

    private static void checkName(Line line, List<Violation> violations) {
        if (line.name().isEmpty()) {
            return;
        }
        if (!NAME.matcher(line.name()).matches()) {
            violations.add(new Violation("No ECO code: " + line.name(), List.of(line.number())));
        }
        Matcher matcher = NUMBERED_MOVE.matcher(line.name());
        while (matcher.find()) {
            if (!MOVE.matcher(matcher.group(1)).matches()) {
                violations.add(new Violation("Bad move in name: " + line.name(), List.of(line.number())));
            }
        }
    }
}
