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

package se.dykstrom.ronja.engine.ui.command;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import se.dykstrom.ronja.common.book.BookMove;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.*;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.engine.time.TimeControl;
import se.dykstrom.ronja.engine.time.TimeData;
import se.dykstrom.ronja.engine.utils.AppConfig;
import se.dykstrom.ronja.test.AbstractTestCase;
import se.dykstrom.ronja.test.ListResponse;

import static java.util.concurrent.TimeUnit.MINUTES;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static se.dykstrom.ronja.common.model.Piece.PAWN;
import static se.dykstrom.ronja.common.model.Square.A2_IDX;
import static se.dykstrom.ronja.common.model.Square.A4_IDX;
import static se.dykstrom.ronja.common.model.Square.H5_IDX;
import static se.dykstrom.ronja.common.model.Square.H7_IDX;
import static se.dykstrom.ronja.engine.time.TimeControlType.*;
import static se.dykstrom.ronja.test.TestUtils.assertContainsRegex;

/**
 * This class is for testing interface {@code Command} and its implementations using JUnit.
 *
 * @author Johan Dykstrom
 * @see Command
 */
public class CommandTest extends AbstractTestCase {

    private static final long MINUTES_5 = MINUTES.toMillis(5);
    private static final long SECONDS_30 = SECONDS.toMillis(30);
    private static final long SECONDS_10 = SECONDS.toMillis(10);
    private static final long SECONDS_1_TENTH = 100;

    private static final TimeControl TC_40_5_00 = new TimeControl(40, MINUTES_5, 0, CLASSIC);
    private static final TimeControl TC_0_5_30 = new TimeControl(0, MINUTES_5, SECONDS_30, INCREMENTAL);
    private static final TimeControl TC_0_0_10 = new TimeControl(0, 0, SECONDS_10, SECONDS_PER_MOVE);
    private static final TimeControl TC_0_0_0_100 = new TimeControl(0, 0, SECONDS_1_TENTH, SECONDS_PER_MOVE);

    private static final TimeData TD_40_5_00 = TimeData.from(TC_40_5_00);
    private static final TimeData TD_0_5_30 = TimeData.from(TC_0_5_30);
    private static final TimeData TD_0_0_10 = TimeData.from(TC_0_0_10);
    private static final TimeData TD_0_0_0_100 = TimeData.from(TC_0_0_0_100);

    private final Game game = new Game(OpeningBook.DEFAULT);

    @BeforeEach
    public void setUp() {
        AppConfig.setGameLogFilename(null);
        game.setTimeControl(TC_0_0_0_100);
        game.setTimeData(TD_0_0_0_100);
    }

    // ------------------------------------------------------------------------

    @Test
    public void testBkCommand() {
        ListResponse response = new ListResponse();
        Command command = new BkCommand(null, response, game);
        command.execute();
        assertTrue(response.getList().size() > 1);
        assertContainsRegex("Book moves:", response.getList());
    }

    @Test
    public void testBkCommand_NoMoves() {
        game.makeMove(Move.create(PAWN, A2_IDX, A4_IDX));
        ListResponse response = new ListResponse();
        Command command = new BkCommand(null, response, game);
        command.execute();
        assertTrue(response.getList().size() > 1);
        assertContainsRegex("No book moves", response.getList());
    }

    @Test
    public void testHintCommand() {
        ListResponse response = new ListResponse();
        Command command = new HintCommand(null, response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Hint:", response.getList());
    }

    @Test
    public void testHintCommand_OwnBookOff() throws Exception {
        final var bookGame = createGameWithQuietBookMoveInMateInOne();
        bookGame.setOwnBook(false);
        ListResponse response = new ListResponse();
        Command command = new HintCommand(null, response, bookGame);
        command.execute();
        assertEquals(List.of("Hint: Rxc1#"), response.getList());
    }

    @Test
    public void testHintCommand_OwnBookOn() throws Exception {
        final var bookGame = createGameWithQuietBookMoveInMateInOne();
        ListResponse response = new ListResponse();
        Command command = new HintCommand(null, response, bookGame);
        command.execute();
        assertEquals(List.of("Hint: h5"), response.getList());
    }

    @Test
    public void testForceCommand() {
        Command command = new ForceCommand(null, new ListResponse(), game);
        command.execute();
        assertTrue(game.getForceMode());
    }

    @Test
    public void testNewCommand() {
        Command command = new NewCommand(null, new ListResponse(), game);
        command.execute();
        assertFalse(game.getForceMode());
        assertEquals(Color.BLACK, game.getEngineColor());
        assertEquals(Position.start(), game.getPosition());
        assertEquals("*", game.getResult());
        assertNotNull(game.getStartTime());
        assertEquals(TimeData.from(game.getTimeControl()), game.getTimeData());
    }

    @Test
    public void testNewCommand_KeepsOwnBook() {
        game.setOwnBook(false);
        Command command = new NewCommand(null, new ListResponse(), game);
        command.execute();
        assertFalse(game.isOwnBook());
    }

    @Test
    public void testOptionCommand_OwnBook() throws Exception {
        assertTrue(game.isOwnBook());
        ListResponse response = new ListResponse();
        new OptionCommand("OwnBook=0", response, game).execute();
        assertFalse(game.isOwnBook());
        new OptionCommand("OwnBook=1", response, game).execute();
        assertTrue(game.isOwnBook());
        new OptionCommand("OwnBook=false", response, game).execute();
        assertFalse(game.isOwnBook());
        new OptionCommand("OwnBook=true", response, game).execute();
        assertTrue(game.isOwnBook());
        new OptionCommand("OwnBook = FALSE", response, game).execute();
        assertFalse(game.isOwnBook());
        assertTrue(response.getList().isEmpty());
    }

    @Test
    public void testOptionCommand_InvalidArguments() {
        final var response = new ListResponse();
        assertThrows(InvalidCommandException.class, () -> new OptionCommand(null, response, game));
        assertThrows(InvalidCommandException.class, () -> new OptionCommand("OwnBook", response, game));
        assertThrows(InvalidCommandException.class, () -> new OptionCommand("OwnBook=", response, game));
        assertThrows(InvalidCommandException.class, () -> new OptionCommand("OwnBook=2", response, game));
        assertThrows(InvalidCommandException.class, () -> new OptionCommand("Ponder=1", response, game));
        assertTrue(game.isOwnBook());
    }

    @Test
    public void testProtoverCommand_DeclaresOwnBook() throws Exception {
        ListResponse response = new ListResponse();
        new ProtoverCommand("2", response, game).execute();
        assertContainsRegex("^feature option=\"OwnBook -check 1\"$", response.getList());

        game.setOwnBook(false);
        response = new ListResponse();
        new ProtoverCommand("2", response, game).execute();
        assertContainsRegex("^feature option=\"OwnBook -check 0\"$", response.getList());
    }

    @Test
    public void testNameCommand() throws Exception {
        String name = "GNU Chess";
        Command command = new NameCommand(name, new ListResponse(), game);
        command.execute();
        assertEquals(name, game.getOpponent());
    }

    @Test
    public void testNameCommand_NoArgument() {
        assertThrows(InvalidCommandException.class, () -> new NameCommand(null, new ListResponse(), game).execute());
    }

    @Test
    public void testLevelCommand_ConventionalClock() throws Exception {
        Command command = new LevelCommand("40 5 0", new ListResponse(), game);
        command.execute();
        assertEquals(TD_40_5_00, game.getTimeData());
    }

    @Test
    public void testLevelCommand_IncrementalClock() throws Exception {
        Command command = new LevelCommand("0 5 30", new ListResponse(), game);
        command.execute();
        assertEquals(TD_0_5_30, game.getTimeData());
    }

    @Test
    public void testLevelCommand_NoArguments() {
        assertThrows(InvalidCommandException.class, () -> new LevelCommand(null, new ListResponse(), game).execute());
    }

    @Test
    public void testLevelCommand_InvalidArguments() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new LevelCommand("foo", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Error \\(invalid number of arguments: 1\\): level foo", response.getList());
    }

    @Test
    public void testStCommand() throws Exception {
        Command command = new StCommand("10", new ListResponse(), game);
        command.execute();
        assertEquals(TD_0_0_10, game.getTimeData());
    }

    @Test
    public void testStCommand_NoArguments() {
        assertThrows(InvalidCommandException.class, () -> new StCommand(null, new ListResponse(), game).execute());
    }

    @Test
    public void testStCommand_InvalidArguments() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new StCommand("foo", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Error \\(invalid time\\): st foo", response.getList());
    }

    @Test
    public void timeCommandShouldSetClock() throws Exception {
        Command command = new TimeCommand("1500", new ListResponse(), game);
        command.execute();
        assertEquals(15_000, game.getTimeData().remainingTime());
    }

    @Test
    public void testOtimCommand() throws Exception {
        final var response = new ListResponse();
        Command command = new OtimCommand("100", response, game);
        command.execute();
        assertTrue(response.getList().isEmpty());
    }

    @Test
    public void testGoCommand() {
        game.setTimeControl(TC_40_5_00);
        game.setTimeData(TD_40_5_00);
        ListResponse response = new ListResponse();
        Command command = new GoCommand(null, response, game);
        TimeData timeDataBefore = game.getTimeData();
        command.execute();
        TimeData timeDataAfter = game.getTimeData();
        assertFalse(game.getForceMode());
        assertEquals(game.getPosition().getActiveColor().flip(), game.getEngineColor());
        assertEquals(1, response.getList().size());
        assertContainsRegex("move (e2e4|d2d4)", response.getList());
        // The remaining time has decreased by some amount, and the number of moves left has decreased by one
        assertTrue(timeDataAfter.remainingTime() <= timeDataBefore.remainingTime());
        assertEquals(timeDataAfter.numberOfMoves(), timeDataBefore.numberOfMoves() - 1);
    }

    @Test
    public void testGoCommand_ResultingInCheckmate() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_2));
        ListResponse response = new ListResponse();
        Command command = new GoCommand(null, response, game);
        command.execute();
        assertEquals(2, response.getList().size());
        assertTrue(response.getList().containsAll(List.of("move a1c1", "0-1 {Black mates}")));
    }

    @Test
    public void testGoCommand_OwnBookOn() throws Exception {
        final var bookGame = createGameWithQuietBookMoveInMateInOne();
        ListResponse response = new ListResponse();
        new GoCommand(null, response, bookGame).execute();
        assertEquals(List.of("move h7h5"), response.getList());
    }

    @Test
    public void testGoCommand_OwnBookOff() throws Exception {
        final var bookGame = createGameWithQuietBookMoveInMateInOne();
        bookGame.setOwnBook(false);
        ListResponse response = new ListResponse();
        new GoCommand(null, response, bookGame).execute();
        assertEquals(List.of("move a1c1", "0-1 {Black mates}"), response.getList());
    }

    @Test
    public void testGoCommand_WhenInCheckmate() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_3));
        ListResponse response = new ListResponse();
        Command command = new GoCommand(null, response, game);
        command.execute();
        assertEquals(List.of("Error (checkmate): go"), response.getList());
    }

    @Test
    public void testGoCommand_ResultingInDraw() throws Exception {
        game.setPosition(FenParser.parse(FEN_DRAW_1_1));
        ListResponse response = new ListResponse();
        Command command = new GoCommand(null, response, game);
        command.execute();
        assertEquals(2, response.getList().size());
        assertEquals("move f3h1", response.getList().get(0));
        assertEquals("1/2-1/2 {Stalemate}", response.getList().get(1));
    }

    @Test
    public void testGoCommand_WhenInDraw() throws Exception {
        game.setPosition(FenParser.parse(FEN_DRAW_1_2));
        ListResponse response = new ListResponse();
        Command command = new GoCommand(null, response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertEquals("Error (draw): go", response.getList().get(0));
    }

    @Test
    public void testPlayOtherCommand() {
        ListResponse response = new ListResponse();
        Command command = new PlayOtherCommand(null, response, game);
        command.execute();
        assertFalse(game.getForceMode());
        assertEquals(game.getPosition().getActiveColor().flip(), game.getEngineColor());
        assertEquals(0, response.getList().size());
    }

    @Test
    public void testPlayOtherCommand_WhenInDraw() throws Exception {
        game.setPosition(FenParser.parse(FEN_DRAW_1_2));
        ListResponse response = new ListResponse();
        Command command = new PlayOtherCommand(null, response, game);
        command.execute();
        assertEquals(List.of("Error (draw): playother"), response.getList());
    }

    @Test
    public void testPlayOtherCommand_WhenInCheckmate() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_3));
        ListResponse response = new ListResponse();
        Command command = new PlayOtherCommand(null, response, game);
        command.execute();
        assertEquals(List.of("Error (checkmate): playother"), response.getList());
    }

    @Test
    public void testPingCommand() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new PingCommand("1", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertEquals("pong 1", response.getList().get(0));
    }

    @Test
    public void testPingCommand_NoArgument() {
        assertThrows(InvalidCommandException.class, () -> new PingCommand(null, new ListResponse(), game).execute());
    }

    @Test
    public void testResultCommand() throws Exception {
        String result = "1-0 {White mates}";
        ListResponse response = new ListResponse();
        Command command = new ResultCommand(result, response, game);
        command.execute();
        assertEquals(0, response.getList().size());
        assertEquals(result, game.getResult());
    }

    @Test
    public void testResultCommand_NoFile() throws Exception {
        String result = "1-0 {White mates}";
        ListResponse response = new ListResponse();
        Command command = new ResultCommand(result, response, game);
        command.execute();
        assertEquals(0, response.getList().size());
        assertEquals(result, game.getResult());
        assertNull(AppConfig.getGameLogFilename()); // How can we assert that no file has been written?
    }

    @Test
    public void testResultCommand_NoArgument() {
        assertThrows(InvalidCommandException.class, () -> new ResultCommand(null, new ListResponse(), game).execute());
    }

    @Test
    public void testSetBoardCommand() throws Exception {
        game.setForceMode(true);
        ListResponse response = new ListResponse();
        Command command = new SetBoardCommand(FEN_MIDDLE_GAME_0, response, game);
        command.execute();
        assertEquals(0, response.getList().size());
        assertEquals(FenParser.parse(FEN_MIDDLE_GAME_0), game.getPosition());
        assertEquals(FenParser.parse(FEN_MIDDLE_GAME_0), game.getStartPosition());
    }

    @Test
    public void testSetBoardCommand_ParseException() throws Exception {
        game.setForceMode(true);
        ListResponse response = new ListResponse();
        Command command = new SetBoardCommand("foo", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal position", response.getList());
        assertEquals(Position.start(), game.getPosition()); // Position has not changed
        assertEquals(Position.start(), game.getStartPosition());
    }

    @Test
    public void testSetBoardCommand_IllegalPosition() throws Exception {
        game.setForceMode(true);
        ListResponse response = new ListResponse();
        Command command = new SetBoardCommand(FEN_ILLEGAL_0, response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal position", response.getList());
        assertEquals(Position.start(), game.getPosition()); // Position has not changed
        assertEquals(Position.start(), game.getStartPosition());
    }

    @Test
    public void testSetBoardCommand_NotInForceMode() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new SetBoardCommand(FEN_MIDDLE_GAME_0, response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Not in force mode", response.getList());
        assertEquals(Position.start(), game.getPosition()); // Position has not changed
        assertEquals(Position.start(), game.getStartPosition());
    }

    @Test
    public void testMovesCommand() throws Exception {
        game.setForceMode(true);
        ListResponse response = new ListResponse();
        new UserMoveCommand("e2e4", response, game).execute();
        new UserMoveCommand("d7d5", response, game).execute();
        new UserMoveCommand("e4d5", response, game).execute();
        new UserMoveCommand("d8d5", response, game).execute();
        new UserMoveCommand("b1c3", response, game).execute();
        new MovesCommand(null, response, game).execute();
        assertContainsRegex("1[.]\\s+e4\\s+d5$", response.getList());
        assertContainsRegex("2[.]\\s+exd5\\s+Qxd5$", response.getList());
        assertContainsRegex("3[.]\\s+Nc3\\s+$", response.getList());
    }

    @Test
    public void testMovesCommand_BlackStarts() throws Exception {
        game.setForceMode(true);
        game.setEngineColor(Color.WHITE);
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_2));
        ListResponse response = new ListResponse();
        new UserMoveCommand("a1c1", response, game).execute();
        new MovesCommand(null, response, game).execute();
        assertContainsRegex("18[.]\\s+Rxc1#$", response.getList());
    }

    @Test
    public void testUserMoveCommand_AsWhite() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("e2e4", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("move e7(e5|e6)", response.getList());
        Position position = game.getPosition();
        assertTrue(position.equals(FenParser.parse(FEN_E4_E5)) || position.equals(FenParser.parse(FEN_E4_E6)));
    }

    @Test
    public void testUserMoveCommand_AsBlack() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_0));
        game.setEngineColor(Color.WHITE);
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("a8a1", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertEquals("move f4c1", response.getList().get(0)); // The only move to get out of check
        assertEquals(FenParser.parse(FEN_CHECKMATE_1_2), game.getPosition());
    }

    @Test
    public void testUserMoveCommand_WhenInCheckmate() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_3));
        game.setEngineColor(Color.BLACK);
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("g1h1", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertEquals("Error (checkmate): usermove", response.getList().get(0));
    }

    @Test
    public void testUserMoveCommand_ResultingInCheckmate_ForUser() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_2));
        game.setEngineColor(Color.WHITE);
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("a1c1", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertEquals("0-1 {Black mates}", response.getList().get(0));
    }

    @Test
    public void testUserMoveCommand_ResultingInCheckmate_ForEngine() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_2_7));
        game.setEngineColor(Color.WHITE);
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("e8g8", response, game);
        command.execute();
        assertEquals(2, response.getList().size());
        assertEquals("move h6f7", response.getList().get(0));
        assertEquals("1-0 {White mates}", response.getList().get(1));
    }

    @Test
    public void testUserMoveCommand_WhenInDraw() throws Exception {
        game.setPosition(FenParser.parse(FEN_ONE_BISHOP));
        game.setEngineColor(Color.BLACK);
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("e2e1", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertEquals("Error (draw): usermove", response.getList().get(0));
    }

    @Test
    public void testUserMoveCommand_ResultingInDraw_ForUser() throws Exception {
        game.setPosition(FenParser.parse(FEN_DRAW_1_1));
        game.setEngineColor(Color.BLACK);
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("f3h1", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertEquals("1/2-1/2 {Stalemate}", response.getList().get(0));
    }

    @Test
    public void testUserMoveCommand_ResultingInDraw_ForEngine() throws Exception {
        game.setPosition(FenParser.parse(FEN_DRAW_1_0));
        game.setEngineColor(Color.WHITE);
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("h4h1", response, game);
        command.execute();
        assertEquals(2, response.getList().size());
        assertEquals("move f3h1", response.getList().get(0));
        assertEquals("1/2-1/2 {Stalemate}", response.getList().get(1));
    }

    @Test
    public void testUserMoveCommand_ForceMode() throws Exception {
        game.setForceMode(true);
        game.setEngineColor(null);

        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("e2e4", response, game);
        command.execute();
        assertEquals(0, response.getList().size());
        assertEquals(FenParser.parse(FEN_E4), game.getPosition());

        response = new ListResponse();
        command = new UserMoveCommand("e7e5", response, game);
        command.execute();
        assertEquals(0, response.getList().size());
        assertEquals(FenParser.parse(FEN_E4_E5), game.getPosition());

        assertTrue(game.getForceMode());
        assertNull(game.getEngineColor());
    }

    @Test
    public void testUserMoveCommand_IllegalMove_SyntaxError() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("foo", response, game);
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal move \\(syntax error\\)", response.getList());
    }

    @Test
    public void testUserMoveCommand_IllegalMove_IllegalCheck() throws Exception {
        game.setPosition(FenParser.parse(FEN_CHECKMATE_1_1));
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("g1h1", response, game); // Still in check
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal move \\(in check after move\\)", response.getList());
    }

    @Test
    public void testUserMoveCommand_IllegalMove_NoPiece() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("e4e5", response, game); // No piece on this square
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal move", response.getList());
    }

    @Test
    public void testUserMoveCommand_IllegalMove_IllegalCapture() throws Exception {
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("g1e2", response, game); // Cannot capture your own piece
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal move", response.getList());
    }

    @Test
    public void testUserMoveCommand_IllegalMove_KsCastlingNok() throws Exception {
        game.setPosition(FenParser.parse(FEN_WKC_NOK_K));
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("e1g1", response, game); // Castling not available
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal move", response.getList());
    }

    @Test
    public void testUserMoveCommand_IllegalMove_QsCastlingNok() throws Exception {
        game.setPosition(FenParser.parse(FEN_WQC_NOK_K));
        ListResponse response = new ListResponse();
        Command command = new UserMoveCommand("e1c1", response, game); // Castling not available
        command.execute();
        assertEquals(1, response.getList().size());
        assertContainsRegex("Illegal move", response.getList());
    }

    @Test
    public void testUserMoveCommand_NoArgument() {
        assertThrows(InvalidCommandException.class, () -> new UserMoveCommand(null, new ListResponse(), game).execute());
    }

    /**
     * Returns a game in a position where black mates in one, with a book that suggests a quiet
     * pawn move instead. The move the engine plays shows whether it used the book.
     */
    private Game createGameWithQuietBookMoveInMateInOne() throws Exception {
        final var position = FenParser.parse(FEN_CHECKMATE_1_2);
        final var bookMove = new BookMove(Move.create(PAWN, H7_IDX, H5_IDX), 100);
        final var bookGame = new Game(new OpeningBook(Map.of(position, List.of(bookMove))));
        bookGame.setPosition(position);
        bookGame.setTimeControl(TC_0_0_0_100);
        bookGame.setTimeData(TD_0_0_0_100);
        return bookGame;
    }
}
