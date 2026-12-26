# Search and evaluation

`AlphaBetaFinder` implements `Finder` using alpha-beta search with iterative
deepening. `findBestMoveWithinTime` searches depth 1 first, then deepens while
`TimeUtils.estimateTimeForNextDepth` predicts the next depth still fits in the
time left. That estimate is the last depth's time multiplied by three. A search
that runs past the limit throws `OutOfTimeException`, and the finder keeps the best
move from the last completed depth. The root moves are generated once and reused
across depths.

Depth 1 does not check the time, so it always finishes. The finder therefore
returns a move even when the time is out before the search starts. Depth 1 costs
one evaluation per legal move.

## What the finder receives

The finder does not create the objects it searches with. It receives them in the
constructor `AlphaBetaFinder(Game, LongSupplier, MoveGenerator, Evaluator, Rules)`.

| Argument | What it does | What `AlphaBetaFinder(Game)` passes |
|----------|--------------|-------------------------------------|
| `LongSupplier` | Returns the current time in milliseconds | `System::currentTimeMillis` |
| `MoveGenerator` | Generates the moves for a position into one move list per depth | `FullMoveGenerator` |
| `Evaluator` | Scores a position at the depth limit | `MaterialEvaluator` |
| `Rules` | Decides at every node whether the position is an illegal check or a draw | `ChessRules`, which calls `Position.isIllegalCheck` and `PositionUtils.isDraw` |

`MoveGenerator.moves(depth)` returns the move list itself, not a copy. The finder
sorts that list in place. `PositionUtils` and `SanParser` do not use the
interface. They keep their own static `FullMoveGenerator`.

The finder makes each generated move with `Game.makeMove`, which calls
`Position.makeMoveFromPosition` on the real board. A test generator must therefore return
real moves for the position it is given. A test `Rules` object that never reports
a draw lets a test repeat one real move without the draw rules ending the line.

Tests pass their own objects. `TestUtils.setupFinder(String, LongSupplier)` passes
a `FakeClock` with the three default objects. That clock adds a fixed step on each
read, so the time-limit tests behave the same on every machine. The tests that
start with `injected` in `AlphaBetaFinderTest` pass their own evaluator, generator
and rules.

The time budgets in `AlphaBetaFinderTest` and `AlphaBetaFinderScriptedTest`
depend on how many times the finder reads the clock in each depth.
`TestUtils.budgetForDepth` counts the reads. If you add or remove a clock read in
`AlphaBetaFinder`, update that count, or the timed tests fail.

`Move` encodes a move as a single `int`. The bit order is deliberate: the captured
piece occupies the highest bits, so sorting the raw integers puts captures before
quiet moves. `FullMoveGenerator.generateMoves` generates the pieces in the order
the sort puts them: king, queen, rook, bishop, knight, pawn. The insertion sort
then gets an almost sorted list, and another order makes the search about 10%
slower. `MaterialEvaluator.evaluate` returns `CHECK_MATE_VALUE` for checkmate,
otherwise it sums material and attacked squares. A pawn is worth 1000, a bishop
pair adds 500, and each attacked square counts 10.

## Positions are reused

`Position` is mutable, and the search allocates no positions. `Game` allocates
one `Position` per ply in advance. `Game.makeMove` overwrites the next one with
`Position.makeMoveFromPosition`, and `Game.unmakeMove` steps back to the previous one.
`PositionUtils` tries out moves in one static scratch position.

- `Game.setPosition` copies the position it is given.
- `Game.getPosition`, `getPositionAt` and `getStartPosition` return the game's own
  instances. Do not change them. An instance stays the same while moves are made
  after it. After its own move has been unmade, the next move overwrites it. To
  keep a position longer, call `Position.copy`.
- `Position.setPieceAndColor` does not update the attack bitboards. Call
  `Position.updateAttackBitboards` after placing all pieces.

## Scripted search trees

A test can run the finder over a game tree that it writes out, instead of a chess
position. `ScriptedTree` in `src/test/java/se/dykstrom/ronja/test/` holds such a
tree. A test builds one with `ScriptedTree.builder()`, or with one of the shapes
`forcedLine`, `equalMoves` and `uniform`.

- Each move has a label, unique among its siblings. A path is the labels from the
  root, separated by spaces, such as `"a c"`. The root path is `""`.
- A test writes each leaf score from the view of the side to move at the root.
  `FakeEvaluator` negates the score at an odd number of plies below the root.
- The finder searches the children of a node in the order the test lists them.
  `ScriptedTree` gives the first child the highest move integer, and the finder
  sorts each move list highest first.
- `FakeGenerator` and `FakeEvaluator` read the path from `game.getMoves()`. They
  throw `AssertionError` when the finder reaches a path that the test did not
  script.
- `ScriptedTree.search(LongSupplier)` returns a `ScriptedSearch` with a new game, both
  fakes, `FakeRules`, and the finder. `FakeEvaluator.leaves()` lists the paths the
  finder scored, in order.

`AlphaBetaFinderScriptedTest` uses scripted trees to assert exact root scores,
best moves and scored leaves. Add a test there when you change the search
algorithm itself. With the best move last at every node, the finder scores
fewer than b^d leaves from depth 4, because it cuts off on bounds from two or
more plies up. If a search change raises those counts to b^d, the finder has
lost these deep cutoffs.

The moves are knight moves that are not legal, so the board becomes nonsense. That
is why the search uses `FakeRules`, which never reports an illegal check or a draw.
No move starts or ends on e1 or e8. A move that removed a king would make the
attack generator in `Position.makeMoveFromPosition` fail.

```java
ScriptedTree tree = ScriptedTree.builder()
        .moves("", "a", "b")
        .moves("a", "c", "d")
        .moves("b", "e", "f")
        .score("a c", 3).score("a d", 5).score("b e", 2).score("b f", 9)
        .build();
ScriptedSearch search = tree.search(new FakeClock(1));
assertEquals("a", search.label(search.finder().findBestMove(2)));
assertEquals(List.of("a c", "a d", "b e"), search.evaluator().leaves());
```

## The search bounds

`AlphaBetaFinder` starts each search at `ALPHA_START` and `BETA_START`, which are
minus and plus 3,000,000. The largest score constant in `Evaluator` is
`ILLEGAL_CHECK_VALUE`, at 2,000,000. `AlphaBetaFinder` returns it for a position
where the side that just moved is in check. The rule that ties the two together is in
[architecture/search.md](../architecture/search.md). Read it before changing an
evaluation constant.

## Positions where the game is over

`AlphaBetaFinder` does not check whether the game is over before it searches.
If the side to move is checkmated, it returns a move that leaves its own king in
check. If the side to move is stalemated, it returns 0, which is not a move.
Every command that asks for a move calls `PositionUtils.isGameOver` first. A new
caller of `Finder` must do the same.

## Mate scores

A mated position scores `CHECK_MATE_VALUE + ply`, which is minus 1,000,000 plus
the number of moves from the root. A shorter mate therefore scores higher for the
winning side, and the losing side picks the line that holds out longest.

The search finds a mate in two ways:

- At the depth limit, `MaterialEvaluator.evaluate` returns `CHECK_MATE_VALUE`, and
  `alphaBeta` adds the ply.
- Above the depth limit, `alphaBeta` skips each move that leaves the own king in
  check. A position with no legal move is mated, because `Rules.isDraw` has already
  caught stalemate.

`findBestMoveWithinTime` stops deepening when the best score at the root reaches
`AlphaBetaFinder.MATE_THRESHOLD`, which is 999,950, in magnitude. The rule that
keeps other scores below the threshold is in
[architecture/search.md](../architecture/search.md).

In a scripted tree, a node with no moves is mated, because `FakeRules` never
reports a draw. At the depth limit, `FakeEvaluator` scores the node instead, so a
test scripts a mate score for it too. `AlphaBetaFinderScriptedTest` has examples.

`alphaBeta` computes the ply as `maxDepth` minus the depth left. A test that calls
`alphaBeta` directly must call `setMaxDepth` with the same depth first. Otherwise
`maxDepth` is 0, the ply is negative, and mate scores are wrong. The helpers
`rootScore` in `AlphaBetaFinderScriptedTest` and `alphaBeta` in
`AlphaBetaFinderTest` do this.

## No quiescence search

The finder evaluates the position at the depth limit, whatever is happening on the
board. There is no quiescence search, so a capture sequence that crosses the limit
is scored mid-exchange. This is a known gap, not an oversight.

## The draw rules run at every node

`ChessRules.isDraw` calls `PositionUtils.isDraw` at every node of the search,
the leaves included. A slow draw rule therefore slows the whole search. Two of
the rules skip most of their work:

- The stalemate rule returns early if the king can step to a square that its
  own pieces do not occupy and the enemy does not attack. It generates all
  moves only when the king has no such square.
- The repetition rule compares only positions with the same side to move, and
  only back to the last pawn move or capture.

Without the early return, the stalemate rule took half of the search time.

## Measuring a search change

`SlowFinderTest` is annotated `@Disabled`, so the build skips it. Run it by hand
after changing the search. Its assertions only check that a move was found, so
they do not catch a worse move. The measurement comes from its `main` method,
which searches ten fixed positions through `runStep` and prints the seconds taken
and the move chosen for each. Compare that output against your previous run:
faster is better, and a changed move is worth understanding before you keep it.
