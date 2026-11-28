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
`Position.withMove` on the real board. A test generator must therefore return
real moves for the position it is given. A test `Rules` object that never reports
a draw lets a test repeat one real move without the draw rules ending the line.

Tests pass their own objects. `TestUtils.setupFinder(String, LongSupplier)` passes
a `FakeClock` with the three default objects. That clock adds a fixed step on each
read, so the time-limit tests behave the same on every machine. The tests that
start with `injected` in `AlphaBetaFinderTest` pass their own evaluator, generator
and rules.

The time budgets in `AlphaBetaFinderTest` depend on how many times the finder
reads the clock in each depth. The helper `budgetForDepth` in that test counts
the reads. If you add or remove a clock read in `AlphaBetaFinder`, update that
count, or the timed tests fail.

`Move` encodes a move as a single `int`. The bit order is deliberate: the captured
piece occupies the highest bits, so sorting the raw integers puts captures before
quiet moves. `MaterialEvaluator.evaluate` returns `CHECK_MATE_VALUE` for checkmate,
otherwise it sums material and attacked squares. A pawn is worth 1000, a bishop
pair adds 500, and each attacked square counts 10.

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

The search does not give a mate the same score at every depth. If the mated
position is at the depth limit, `MaterialEvaluator.evaluate` scores it as
`CHECK_MATE_VALUE`, which is minus 1,000,000. If the search goes deeper, every
move from the mated position leaves the king in check and scores
`ILLEGAL_CHECK_VALUE`, so the mated position scores minus 2,000,000.
`AlphaBetaFinderTest.pinInconsistentMateScore_CheckmateInOne` records this, and
fails if mate scoring changes.

## No quiescence search

The finder evaluates the position at the depth limit, whatever is happening on the
board. There is no quiescence search, so a capture sequence that crosses the limit
is scored mid-exchange. This is a known gap, not an oversight.

## Measuring a search change

`SlowFinderTest` is annotated `@Disabled`, so the build skips it. Run it by hand
after changing the search. Its assertions only check that a move was found, so
they do not catch a worse move. The measurement comes from its `main` method,
which searches ten fixed positions through `runStep` and prints the seconds taken
and the move chosen for each. Compare that output against your previous run:
faster is better, and a changed move is worth understanding before you keep it.
