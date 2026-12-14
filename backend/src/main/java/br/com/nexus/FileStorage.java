package br.com.nexus;

import java.io.*;
import java.nio.file.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FileStorage {
    private final Path root;

    public FileStorage(@Value("${nexus.storage}") String directory) throws IOException {
        root = Files.createDirectories(Path.of(directory));
    }

    public UUID save(InputStream input) throws IOException {
        // O nome enviado pelo usuário nunca define o caminho no disco.
        UUID id = UUID.randomUUID();
        Path temp = Files.createTempFile(root, "upload-", ".part");
        try {
            Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, root.resolve(id.toString()));
            return id;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public Path locate(UUID id) {
        return root.resolve(id.toString());
    }
}
