# Test helpers

`src/test/java/se/dykstrom/ronja/test/` holds the helpers that the tests share.
The only test in the folder is `ScriptedTreeTest`, which tests the search fakes.

## Positions

`AbstractTestCase` holds every FEN position the tests use, as `FEN_*` constants
grouped by theme. Add a new test position there, not inline in the test. Tests
that enumerate many positions build them in code instead, from `emptyPosition`.

## Helpers

| Helper | What it does |
|--------|--------------|
| `TestUtils` | Shared test functions: regex assertions on lists of lines, reading everything the engine answers with `readAllInput`, which sends a `ping` and reads until the `pong`, writing a temporary book file, creating an `AlphaBetaFinder` for a FEN position with `setupFinder`, computing a time budget that lets the finder finish a given depth with `budgetForDepth`, and changing a copy of a position with `makeMoveFromPosition` and `withPiece` |
| `LoggingConfig` | Sets up `java.util.logging` for the tests. The `pom.xml` passes it to Surefire and Failsafe. It logs the `se` loggers at `FINE` to `target/test.log` |
| `ListResponse` | A `Response` that keeps every line the engine sends in a list, so command tests can read them |
| `RandomGames`, `RandomGameRunner` | Play random legal games, and shrink a failing game to a short one |
| `Mirror` | Swaps the colours of a position or a move |
| `NaiveGenerator` | A slow reference move generator that the edge-case tests compare the engine with. See [move-generation.md](move-generation.md) |

## Fakes for the search

| Helper | What it does |
|--------|--------------|
| `FakeClock` | A clock that `AlphaBetaFinderTest` passes to the finder instead of the system clock |
| `ScriptedTree` | A small game tree that a test writes out. `search(LongSupplier)` returns a `ScriptedSearch` that runs the finder over it |
| `FakeGenerator`, `FakeEvaluator` | Serve the moves and scores of a `ScriptedTree` to the finder |
| `FakeRules` | Rules that never report an illegal check or a draw. The search therefore treats a scripted node with no moves as mated |
| `ScriptedSearch` | The finder and the `FakeEvaluator` of one scripted search |

[search.md](search.md) describes how a test uses the clock and the scripted trees.
