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

import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Game;
import se.dykstrom.ronja.engine.time.TimeControl;
import se.dykstrom.ronja.engine.time.TimeData;

import static java.util.Objects.requireNonNull;
import static se.dykstrom.ronja.engine.time.TimeControlType.CLASSIC;
import static se.dykstrom.ronja.engine.time.TimeControlType.SECONDS_PER_MOVE;

/**
 * This class holds the state of the engine: its opening book and settings, the current game, and
 * how the engine takes part in that game. The engine creates a new {@link Game} for each game.
 *
 * @author Johan Dykstrom
 */
public final class Engine {

    /** Default time control is 40 moves in 2 minutes. */
    private static final TimeControl TWO_MINUTES = new TimeControl(40, 2 * 60 * 1000L, 0, CLASSIC);

    // Kept for the whole session:

    /** The engine's own opening book. */
    private final OpeningBook book;

    /** True if the engine plays moves from its own opening book. The GUI sets this with the option OwnBook. */
    private boolean ownBook = true;

    // Set to default values when a new game starts:

    /** The current game. */
    private Game game;

    /** True if force mode is on. */
    private boolean force;

    /** The color the engine plays, or {@code null} if neither color. */
    private Color engineColor;

    /** The name of the opponent as set by the "name" command, or {@code null} if not set. */
    private String opponent;

    /** Time control set by XBoard. */
    private TimeControl timeControl;

    /** Remaining time and moves for the engine. */
    private TimeData timeData;

    // ------------------------------------------------------------------------

    /**
     * Creates a new engine that uses the given opening book, and starts a new game.
     */
    public Engine(OpeningBook book) {
        this.book = requireNonNull(book);
        newGame();
    }

    /**
     * Starts a new game with the engine as black. This replaces the current game with a new object,
     * so call {@link #getGame()} again afterwards. The opening book and the OwnBook setting are kept.
     */
    public void newGame() {
        game = new Game();
        force = false;
        engineColor = Color.BLACK;
        opponent = null;
        timeControl = TWO_MINUTES;
        timeData = TimeData.from(TWO_MINUTES);
    }

    /**
     * Returns the current game. Do not store the returned game, because {@link #newGame()} replaces it.
     */
    public Game getGame() {
        return game;
    }

    /**
     * Returns the engine's own opening book.
     */
    public OpeningBook getBook() {
        return book;
    }

    /**
     * Sets whether the engine plays moves from its own opening book.
     */
    public void setOwnBook(boolean ownBook) {
        this.ownBook = ownBook;
    }

    /**
     * Returns true if the engine plays moves from its own opening book.
     */
    public boolean isOwnBook() {
        return ownBook;
    }

    /**
     * Turns force mode on or off.
     */
    public void setForceMode(boolean force) {
        this.force = force;
    }

    /**
     * Returns true if force mode is on.
     */
    public boolean getForceMode() {
        return force;
    }

    /**
     * Sets the color the engine plays, may be {@code null}.
     */
    public void setEngineColor(Color engineColor) {
        this.engineColor = engineColor;
    }

    /**
     * Returns the color the engine plays, or {@code null} if the engine plays neither color.
     * Force mode does not change this color.
     */
    public Color getEngineColor() {
        return engineColor;
    }

    /**
     * Sets the name of the opponent.
     */
    public void setOpponent(String opponent) {
        this.opponent = opponent;
    }

    /**
     * Returns the name of the opponent, or {@code null} if not set.
     */
    public String getOpponent() {
        return opponent;
    }

    /**
     * Sets the time control. This method does not set the time data to match the time control.
     * This must be done by invoking method {@link #setTimeData(TimeData)}.
     */
    public void setTimeControl(TimeControl timeControl) {
        this.timeControl = timeControl;
    }

    /**
     * Returns the time control.
     */
    public TimeControl getTimeControl() {
        return timeControl;
    }

    /**
     * Sets the time data.
     */
    public void setTimeData(TimeData timeData) {
        this.timeData = timeData;
    }

    /**
     * Returns the time data.
     */
    public TimeData getTimeData() {
        return timeData;
    }

    /**
     * Updates the time data after a move, taking into account the {@code usedTime},
     * and the type of the time control.
     *
     * @param usedTime The time used for this move in milliseconds.
     */
    public void updateTimeDataAfterMove(final long usedTime) {
        final TimeControl timeControl = getTimeControl();
        if (timeControl.type() == SECONDS_PER_MOVE) {
            setTimeData(TimeData.from(timeControl));
        } else if (timeControl.type() == CLASSIC) {
            final TimeData timeData = getTimeData();
            long remainingTime = Math.max(timeData.remainingTime() - usedTime, 0);
            long numberOfMoves = timeData.numberOfMoves() - 1;
            // If we have reached the time control, reset number of moves and add time
            if (numberOfMoves == 0) {
                numberOfMoves = timeControl.numberOfMoves();
                remainingTime += timeControl.baseTime();
            }
            setTimeData(timeData.withRemainingTime(remainingTime).withNumberOfMoves(numberOfMoves));
        } else { // INCREMENTAL
            final TimeData timeData = getTimeData();
            final long remainingTime = Math.max(timeData.remainingTime() - usedTime + timeControl.increment(), 0);
            setTimeData(timeData.withRemainingTime(remainingTime));
        }
    }
}
