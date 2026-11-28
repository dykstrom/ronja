# 0005. Pass the search its move generator, evaluator and rules

*2026-11-28*

## Context

`AlphaBetaFinder` created its own move generator and evaluator. At every node it
also called two chess rules directly, `Position.isIllegalCheck` and
`PositionUtils.isDraw`. The search could therefore only be tested on real
positions with the real evaluation. We wanted tests that run the search on small
scripted trees with fake moves and fake scores. Fake moves still go through
`Game.makeMove`, so each one must be a real move on the board. For the two rule
checks, we considered:

- leaving them in place. A fake line must then be legal, must not repeat a
  position three times, and must keep enough material. Lines near the 50-ply
  depth limit and move lists near 200 moves become hard to build
- moving them into `Evaluator`. One fake would then control scores and rules
  together, but the evaluator would mix game rules with scoring
- a separate interface for the two rule checks

## Decision

We will pass `AlphaBetaFinder` a `MoveGenerator`, an `Evaluator` and a `Rules`
object through its constructor, together with the clock. `Evaluator` becomes an
interface, and the engine's scoring moves to `MaterialEvaluator`.
`AlphaBetaFinder(Game)` passes `FullMoveGenerator`, `MaterialEvaluator` and
`ChessRules`, which keep today's behaviour.

## Consequences

A test can control every move, every score and every rule check that the search
sees. A fake `Rules` object can answer false to both checks, so a test can replay
one real move many times. The interface calls cost little. The median of three
`SlowFinderTest` runs was 16.497 seconds, against 16.325 seconds before, and every
step chose the same move. New search code must reach moves, scores and the two
rule checks through these three objects, or tests cannot replace it.
`PositionUtils` and `SanParser` still create their own `FullMoveGenerator`, so a
fake generator does not reach them.
