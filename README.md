# Yatzy Helper

An Android companion app for playing **Scandinavian Yatzy** with real dice. Type in what
you rolled and it tells you which dice to hold, which to reroll, and which box to score.

Solo play only, and it never rolls dice for you: the physical dice are the source of truth.

<p align="center">
  <img src="docs/screenshot.png" alt="Yatzy Helper showing keep-and-reroll advice for four sixes" width="320">
</p>

## What it plays

Scandinavian Yatzy, not American Yahtzee:

- 15 categories: Ones–Sixes, One Pair, Two Pairs, Three/Four of a Kind, Small Straight (15),
  Large Straight (20), Full House, Chance, Yatzy (50)
- Upper-section bonus of **50** at **63** points
- A full house needs a triple plus a *distinct* pair, so five of a kind does not count

## How the solver works

The game state is 2^15 × 64 = 2,097,152 states. Since every turn fills exactly one category, states are solved
in order of decreasing categories-used, so a state's successors always have final values
already ([`Precompute.kt`](solver/src/main/kotlin/com/example/yatzy/solver/Precompute.kt)).

Each state's value comes from backward induction over the three throws
([`TurnSearch.kt`](solver/src/main/kotlin/com/example/yatzy/solver/TurnSearch.kt)), over the
252 distinct five-dice rolls and the 462 subsets a player can hold back.

The whole table takes ~3 seconds on 12 threads and is shipped as a 4 MB asset
(16-bit fixed point). At runtime the app re-solves just the *current* turn from that table on
every throw so the per-throw advice is instant.

**Expected score under optimal play: 248.44.**

## Layout

| Module | Contents |
| --- | --- |
| `:solver` | Pure Kotlin/JVM. Rules, dice combinatorics, the DP precompute, and the advisor. No Android dependencies, so it runs in plain unit tests. |
| `:app` | Jetpack Compose UI: dice entry, advice, scorecard. |

## Building

```bash
./gradlew :app:assembleDebug      # regenerates the EV table asset if needed
./gradlew :solver:test            # rules, combinatorics, and a self-play check
./gradlew :solver:generateTable   # regenerate the table on its own
```

The EV table is generated, not versioned. The build produces it automatically.

## Tests

Beyond the rule and combinatorics tests, `SolverTest` plays 1000 complete games following
the app's own advice and asserts the average matches the table's predicted 248.44.
