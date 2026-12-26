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

package se.dykstrom.ronja.test;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

import org.awaitility.core.ConditionTimeoutException;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.SanParser;
import se.dykstrom.ronja.engine.core.AlphaBetaFinder;
import se.dykstrom.ronja.engine.core.ChessRules;
import se.dykstrom.ronja.engine.core.Evaluator;
import se.dykstrom.ronja.engine.core.FullMoveGenerator;
import se.dykstrom.ronja.engine.core.MaterialEvaluator;
import se.dykstrom.ronja.engine.core.MoveGenerator;
import se.dykstrom.ronja.engine.core.Rules;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static se.dykstrom.ronja.common.parser.FenParser.parse;

/**
 * Utility functions related to testing.
 *
 * @author Johan Dykstrom
 */
public class TestUtils {

    /** The number in the ping commands that readAllInput sends. No test may use it in a ping of its own. */
    private static final int PING_NUMBER = 987654321;

    private TestUtils() { }

    /**
     * Returns {@code true} if the regular expression {@code regex} matches
     * at least one substring in the given list of strings.
     *
     * @param regex The regular expression to match.
     * @param list The list of strings to match in.
     */
    public static boolean containsRegex(String regex, List<String> list) {
        Pattern pattern = Pattern.compile(regex);
        for (String string : list) {
            if (pattern.matcher(string).find()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Asserts that the regular expression {@code regex} matches at least one substring in the given list of strings.
     *
     * @param regex The regular expression to match.
     * @param list The list of strings to match in.
     */
    public static void assertContainsRegex(String regex, List<String> list) {
        if (!containsRegex(regex, list)) {
            System.err.println("Expected :" + regex);
            System.err.println("Actual   :" + list);
            fail("Regex '" + regex + "' not found in list");
        }
    }

    /**
     * Reads everything the engine writes until it has executed all commands sent so far,
     * and returns this as a list of strings. The list is empty if the engine wrote nothing.
     * <p>
     * The engine executes its commands in order, so this method sends a ping command, and
     * reads until the engine answers it. A pause in the output does not end the reading.
     * This method fails the test if the engine is silent for too long without answering
     * the ping, or if the input read contains an exception.
     *
     * @param reader The reader to read engine output from.
     * @param commandSender Sends a command to the engine.
     * @return The lines read from the reader, except the answer to the ping command.
     */
    public static List<String> readAllInput(final BufferedReader reader,
                                            final Consumer<String> commandSender) throws Exception {
        final List<String> list = new ArrayList<>();

        commandSender.accept("ping " + PING_NUMBER);
        String line = readLine(reader, list);
        while (!line.equals("pong " + PING_NUMBER)) {
            list.add(line);
            line = readLine(reader, list);
        }

        // Fail if we discover an exception
        if (containsRegex("Exception", list)) {
            fail("Engine exception: " + list);
        }

        return list;
    }

    /**
     * Returns the next line from the given {@code reader}, or fails the test if there is none in time.
     */
    private static String readLine(final BufferedReader reader, final List<String> previousLines) throws IOException {
        // Awaitility waits before its first check, so do not use it when there is input already
        if (!reader.ready()) {
            try {
                await().atMost(10, SECONDS).until(reader::ready);
            } catch (ConditionTimeoutException e) {
                fail("No answer to ping from engine. Output so far: " + previousLines, e);
            }
        }
        return reader.readLine();
    }

    /**
     * Creates a temporary opening book file for testing. The file is deleted again when the VM exits.
     *
     * @return A reference to the created file.
     */
    public static File createBookFile() throws IOException {
        File bookFile = File.createTempFile("ronja_", ".csv");
        bookFile.deleteOnExit();

        try (PrintStream out = new PrintStream(bookFile, StandardCharsets.UTF_8)) {
            out.println(";e2e4/100;King's Pawn Opening");
            out.println("e2e4;e7e5/50;King's Pawn Game");
            out.println("e2e4 e7e5;g1f3/100;");
            out.println("e2e4;e7e6/50;French Defense");
            out.println("e2e4 e7e6;d2d4/100;");
        }

        return bookFile;
    }

    public static void assertFindMoveAtDepth(final int expectedMove, final String fen, final int depth) throws Exception {
        final var position = parse(fen);
        final var finder = setupFinder(fen);
        final var actualMove = finder.findBestMove(depth);
        final var message = String.format(
                "Expected %s, got %s",
                SanParser.format(position, expectedMove),
                SanParser.format(position, actualMove)
        );
        assertEquals(expectedMove, actualMove, message);
    }

    public static AlphaBetaFinder setupFinder(final String fen) throws ParseException {
        final var game = new Game(OpeningBook.DEFAULT);
        game.setPosition(parse(fen));
        return new AlphaBetaFinder(game);
    }

    /**
     * Returns a finder for the position {@code fen} that reads the time from {@code clock}.
     */
    public static AlphaBetaFinder setupFinder(final String fen, final LongSupplier clock) throws ParseException {
        final var game = new Game(OpeningBook.DEFAULT);
        game.setPosition(parse(fen));
        return new AlphaBetaFinder(game, clock, new FullMoveGenerator(), new MaterialEvaluator(), new ChessRules());
    }

    /**
     * Returns a finder for the position {@code fen} that uses the given generator, evaluator and rules.
     */
    public static AlphaBetaFinder setupFinder(final String fen,
                                              final MoveGenerator generator,
                                              final Evaluator evaluator,
                                              final Rules rules) throws ParseException {
        final var game = new Game(OpeningBook.DEFAULT);
        game.setPosition(parse(fen));
        return new AlphaBetaFinder(game, System::currentTimeMillis, generator, evaluator, rules);
    }

    /**
     * Returns a new position, which is {@code position} after making the given move. The given position remains unchanged.
     */
    public static Position makeMoveFromPosition(final Position position, final int move) {
        final var result = Position.empty();
        result.makeMoveFromPosition(position, move);
        return result;
    }

    /**
     * Returns a copy of {@code position} with the given piece on the given square. The given position remains
     * unchanged. The attack bitboards of the copy are not updated.
     */
    public static Position withPiece(final Position position, final long square, final int piece, final Color color) {
        final var result = position.copy();
        result.setPieceAndColor(square, piece, color);
        return result;
    }

    /**
     * Returns the largest time budget that lets findBestMoveWithinTime finish {@code depth},
     * but not start the next depth, when the clock advances 1 ms on each read.
     * <p>
     * The finder reads the clock once when it starts. For each depth, it reads the clock four
     * times: at the start of the depth, at the start of the root move loop, at the end of the
     * depth, and to compute the time used so far. From depth 2, it also reads the clock once
     * per root move, to check the time. After each depth, it starts the next depth only if
     * three times the time of the last depth is less than the time left.
     */
    public static long budgetForDepth(final int rootMoves, final int depth) {
        long usedTime = 4;
        long depthTime = 2;
        for (int d = 2; d <= depth; d++) {
            usedTime += 4 + rootMoves;
            depthTime = 2 + rootMoves;
        }
        return usedTime + 3 * depthTime;
    }
}
