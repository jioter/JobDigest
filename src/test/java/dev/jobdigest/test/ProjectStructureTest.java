package dev.jobdigest.test;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectStructureTest {
    private static final List<Path> JAVA_SOURCE_ROOTS = List.of(
            Path.of("src/main/java"),
            Path.of("src/test/java"));
    private static final Pattern PACKAGE_DECLARATION = Pattern.compile("(?m)^package\\s+([\\w.]+);\\s*$");

    @Test
    void javaPackagesMatchTheirSourceDirectories() throws IOException {
        for (Path sourceRoot : JAVA_SOURCE_ROOTS) {
            try (Stream<Path> paths = Files.walk(sourceRoot)) {
                for (Path javaFile : paths
                        .filter(Files::isRegularFile)
                        .filter(path -> path.toString().endsWith(".java"))
                        .toList()) {

                    Matcher packageDeclaration = PACKAGE_DECLARATION.matcher(Files.readString(javaFile));
                    assertTrue(packageDeclaration.find(), () -> "Missing package declaration: " + javaFile);

                    String expectedPackage = sourceRoot.relativize(javaFile.getParent()).toString()
                            .replace(File.separatorChar, '.');

                    assertEquals(expectedPackage, packageDeclaration.group(1),
                            () -> "Package does not match source path: " + javaFile);
                }
            }
        }
    }
}