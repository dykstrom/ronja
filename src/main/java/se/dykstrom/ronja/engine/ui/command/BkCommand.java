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

import java.util.Comparator;
import java.util.List;

import se.dykstrom.ronja.common.book.BookMove;
import se.dykstrom.ronja.common.book.OpeningBook;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.parser.SanParser;
import se.dykstrom.ronja.engine.core.Engine;
import se.dykstrom.ronja.engine.ui.io.Response;

public final class BkCommand extends AbstractCommand {

    public static final String NAME = "bk";

    @SuppressWarnings("WeakerAccess")
    public BkCommand(String args, Response response, Engine engine) {
        super(args, response, engine);
    }

    @Override
    public void execute() {
        final var game = engine.getGame();
        OpeningBook book = engine.getBook();
        Position position = game.getPosition();

        List<BookMove> bookMoves = book.findAllMoves(position);

        // If there are no book moves
        if (bookMoves == null) {
            response.write(" No book moves for this position.");
        } else {
            response.write(" Book moves:");
            bookMoves.stream()
                     .filter(bm -> bm.weight() > 0)
                     .sorted(BOOK_MOVE_COMPARATOR)
                     .map(bm -> String.format(" %-6s %3d%%", SanParser.format(position, bm.move()), bm.weight()))
                     .forEach(response::write);
        }
        response.write("");
    }

    private static final Comparator<BookMove> BOOK_MOVE_COMPARATOR = (bm1, bm2) -> Integer.compare(bm2.weight(),
            bm1.weight());
}
