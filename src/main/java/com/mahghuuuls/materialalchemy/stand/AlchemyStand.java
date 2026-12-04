package com.mahghuuuls.materialalchemy.stand;

public interface AlchemyStand {
    /** Called from the vanilla block's removal hook even after the chunk replaced its block state. */
    void alchemyPrepareRemoval();
    boolean alchemyCanOpen();
    boolean alchemyBrew(com.mahghuuuls.materialalchemy.catalog.DrinkableFormula formula);
}
