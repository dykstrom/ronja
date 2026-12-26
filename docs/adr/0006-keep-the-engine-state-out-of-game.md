# 0006. Keep the engine's state out of `Game`

*2026-12-26*

## Context

`Game` held the chess game and also the engine's opening book, its settings, its
color, its opponent and its clock. A game could not be created without an opening
book, and `Game` in `common` imported time classes from `engine`, which the
project rules forbid. The `new` command reset the one `Game` object, so each new
field needed a decision about whether the reset must clear it. The book and the
`OwnBook` setting clearly belong to the engine, because they stay the same from
game to game. For force mode, the engine's color, the opponent and the clock,
which change with each game, we considered:

- keeping them in `Game`. `PgnParser` could then still read all it needs from the
  game, but `Game` would still import from `engine`
- moving them to a new class together with the book, because they describe the
  engine's part in the game and not the game itself

## Decision

We will keep all state that belongs to the engine, or to its part in the current
game, in a class `Engine` in `engine/core/`. `Game` holds only the positions, the
moves, the result and the start time. `Engine` creates a new `Game` for each new
game.

## Consequences

Tests and the search can use a `Game` without a book or a clock. No state in
`Game` can remain from an earlier game. `Engine.newGame` must still set the
engine's own values for each game, so a new field of that kind needs a line there.
Commands get the `Engine` and must not store the `Game`, because `new` replaces
it. `PgnParser` cannot read the player names or the time control from the game, so
its caller must pass them. `Position` and `SanParser` in `common` still import
from `engine`.
