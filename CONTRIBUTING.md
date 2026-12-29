# Contributing

## The most useful help: a real Android phone

Version 0.1 compiles cleanly and passes its pure-Kotlin unit tests, but has **not been proven on a
physical phone yet**. Run the [phone test](docs/PHONE_TEST.md) and open an issue with what you saw
plus the output from **Config → This Phone (Audio Audit) → Copy full audio audit**.

## Changing the code

1. Read [AGENTS.md](AGENTS.md) first. It is written for AI agents, and its module rules, CPU budget,
   and build commands apply equally to people.
2. Put pure logic in `:core` and write a JUnit test that fails without your change.
3. Keep `:app` screens strictly driven by `LocalHud` (`ui_config.json`) — no hardcoded colors or radii.
4. Keep one focused change per branch/PR and run `:core:test`, `:app:assembleDebug`, and
   `py -3 scripts/graph.py` before opening it.
5. State clearly whether you tested on JVM only, an emulator, or which physical phone model.

## Licence of your work

This project uses the [PolyForm Noncommercial License 1.0.0](LICENSE). By contributing you agree that
your work is shared under the same licence. Only submit code and assets you have the right to share
this way, and list any new third-party dependencies in [NOTICE](NOTICE). GPL code cannot be combined
with this licence.

AI-assisted contributions follow the same terms, and the person submitting them is responsible for
reviewing and verifying the result.
