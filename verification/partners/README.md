# Optional potion partner matrix

The five profiles are baseline, scaling (Potion Effect Tweaks), limiter (Only So Many Potions), combined, and legacy (DefaultPotionTweaks). Use Cleanroom 1.12.2 with Agent Test Toolkit, an isolated survival player, and the packaged Alchemy JAR. The legacy profile uses the pack's linear healing configuration. For the limiter use one counted slot, 30-second drinking and healing cooldowns, and diagnostic mode.

Build the verification-only JAR with `gradlew partnersProbeRelease -I verification/partners/probe.gradle`. Install the resulting partners-probe.jar only in the test profiles. Generate the profile fixture with `cases.fixture(directory, profile)` under Python. Stage tiers.json and formulas/ under server/config/materialalchemy, and cases.json under server/config/devtool/bundles. Run each generated bundle in order on a dedicated server with a connected client.

Each trial stocks a vanilla stand, asks its normal Alchemy transaction to brew a validated formula, removes the actual finished item from Output and equips it on the player. The Toolkit drinks or throws that item. For repeatable recipient placement the probe steers the player's real thrown projectile back toward the player. Impact, effect delivery, cloud reapplication and consumption run through the installed game and mods. Fire tests start at 20 health and apply 10 incoming points of ordinary fire or lava. Healing tests start at 4 health.

Check a run with `python verify.py PROFILE SERVER_LOG`. Retain the verifier output alongside the original server and client logs, deployed config, mod identities and actual HUD screenshots. For mixed throws the capped player and nearby cow are both in range. These fixtures and the probe stay outside the shipped mod.

