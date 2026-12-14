package hei.school;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * The dependencies point to the business: web and infrastructure know the application, the application knows the
 * domain, the domain knows nothing. The test reads the imports of the sources, so a wrong arrow breaks the build.
 */
class DependencyDirectionTest {

    private static final Path SOURCES = Path.of("src/main/java/hei/school");

    private static List<String> importsOf(String layer) throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES.resolve(layer))) {
            return files.filter(path -> path.toString().endsWith(".java"))
                    .flatMap(path -> importLines(path).stream())
                    .toList();
        }
    }

    private static List<String> importsOfTheWebLayer() throws IOException {
        try (Stream<Path> files = Files.list(SOURCES)) {
            return files.filter(path -> path.toString().endsWith(".java"))
                    .flatMap(path -> importLines(path).stream())
                    .toList();
        }
    }

    private static List<String> importLines(Path file) {
        try {
            return Files.readAllLines(file).stream()
                    .filter(line -> line.startsWith("import "))
                    .map(line -> line.substring("import ".length(), line.length() - 1))
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
    }

    @Test
    void theDomainImportsOnlyTheJavaLibrary() throws IOException {
        assertThat(importsOf("domain")).allMatch(name -> name.startsWith("java."));
    }

    @Test
    void theApplicationKnowsOnlyTheDomainItselfAndTheServiceAnnotation() throws IOException {
        assertThat(importsOf("application")).allMatch(name -> name.startsWith("java.")
                || name.startsWith("hei.school.application.")
                || name.startsWith("hei.school.domain.")
                || name.equals("org.springframework.stereotype.Service")
                || name.startsWith("org.slf4j."));
    }

    @Test
    void theInfrastructureKnowsOnlyTheApplicationAndTheDomain() throws IOException {
        assertThat(importsOf("infrastructure"))
                .noneMatch(name -> name.startsWith("hei.school.")
                        && !name.startsWith("hei.school.application.")
                        && !name.startsWith("hei.school.domain.")
                        && !name.startsWith("hei.school.infrastructure."));
    }

    @Test
    void theWebLayerNeverTouchesTheInfrastructureNorTheDatabaseNorTheMailServer() throws IOException {
        assertThat(importsOfTheWebLayer()).noneMatch(name -> name.startsWith("hei.school.infrastructure.")
                || name.startsWith("org.springframework.jdbc.")
                || name.startsWith("org.springframework.mail."));
    }
}
