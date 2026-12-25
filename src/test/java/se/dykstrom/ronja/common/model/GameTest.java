/*
 * Copyright (C) 2017 Johan Dykstrom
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

package se.dykstrom.ronja.common.model;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.parser.MoveParser;
import se.dykstrom.ronja.engine.time.TimeControl;
import se.dykstrom.ronja.engine.time.TimeData;
import se.dykstrom.ronja.test.AbstractTestCase;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.engine.time.TimeControlType.*;

/**
 * This class is for testing class {@code Game} using JUnit.
 *
 * @author Johan Dykstrom
 * @see Game
 */
public class GameTest extends AbstractTestCase {

    private static final TimeControl TC_40_5_0 = new TimeControl(40, 5 * 60 * 1000, 0, CLASSIC);
    private static final TimeControl TC_0_30_5 = new TimeControl(0, 30 * 60 * 1000, 5 * 1000, INCREMENTAL);
    private static final TimeControl TC_0_0_30 = new TimeControl(0, 0, 30 * 1000, SECONDS_PER_MOVE);

    private static final long FIVE_MINUTES = 5 * 60 * 1000;
    private static final long TEN_MINUTES = 10 * 60 * 1000;
    private static final long THIRTY_MINUTES = 30 * 60 * 1000;
    private static final long FIVE_SECONDS = 5 * 1000;
    private static final long THIRTY_SECONDS = 30 * 1000;

    private final Game game = new Game(OpeningBook.DEFAULT);

    @Test
    public void testUpdateTimeDataAfterMoveClassic() {
        int usedTime = 1000;

        game.setTimeControl(TC_40_5_0);
        game.setTimeData(TimeData.from(TC_40_5_0));

        game.updateTimeDataAfterMove(usedTime);

        assertEquals(39, game.getTimeData().numberOfMoves());
        assertEquals(FIVE_MINUTES - usedTime, game.getTimeData().remainingTime());
    }

    @Test
    public void testUpdateTimeDataAfterMoveClassicPassedTimeControl() {
        int usedTime = 1000;

        game.setTimeControl(TC_40_5_0);
        game.setTimeData(TimeData.from(TC_40_5_0).withNumberOfMoves(1));

        game.updateTimeDataAfterMove(usedTime);

        // Expect that there are now 40 new moves to make
        assertEquals(40, game.getTimeData().numberOfMoves());
        // Expect to have the original 5 minutes, plus 5 new minutes minus used time
        assertEquals(TEN_MINUTES - usedTime, game.getTimeData().remainingTime());
    }

    @Test
    public void testUpdateTimeDataAfterMoveIncremental() {
        int usedTime = 1000;

        game.setTimeControl(TC_0_30_5);
        game.setTimeData(TimeData.from(TC_0_30_5));

        game.updateTimeDataAfterMove(usedTime);

        assertEquals(0, game.getTimeData().numberOfMoves());
        assertEquals(THIRTY_MINUTES + FIVE_SECONDS - usedTime, game.getTimeData().remainingTime());
    }

    @Test
    public void testUpdateTimeDataAfterMoveSecondsPerMove() {
        int usedTime = 1000;

        game.setTimeControl(TC_0_0_30);
        game.setTimeData(TimeData.from(TC_0_0_30));

        game.updateTimeDataAfterMove(usedTime);

        assertEquals(0, game.getTimeData().numberOfMoves());
        assertEquals(THIRTY_SECONDS, game.getTimeData().remainingTime());
    }

    /**
     * Tests that a game can be longer than the initial history capacity, and that every move can be unmade again.
     */
    @Test
    public void testLongGame() throws Exception {
        String[] shuffle = {"g1f3", "g8f6", "f3g1", "f6g8"};
        int plies = 1200;

        for (int i = 0; i < plies; i++) {
            game.makeMove(MoveParser.parse(shuffle[i % shuffle.length], game.getPosition()));
        }
        assertEquals(plies, game.getMoves().length);
        assertEquals(plies + 1, game.getPositionCount());
        assertTrue(game.getPosition().equalTo(Position.start()));

        for (int i = 0; i < plies; i++) {
            game.unmakeMove();
        }
        assertEquals(0, game.getMoves().length);
        assertEquals(1, game.getPositionCount());
        assertEquals(Position.start(), game.getPosition());
    }

    /**
     * Tests that the game keeps its own copy of the position it is given.
     */
    @Test
    public void testSetPositionCopiesPosition() throws Exception {
        Position position = Position.start();
        game.setPosition(position);

        game.makeMove(MoveParser.parse("e2e4", game.getPosition()));
        assertEquals(Position.start(), position);

        position.makeMove(MoveParser.parse("d2d4", position));
        assertEquals(Position.start(), game.getStartPosition());
    }

    /**
     * Tests that a position does not change while moves are made and unmade after it, and that
     * nothing remains of an unmade move when another move is made instead.
     */
    @Test
    public void testMakeOtherMoveAfterUnmake() throws Exception {
        game.makeMove(MoveParser.parse("e2e4", game.getPosition()));
        Position afterE4 = game.getPosition();

        game.makeMove(MoveParser.parse("d7d5", afterE4));
        game.unmakeMove();
        game.makeMove(MoveParser.parse("e7e5", afterE4));

        assertEquals(Position.of(new String[]{"e2e4"}), afterE4);
        assertEquals(Position.of(new String[]{"e2e4", "e7e5"}), game.getPosition());
        assertEquals(Position.start(), game.getStartPosition());
    }

    /**
     * Tests that setting a move history longer than the initial capacity keeps every move.
     */
    @Test
    public void testSetLongMoveHistory() throws Exception {
        int[] moves = new int[1200];
        Arrays.fill(moves, MoveParser.parse("e2e4", Position.start()));

        game.setMoves(moves);

        assertArrayEquals(moves, game.getMoves());
    }

    /**
     * Tests that unmaking a move in the start position throws, and leaves the game unchanged.
     */
    @Test
    public void testUnmakeMoveAtStart() {
        assertThrows(IllegalStateException.class, game::unmakeMove);

        assertEquals(0, game.getMoves().length);
        assertEquals(1, game.getPositionCount());
        assertEquals(Position.start(), game.getPosition());
    }

    /**
     * Tests that unmaking a move after all moves have been unmade throws.
     */
    @Test
    public void testUnmakeMoveAfterUnmakingAll() throws Exception {
        game.makeMove(MoveParser.parse("e2e4", game.getPosition()));
        game.unmakeMove();

        assertThrows(IllegalStateException.class, game::unmakeMove);
        assertEquals(Position.start(), game.getPosition());
    }
}
