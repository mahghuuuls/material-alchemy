# Drinkable party batch

Copy all JSON files in formulas/ into the server's config/materialalchemy/formulas directory and restart. The fixture supplies Fire Resistance I for 3:00 and yields three ordinary drinkable potions. Swiftness and Night Vision test the affordable list and the full Recipes list. The success sound is emitted once after committing a batch, and Output holds the bottles. Keep this directory out of the production resources.

Install verification/toolkit/party.json into config/devtool/bundles. Run party_batch, party_ingredient, party_bottle and party_space in a disposable flat world with cheats. The bundles use the stand at (10,4,12), clear the test player's inventory, and capture the Brew and Recipes screens.

To exercise server-side refusals in a separate Forge development world, build the verification-only mod with gradlew partyProbeJar -I verification/party/probe.gradle. Place build/party-probe/party-probe-dev.jar in the test client's mods folder, and probes.json in config/devtool/bundles. After party_batch, run probe_ingredient, probe_bottle, probe_space, and probe_replay. Each rejection compares the complete stand NBT before and after the actual confirmation. The final bundle also checks replay with another batch affordable and collection after the stand is locked.
