package com.mahghuuuls.materialalchemy.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EffectDirectoryTest {
    @Test void searchesTranslatedNamesAndReadableRegistryPaths() {
        String id = "potioncore:slow_fall";
        assertTrue(EffectDirectory.matches("Slowfall", id, "slowf"));
        assertTrue(EffectDirectory.matches("Slowfall", id, "slow fall"));
        assertFalse(EffectDirectory.matches("Slowfall", id, "speed"));
    }
}
