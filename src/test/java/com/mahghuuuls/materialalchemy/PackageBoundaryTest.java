package com.mahghuuuls.materialalchemy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class PackageBoundaryTest {
    @Test
    void commonAndDomainPackagesRespectTheirImportBoundaries() throws Exception {
        Path root = Paths.get("src/main/java/com/mahghuuuls/materialalchemy");
        try (Stream<Path> paths = Files.walk(root)) {
            List<Path> sources = paths.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
            assertFalse(sources.isEmpty());
            for (Path source : sources) {
                Path relative = root.relativize(source);
                String area = relative.getName(0).toString();
                if (area.equals("client")) continue;
                for (String line : Files.readAllLines(source)) {
                    String statement = line.trim();
                    if (!statement.startsWith("import ")) continue;
                    assertFalse(statement.contains(".client."), source + " " + statement);
                    if (area.matches("catalog|potion|brewing")) {
                        assertFalse(statement.matches(".*\\.materialalchemy\\.(network|container|stand|mixin)\\..*"), source + " " + statement);
                    }
                }
            }
        }
    }
}
