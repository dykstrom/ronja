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

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import se.dykstrom.ronja.common.book.BookKey;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.common.parser.MoveParser;
import se.dykstrom.ronja.engine.time.TimeControl;
import se.dykstrom.ronja.engine.time.TimeData;
import se.dykstrom.ronja.test.AbstractTestCase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.engine.time.TimeControlType.*;

/**
 * This class is for testing class {@code Engine} using JUnit.
 *
 * @author Johan Dykstrom
 * @see Engine
 */
public class EngineTest extends AbstractTestCase {

    private static final TimeControl TC_40_5_0 = new TimeControl(40, 5 * 60 * 1000, 0, CLASSIC);
    private static final TimeControl TC_0_30_5 = new TimeControl(0, 30 * 60 * 1000, 5 * 1000, INCREMENTAL);
    private static final TimeControl TC_0_0_30 = new TimeControl(0, 0, 30 * 1000, SECONDS_PER_MOVE);

    private static final long FIVE_MINUTES = 5 * 60 * 1000;
    private static final long TEN_MINUTES = 10 * 60 * 1000;
    private static final long THIRTY_MINUTES = 30 * 60 * 1000;
    private static final long FIVE_SECONDS = 5 * 1000;
    private static final long THIRTY_SECONDS = 30 * 1000;

    private final OpeningBook book = new OpeningBook(Map.of(BookKey.of(Position.start()), List.of()));

    private final Engine engine = new Engine(book);

    @Test
    public void newEngineShouldHaveDefaultValues() {
        assertNewGame();
        assertTrue(engine.isOwnBook());
    }

    @Test
    public void newGameShouldReplaceGame() throws Exception {
        final var oldGame = engine.getGame();
        oldGame.setPosition(FenParser.parse(FEN_CHECKMATE_1_2));
        oldGame.makeMove(MoveParser.parse("a1c1", oldGame.getPosition()));
        oldGame.setResult("0-1 {Black mates}");
        final var oldPosition = oldGame.getPosition().copy();

        engine.newGame();

        assertNotSame(oldGame, engine.getGame());
        assertNewGame();
        // The old game is unchanged
        assertEquals(oldPosition, oldGame.getPosition());
        assertEquals(1, oldGame.getMoves().length);
        assertEquals("0-1 {Black mates}", oldGame.getResult());
    }

    @Test
    public void newGameShouldSetDefaultValues() {
        engine.setForceMode(true);
        engine.setEngineColor(Color.WHITE);
        engine.setOpponent("GNU Chess");
        engine.setTimeControl(TC_0_30_5);
        engine.setTimeData(TimeData.from(TC_0_30_5));

        engine.newGame();

        assertNewGame();
    }

    @Test
    public void newGameShouldKeepBookAndOwnBook() {
        engine.setOwnBook(false);

        engine.newGame();

        assertSame(book, engine.getBook());
        assertFalse(engine.isOwnBook());
    }

    @Test
    public void testUpdateTimeDataAfterMoveClassic() {
        int usedTime = 1000;

        engine.setTimeControl(TC_40_5_0);
        engine.setTimeData(TimeData.from(TC_40_5_0));

        engine.updateTimeDataAfterMove(usedTime);

        assertEquals(39, engine.getTimeData().numberOfMoves());
        assertEquals(FIVE_MINUTES - usedTime, engine.getTimeData().remainingTime());
    }

    @Test
    public void testUpdateTimeDataAfterMoveClassicPassedTimeControl() {
        int usedTime = 1000;

        engine.setTimeControl(TC_40_5_0);
        engine.setTimeData(TimeData.from(TC_40_5_0).withNumberOfMoves(1));

        engine.updateTimeDataAfterMove(usedTime);

        // Expect that there are now 40 new moves to make
        assertEquals(40, engine.getTimeData().numberOfMoves());
        // Expect to have the original 5 minutes, plus 5 new minutes minus used time
        assertEquals(TEN_MINUTES - usedTime, engine.getTimeData().remainingTime());
    }

    @Test
    public void testUpdateTimeDataAfterMoveIncremental() {
        int usedTime = 1000;

        engine.setTimeControl(TC_0_30_5);
        engine.setTimeData(TimeData.from(TC_0_30_5));

        engine.updateTimeDataAfterMove(usedTime);

        assertEquals(0, engine.getTimeData().numberOfMoves());
        assertEquals(THIRTY_MINUTES + FIVE_SECONDS - usedTime, engine.getTimeData().remainingTime());
    }

    @Test
    public void testUpdateTimeDataAfterMoveSecondsPerMove() {
        int usedTime = 1000;

        engine.setTimeControl(TC_0_0_30);
        engine.setTimeData(TimeData.from(TC_0_0_30));

        engine.updateTimeDataAfterMove(usedTime);

        assertEquals(0, engine.getTimeData().numberOfMoves());
        assertEquals(THIRTY_SECONDS, engine.getTimeData().remainingTime());
    }

    /**
     * Asserts that the engine and its game have the values they must have when a new game starts.
     */
    private void assertNewGame() {
        final var timeControl = new TimeControl(40, 2 * 60 * 1000, 0, CLASSIC);
        assertFalse(engine.getForceMode());
        assertEquals(Color.BLACK, engine.getEngineColor());
        assertNull(engine.getOpponent());
        assertEquals(timeControl, engine.getTimeControl());
        assertEquals(TimeData.from(timeControl), engine.getTimeData());
        assertEquals(Position.start(), engine.getGame().getPosition());
        assertEquals(Position.start(), engine.getGame().getStartPosition());
        assertEquals(0, engine.getGame().getMoves().length);
        assertEquals("*", engine.getGame().getResult());
    }
}
