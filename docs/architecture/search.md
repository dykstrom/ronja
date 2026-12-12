# Search

## Evaluation range

- `ALPHA_START` and `BETA_START` in `AlphaBetaFinder` MUST lie outside every value
  `MaterialEvaluator.evaluate` can return.
- A new or raised constant in `Evaluator` MUST stay below `BETA_START` in
  magnitude. The largest today is `ILLEGAL_CHECK_VALUE` at 2,000,000, against
  bounds of plus and minus 3,000,000.
- Source: the alpha-beta algorithm needs starting bounds that no score can reach,
  otherwise the first comparison at a node cannot improve on them. Confirmed by
  the maintainer. No ADR records this.

## Mate scores

- A position where the side to move is checkmated MUST score
  `CHECK_MATE_VALUE + ply`, where ply is the number of moves from the root. This
  holds both at the depth limit and above it.
- A score that is not a mate MUST stay below `AlphaBetaFinder.MATE_THRESHOLD` in
  magnitude. The threshold is `-CHECK_MATE_VALUE - MoveGenerator.MAX_POSITIONS`,
  which is 999,950.
- Source: the finder stops iterative deepening when the best score reaches the
  threshold, and a shorter mate must score higher than a longer one. Confirmed by
  the maintainer. No ADR records this.

## Time limit

- `AlphaBetaFinder.findBestMoveWithinTime` MUST return a legal move whenever the
  position has one, even when the time is out before the search starts.
- Depth 1 MUST NOT abort on time, because no earlier depth has a move to fall
  back on.
- Source: `AbstractMoveCommand` makes the returned move and sends it to XBoard
  without checking it, so a 0 becomes an illegal move in the game. Confirmed by
  the maintainer. No ADR records this.
