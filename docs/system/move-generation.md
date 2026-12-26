# Move generation

`FullMoveGenerator` generates pseudo-legal moves. A generated move can leave the
mover's king in check, so the caller makes it with `Position.makeMoveFromPosition` and drops
it if `isIllegalCheck()` returns true. The generator castles only if the
castling right is set in `Position` and a rook stands on the corner square.

## Perft

`PerftTest` counts the legal move sequences from the six standard positions on
the chessprogramming wiki, at depths 1 to 4 or 5, and compares them with the
published counts. It runs in `mvn test` and takes about one second. A wrong
count means a chess-rule bug in `FullMoveGenerator`, `Position.makeMoveFromPosition` or
`AttackGenerator`. Surefire names a failing row by its number, so look up that
row in the `@CsvSource` to find the position and depth.

`PerftIT` runs in `mvn verify` and takes about 33 s on an Apple Silicon Mac. It
has two tests:

- `testDeepPerft` tests Kiwipete and positions 4 and 5 at depth 5, and position
  3 at depth 6. It also tests position 4 with the colours swapped
  (`FEN_PERFT_4_MIRRORED`), which the wiki lists with the same counts. It leaves
  out the start position and position 6, which have almost no castling, en
  passant or promotion.
- `testVajoletPositions` tests 6,838 positions from long games at depth 3. They
  are in `src/test/resources/perft/vajolet-perft.txt`, copied from
  `tests/perft.txt` in the Vajolet chess engine, which is GPL-3.0 like Ronja.
  Each line holds a FEN without the move clocks, then the counts for depths 1
  to 6. A failure lists every position with a wrong count.

`PerftTest` and `PerftIT` share the counting code in the test class `Perft`.

Perft does not catch a wrong castling right. The generator also needs a rook on
the corner square, so a stale right matters only after a second rook reaches
that square, which takes more plies than these positions reach.
`PositionTest` and `FullMoveGeneratorTest` test castling rights directly.

## Random-game invariants

`RandomGameProperties` checks these invariants at every position of many random
legal games:

- A castling right is set only if the king and that rook stand on their home squares
- The attack bitboards equal a fresh computation by `AttackGenerator`
- `FenParser.format` and then `FenParser.parse` give back the same position
- `CanParser.format` and then `CanParser.parse` give back the same move, for every legal move
- `SanParser.format` and then `SanParser.parse` give back the same move
- `Game.unmakeMove` restores the previous position, attack bitboards included
- `Position.makeMove`, which changes the position itself, gives the same position as `Position.makeMoveFromPosition` in another instance
- Each side has one king, and the side that just moved is not in check

Two test helper classes run the games. They use no library:

- `RandomGames` generates and plays a game. A game starts from `FEN_START` or
  one of the perft positions, and a list of 0 to 150 choices picks its moves.
  Each choice, modulo the number of legal moves, picks the next move. The game
  stops early at mate or stalemate.
- `RandomGameRunner` checks one property for a number of games. When the
  property fails, it shrinks the game. It tries an earlier seed position, fewer
  choices, and lower choices, and keeps each change that fails with the same
  exception class. It stops when no change helps, or after 10,000 games. The
  failure shows the seed, the shrunk game in SAN, and the failure of that game.

Two classes check the properties for different numbers of games:

| Class | Runs in | Games per property | Time on an Apple Silicon Mac |
|-------|---------|--------------------|------------------------------|
| `RandomGameInvariantsTest` | `mvn test` | 300 | About 1 s |
| `RandomGameInvariantsIT` | `mvn verify` | 9,500 | About 30 s |

Each run draws a new seed. To repeat the games of a failed run, pass the seed
from the failure as a system property, for example
`mvn test -Dtest=RandomGameInvariantsTest -Dronja.random.seed=<seed>`.
`RandomGames` picks each move by its index in the output of
`FullMoveGenerator`, so a seed repeats the same games only while the generator
keeps the same move order.

## Colour-mirror symmetry

`MirrorSymmetryProperties` compares every position of the random games with its
colour mirror. The test helper `Mirror` builds the mirror of a position or a
move: it flips the ranks and swaps the piece colours, the side to move and the
castling rights. The properties are:

- Mirroring a position or a move twice gives back the original
- The attack bitboards of the mirror are the flipped attack bitboards of the other colour
- The legal moves of the mirror are the mirrored legal moves of the position
- `Position.makeMoveFromPosition` gives mirrored positions for a move and its mirror
- `MaterialEvaluator.evaluate` returns the same score for both
- The best moves at search depth 2 have the same score in both

The last property compares scores, not moves. `AlphaBetaFinder` keeps the first
of several moves with the same score, and mirroring changes the move order, so
the finder can pick a different move in the mirror.

| Class | Runs in | Games per property | Games for the search property | Time on an Apple Silicon Mac |
|-------|---------|--------------------|-------------------------------|------------------------------|
| `MirrorSymmetryTest` | `mvn test` | 300 | 100 | About 2 s |
| `MirrorSymmetryIT` | `mvn verify` | 9,500 | 1,500 | About 34 s |

A failure shows the seed and a shrunk game, and the seed property repeats the
run, as for the random-game invariants.

## Edge-case matrices

The `Generator*Test` classes each list the rare cases of one piece, which random
games seldom reach. They run in `mvn test` and take well under a second together.

- **Square sweeps.** `testSquareSweep` in each class puts one piece on each
  square of an empty board, for both colours. It checks the number of moves
  against a formula, or for the knight a table.
- **Sliding blockers.** `testSlidingBlockers` in the rook, bishop and queen
  classes fills one ray from the piece with every pattern of blockers. Each
  square of the ray is empty or holds a knight of either colour, so a ray of
  seven squares gives 2,187 positions. The piece stands in a corner, or on d4
  or e5.
- **Pawn matrix.** `GeneratorPawnTest.testPawnMatrix` tests a pawn on the
  a-file, d-file or h-file, on its start, fifth or seventh rank. It fills the
  squares ahead of the pawn and the two squares it captures on in the same way,
  and on the fifth rank it also lets an enemy pawn make a double step on each
  file. The test finds the capture squares by adding to the square index, so
  for a pawn on the a-file or h-file one of them is across the edge of the
  board, where the pawn must not capture.
- **Castling matrix.** `GeneratorKingTest.testCastlingMatrix` tests each of the
  four castling moves, with the right set or not, each square between king and
  rook blocked or not, each home-rank square from the king to the corner
  attacked or not, and the rook present, missing or of the wrong colour.

The sweeps, the blocker tests and the pawn matrix compare the generated moves
with the test helper `NaiveGenerator`. It steps from square to square in file
and rank coordinates, and shares no code or tables with `FullMoveGenerator`.
The sweeps and blocker tests also compare the attack bitboards of
`AttackGenerator` with it. The castling matrix computes the expected result
from its own conditions.

These tests build their positions in code, from `emptyPosition` in
`AbstractTestCase`, and have no kings except in the king tests. They therefore
call the generator method for one piece, such as `generateRookMoves`, and not
`generateMoves`, which needs a king. A failure shows the position in FEN.
