package br.com.nexus;

import java.io.*;
import java.net.URI;
import java.util.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/files")
public class FileController {
    private final FileStorage storage;

    public FileController(FileStorage storage) {
        this.storage = storage;
    }

    @PostMapping
    public ResponseEntity<Map<String, UUID>> upload(@RequestParam("file") MultipartFile file)
            throws IOException {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try (InputStream input = file.getInputStream()) {
            UUID id = storage.save(input);
            return ResponseEntity.created(URI.create("/api/files/" + id))
                    .body(Map.of("id", id));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileSystemResource> download(@PathVariable UUID id) {
        var resource = new FileSystemResource(storage.locate(id));
        if (!resource.isReadable()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + id + ".bin")
                .body(resource);
    }
}
