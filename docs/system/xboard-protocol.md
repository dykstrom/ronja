# XBoard protocol

`Ronja.main` creates a `CommandParser` over `System.in` and `System.out`, then
executes commands in a loop until a `QuitCommand` arrives. `CommandParser` reads
one line, splits it at the first space into a command name and its arguments, and
asks `CommandFactory` to create the command. A line that `CanParser.isMove`
recognises, such as `e2e4`, becomes a `UserMoveCommand` instead.

`CommandFactory` holds a map from command name to command class and constructs
each command by reflection. Adding a command therefore takes two steps: a class in
`engine/ui/command/`, and an entry in that map. Commands write back through the
`Response` interface, which `PrintWriterResponse` implements.

`HelpCommand` writes the command list from hard-coded lines in alphabetical
order. A new command that does something needs a line there too, and nothing
checks that the list matches the map. Commands that the engine accepts but
ignores, such as `easy` and `post`, have no line.

## The engine and the game

Every command gets the one `Engine` that `Ronja` creates at start-up. `Engine`, in
`engine/core/`, holds the opening book, the `OwnBook` setting and the current
`Game`. It also holds the engine's part in that game: force mode, the engine's
color, the opponent's name and the clock. `Game` holds only the positions, the
moves, the result and the start time.

`NewCommand` calls `Engine.newGame`, which creates a new `Game` and sets
the engine's part in it to default values. The book and the `OwnBook` setting
stay. A command must call `Engine.getGame` when it executes and must not store the
result in a field, because `new` replaces the game.

`ResultCommand` passes the player names and the time control to `PgnParser.format`
in a `PgnHeaders` record, because `Game` does not know them.

## Reporting an error to the GUI

A command constructor throws `InvalidCommandException` when its arguments are
wrong. `CommandFactory` catches that exception and returns an `InvalidCommand`,
which writes `Error (<message>): <args>`. This is the error format XBoard expects.
An unknown command name takes the same path, with the message `unknown command`.
The engine never stops because of a bad command.

## The handshake

`ProtoverCommand` answers only when the GUI asks for protocol version 2 or higher.
It declines `analyze`, `colors`, `sigint`, and `sigterm`. It accepts `name`,
`ping`, `playother`, `setboard`, and `usermove`. It reports `variants="normal"`,
sends its name from `AppConfig.getEngineName`, declares the option described
below, and ends with `done=1`.

## Engine options

The handshake declares one option, `feature option="OwnBook -check 1"`, which a
GUI shows as a check box. The default is the current value of `Engine.isOwnBook`,
so it is `1` at start-up. The default must be written `1` or `0`, because Cute
Chess reads anything but `1` as off. The GUI sends a value with
`option OwnBook=<value>`, which `OptionCommand` handles. It accepts `1` and `0`,
which the protocol prescribes, and `true` and `false` in any case, which Arena
sends for an option named `OwnBook`. It ignores spaces around `=`. A missing value,
any other value, or any other option name gets an `Error` reply, and leaves the
setting unchanged.

A GUI sends the option only when it has a value to set. XBoard and WinBoard send
it only when it differs from the default, so the engine must work without it. The
command can arrive at any time after `protover`, also in the middle of the
handshake and between games. The setting lives in `Engine` and `Engine.newGame` keeps it, so `new`
does not turn the book back on.

A new option needs a `feature option=` line in `ProtoverCommand`, before
`done=1`, and a case in `OptionCommand`.

## Taking moves back

`UndoCommand` retracts the latest move and `RemoveCommand` retracts the latest two,
both through `Game.unmakeMove`. XBoard sends `undo` only in force mode, so the
engine does not start thinking afterwards. Neither changes the game when
there are too few moves to retract. `undo` with no moves writes
`Error (no move to undo): undo`, and `remove` with fewer than two writes
`Error (no move pair to remove): remove`. The commands must check first, because
`Game.unmakeMove` throws `IllegalStateException` when there is no move to take back.

## Commands with no implementation

Beyond the features the handshake declines, these XBoard commands have no class in
`engine/ui/command/`, so `CommandFactory` answers them with `unknown command`:
`draw`, `sd`, and `?` (move now). They are not implemented.
