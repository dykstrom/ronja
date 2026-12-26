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

import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.SanParser;
import se.dykstrom.ronja.engine.core.AlphaBetaFinder;
import se.dykstrom.ronja.engine.core.Engine;
import se.dykstrom.ronja.engine.ui.io.Response;
import se.dykstrom.ronja.engine.utils.PositionUtils;

/**
 * Class that represents the XBoard 'hint' command.
 *
 * @author Johan Dykstrom
 */
public final class HintCommand extends AbstractCommand {

    public static final String NAME = "hint";

    @SuppressWarnings("WeakerAccess")
    public HintCommand(String args, Response response, Engine engine) {
        super(args, response, engine);
    }

    @Override
    public void execute() {
        final var game = engine.getGame();
        Position position = game.getPosition();
        if (!PositionUtils.isGameOver(position, game)) {
            // Suggest the move the engine would play, so use the book only if the engine does
            int move = engine.isOwnBook() ? engine.getBook().findBestMove(position) : 0;
            if (move == 0) {
                var finder = new AlphaBetaFinder(game);
                move = finder.findBestMoveWithinTime(50);
            }
            response.write("Hint: " + SanParser.format(position, move));
        }
    }
}
