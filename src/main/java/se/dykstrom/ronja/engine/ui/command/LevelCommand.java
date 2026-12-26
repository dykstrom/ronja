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

import java.text.ParseException;
import java.util.logging.Logger;

import se.dykstrom.ronja.engine.core.Engine;
import se.dykstrom.ronja.engine.time.TimeControl;
import se.dykstrom.ronja.engine.time.TimeData;
import se.dykstrom.ronja.engine.ui.io.Response;

import static se.dykstrom.ronja.engine.time.TimeUtils.parseLevelText;

/**
 * Class that represents the XBoard 'level' command. The level command takes three arguments:
 *
 * - number of moves: positive integer for conventional clock, 0 for incremental clock
 * - base time: number of minutes, optionally followed by a colon and number of seconds
 * - increment: 0 for conventional clock, 0 or positive integer for incremental clock
 *
 * @author Johan Dykstrom
 */
public final class LevelCommand extends AbstractCommand {

    public static final String NAME = "level";

    private static final Logger TLOG = Logger.getLogger(LevelCommand.class.getName());

    @SuppressWarnings("WeakerAccess")
    public LevelCommand(String args, Response response, Engine engine) throws InvalidCommandException {
        super(args, response, engine);
        if (args == null) {
            throw new InvalidCommandException("missing arguments");
        }
    }

    @Override
    public void execute() {
        TLOG.info("Time settings: " + getArgs());
        try {
            TimeControl timeControl = parseLevelText(getArgs());
            engine.setTimeControl(timeControl);
            engine.setTimeData(TimeData.from(timeControl));
        } catch (ParseException pe) {
            response.write("Error (" + pe.getMessage() + "): level " + getArgs());
        }
    }
}
