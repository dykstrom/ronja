# Opening book

`OpeningBookParser.parse` reads the file named by `AppConfig.getBookFilename`,
which `ronja.properties` sets to `book.csv`. A relative path in `ronja.properties`
resolves against `ronja.config.dir`, the folder that holds the file. A path set
with `-Dronja.book.file` is used as given. Each line has three fields separated
by semicolons: the moves leading to a position, the book move and its weight after
a slash, and a comment. The parser skips empty lines and lines starting with `#`,
and builds a map from `Position` to a list of `BookMove`. `OpeningBook` converts
the weights of a position to percentages and picks at random among its moves.
The book copies the positions it is given, because a `Position` is mutable and a
map key must not change.

If the file cannot be read or parsed, `Ronja.createEngine` logs the failure and
falls back to `OpeningBook.DEFAULT`, which holds only a few opening moves.
`OpeningBookConverter`, in the test sources, converts the book between CAN and SAN
notation.

## Turning the book off

The engine always loads the book, but plays from it only while `Engine.isOwnBook` is
true. The GUI turns it off with the option `OwnBook`, see
[xboard-protocol.md](xboard-protocol.md). When it is off, the engine searches
every move, including the first, and `hint` searches too. `bk` still lists the
book moves, because it only shows the book and plays nothing.

## Where the book comes from

The book is hand-written. Opening lines are taken from openly available sources on
the internet, including the weights. Nothing generates `book.csv` from a game
database, so a new line means editing the file by hand.

## Tolerance for bad lines

A line whose moves are illegal is logged at warning level and skipped, so the rest
of the book still loads. A line with the wrong number of fields is different: the
parser throws `ParseException`, and the engine falls back to `OpeningBook.DEFAULT`
with the whole file unused. An illegal move in the book therefore fails quietly,
and only the log records it.

The parser does not check how a piece moves. It accepts `e2e5` as a first move, and
logs nothing.

## Checking the book

`BookFileTest` runs in `mvn test` and checks `src/main/scripts/book.csv` with
`BookChecker`. It reports:

- a line that the parser cannot use, or that has an illegal move, including those
  that the parser accepts
- a move that is listed twice for the same position, also when two move orders
  reach that position. Positions are the same when the parser's map treats them as
  equal
- an opening name that does not start with an ECO code, such as `C18`
- a numbered move in an opening name that is not a possible move, such as `6... c7`.
  An empty name is allowed

The mistakes that the book is known to have are listed in
`src/test/resources/known-book-violations.txt`. The test fails if the book has a
mistake that is not in the list, and also if the list has one that is no longer in
the book. When you fix a listed mistake, remove its line from the list.
