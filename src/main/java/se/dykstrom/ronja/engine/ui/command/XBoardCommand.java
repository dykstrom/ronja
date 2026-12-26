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

// XBoard is the name of the protocol and of the GUI that sends this command.
@SuppressWarnings("checkstyle:AbbreviationAsWordInName")
public final class XBoardCommand extends AbstractCommand {

    public static final String NAME = "xboard";

    @SuppressWarnings("WeakerAccess")
    public XBoardCommand(String args, Response response, Engine engine) {
        super(args, response, engine);
    }
}
