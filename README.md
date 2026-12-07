# Material Alchemy

A standalone Minecraft 1.12.2 mod in the Material series. Pack makers define the vanilla brewing stand's catalog, ingredient costs, potency levels, durations and batch yields. Install it on both the client and server.

## Configure a stand

The default catalog is empty. Add one JSON file per formula under `config/materialalchemy/formulas/`. The [mod page](MOD-PAGE.md) includes a complete Fire Resistance formula. Restart the game or server after editing the catalog.

Each formula defines one registered effect in one form. A batch consumes the listed materials plus one empty glass bottle per finished potion. For timed effects, every level of a formula shares its configured duration. Splash duration is measured on a direct hit. Lingering duration is measured per application of the cloud.

To reuse tiers, place named entries in the `potency` and `duration` objects in `config/materialalchemy/tiers.json`. A potency entry has a `level` and a `cost` object. A duration entry has `ticks` and a `cost` object. Reference potency entries by name in the formula's `potency` array and one duration entry by name in `duration`. The server log identifies invalid formulas and the reason each one failed.

[Release history](CHANGELOG.md) · [MIT license](LICENSE) · [Third-party notices](THIRD-PARTY-NOTICES.md)
