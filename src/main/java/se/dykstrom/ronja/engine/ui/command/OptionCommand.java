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

package se.dykstrom.ronja.engine.ui.command;

import java.util.logging.Logger;

import se.dykstrom.ronja.engine.core.Engine;
import se.dykstrom.ronja.engine.ui.io.Response;

/**
 * Class that represents the XBoard 'option' command, which sets the value of an option that
 * the engine declared with the 'feature option' command during the handshake. The only option
 * is OwnBook, a check box that turns the engine's own opening book on or off.
 *
 * @author Johan Dykstrom
 */
public final class OptionCommand extends AbstractCommand {

    public static final String NAME = "option";

    /** The name of the option that turns the engine's own opening book on or off. */
    public static final String OWN_BOOK = "OwnBook";

    private static final Logger TLOG = Logger.getLogger(OptionCommand.class.getName());

    /** The new value of the OwnBook option. */
    private final boolean ownBook;

    @SuppressWarnings("WeakerAccess")
    public OptionCommand(String args, Response response, Engine engine) throws InvalidCommandException {
        super(args, response, engine);

        if (args == null) {
            throw new InvalidCommandException("missing option");
        }

        final int index = args.indexOf('=');
        final String name = (index == -1 ? args : args.substring(0, index)).trim();
        if (!name.equals(OWN_BOOK)) {
            throw new InvalidCommandException("unknown option");
        }
        if (index == -1) {
            throw new InvalidCommandException("missing value");
        }
        this.ownBook = parseCheck(args.substring(index + 1).trim());
    }

    /**
     * Returns the feature that declares the OwnBook option as a check box with the given default value.
     */
    static String ownBookFeature(boolean defaultValue) {
        return "feature option=\"" + OWN_BOOK + " -check " + (defaultValue ? 1 : 0) + "\"";
    }

    /**
     * Parses the value of a check box option. The protocol sends 1 or 0, but Arena sends
     * true or false for an option named OwnBook, so this method accepts both.
     */
    private static boolean parseCheck(String value) throws InvalidCommandException {
        return switch (value.toLowerCase()) {
            case "1", "true" -> true;
            case "0", "false" -> false;
            default -> throw new InvalidCommandException("invalid value");
        };
    }

    @Override
    public void execute() {
        TLOG.info("Own book: " + (ownBook ? "on" : "off"));
        engine.setOwnBook(ownBook);
    }
}
