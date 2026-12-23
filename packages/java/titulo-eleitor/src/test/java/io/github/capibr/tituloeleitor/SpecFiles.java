package io.github.capibr.tituloeleitor;

import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Finds the shared {@code spec/} files of the repository. */
final class SpecFiles {
    private SpecFiles() {}

    /**
     * Walks up from {@code start} to the nearest {@code spec/<file>}. A fixed relative path breaks
     * when the tests run from another directory (PIT, an IDE).
     */
    static Path find(Path start, String file) throws FileNotFoundException {
        for (Path dir = start.toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("spec").resolve(file);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        throw new FileNotFoundException("spec/" + file + " not found above " + start);
    }

    static Path find(String file) throws FileNotFoundException {
        return find(Path.of(""), file);
    }
}
