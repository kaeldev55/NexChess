# Third-party components

| Component | Version | Licence | Source |
|---|---|---|---|
| Stockfish | 19 (`edb0d9db6731067ec50ce619ff372b463bc4dd5d`) | GPL-3.0 | https://github.com/official-stockfish/Stockfish |
| Stockfish neural network | `nn-1a298aa575a0.nnue` | Distributed by the Stockfish project | https://github.com/official-stockfish/networks |
| Manrope | | SIL OFL 1.1 | `app/src/main/assets/licenses/` |
| JetBrains Mono | | SIL OFL 1.1 | `app/src/main/assets/licenses/` |

Stockfish is built from unmodified sources (the `third_party/Stockfish` submodule) by
`scripts/build-stockfish.sh`. NexChess is distributed under GPL-3.0; see `LICENSE`.
Anyone who receives an APK is entitled to the matching source, so publish the commit
that each distributed APK was built from.
