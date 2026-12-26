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

import se.dykstrom.ronja.engine.core.Engine;
import se.dykstrom.ronja.engine.ui.io.Response;

public final class PingCommand extends AbstractCommand {

    public static final String NAME = "ping";

    @SuppressWarnings("WeakerAccess")
    public PingCommand(String number, Response response, Engine engine) throws InvalidCommandException {
        super(number, response, engine);
        if (number == null) {
            throw new InvalidCommandException("missing number");
        }
    }

    @Override
    public void execute() {
        response.write("pong " + getArgs());
    }
}
