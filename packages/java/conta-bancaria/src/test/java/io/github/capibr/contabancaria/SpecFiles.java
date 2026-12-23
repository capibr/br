package io.github.capibr.contabancaria;

import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Encontra os arquivos compartilhados de {@code spec/} do repositório. */
final class SpecFiles {
    private SpecFiles() {}

    /**
     * Sobe a partir de {@code start} até o {@code spec/<file>} mais próximo. Um caminho relativo
     * fixo quebra quando os testes rodam de outro diretório (PIT, uma IDE).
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
