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

import java.util.logging.Logger;

import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.CanParser;
import se.dykstrom.ronja.common.parser.SanParser;
import se.dykstrom.ronja.engine.core.AlphaBetaFinder;
import se.dykstrom.ronja.engine.core.Engine;
import se.dykstrom.ronja.engine.time.TimeUtils;
import se.dykstrom.ronja.engine.ui.io.Response;
import se.dykstrom.ronja.engine.utils.PositionUtils;

/**
 * Abstract base class for all move related XBoard commands.
 *
 * @author Johan Dykstrom
 */
public abstract class AbstractMoveCommand extends AbstractCommand {

    private static final Logger TLOG = Logger.getLogger(AbstractMoveCommand.class.getName());

    AbstractMoveCommand(String args, Response response, Engine engine) {
        super(args, response, engine);
    }

    /**
     * Find and make the engine's move.
     */
    protected void move() {
        // If not in force mode, make a move
        if (!engine.getForceMode()) {
            final var game = engine.getGame();
            final long startTime = System.currentTimeMillis();

            final var position = game.getPosition();

            checkActiveColor();

            // Try to find a move in the opening book, if the GUI lets the engine use it
            final int bookMove = engine.isOwnBook() ? engine.getBook().findBestMove(position) : 0;

            // If no book move found, use Finder to find best move
            final int move;
            if (bookMove == 0) {
                final var availableTime = TimeUtils.calculateTimeForNextMove(engine.getTimeControl(), engine.getTimeData());
                final var finder = new AlphaBetaFinder(game);
                move = finder.findBestMoveWithinTime(availableTime);
                TLOG.fine(() -> "Engine move: " + formatForLogging(move, position));
            } else {
                move = bookMove;
                TLOG.fine(() -> "Engine move: " + formatForLogging(move, position) + " (book)");
            }

            // Make the move
            game.makeMove(move);

            // Reply to XBoard
            response.write("move " + CanParser.format(move));

            // Check game status after move (get new position)
            if (PositionUtils.isGameOver(game.getPosition(), game)) {
                notifyUserGameOverOk();
            }

            final long stopTime = System.currentTimeMillis();
            final long usedTime = stopTime - startTime;
            engine.updateTimeDataAfterMove(usedTime);
        }
    }

    /**
     * Checks that the active color matches the engine color.
     */
    private void checkActiveColor() {
        final var game = engine.getGame();
        Color activeColor = game.getPosition().getActiveColor();
        Color engineColor = engine.getEngineColor();
        if (activeColor != engineColor) {
            String msg = "Active color " + activeColor + " does not match engine color " + engineColor;
            TLOG.severe(msg);
            TLOG.severe("Current position: " + game);
            throw new IllegalStateException(msg);
        }
    }

    /**
     * Formats the given move for logging.
     */
    String formatForLogging(int move, Position position) {
        return position.getFullMoveNumber() + (position.isWhiteMove() ? ". " : "... ") + SanParser.format(position, move);
    }

    /**
     * Notifies the user that the game is over, and what was the result.
     */
    void notifyUserGameOverOk() {
        final var game = engine.getGame();
        String result;
        Position position = game.getPosition();
        if (PositionUtils.isCheckMate(position)) {
            if (position.isWhiteMove()) {
                result = "0-1 {Black mates}";
            } else {
                result = "1-0 {White mates}";
            }
        } else if (PositionUtils.isDraw(position, game)) {
            result = "1/2-1/2 {" + PositionUtils.getDrawType(position, game) + "}";
        } else {
            result = "?";
        }
        response.write(result);
        game.setResult(result);
    }

    /**
     * Notifies the user that the game is over, and that the last command was an error.
     */
    void notifyUserGameOverError(String command) {
        final var game = engine.getGame();
        Position position = game.getPosition();
        if (PositionUtils.isCheckMate(position)) {
            response.write("Error (checkmate): " + command);
        } else {
            if (PositionUtils.isDraw(position, game)) {
                response.write("Error (draw): " + command);
            }
        }
    }
}
