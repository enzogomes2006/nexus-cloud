package br.com.nexus;

import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FileControllerTest {
    MockMvc api;

    @BeforeEach
    void setup(@TempDir Path folder) throws Exception {
        var storage = new FileStorage(folder.toString());
        api = MockMvcBuilders.standaloneSetup(new FileController(storage)).build();
    }

    String send(byte[] bytes) throws Exception {
        var file = new MockMultipartFile("file", "teste.bin", "application/octet-stream", bytes);
        return api.perform(multipart("/api/files").file(file))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isString())
                .andReturn().getResponse().getHeader("Location");
    }

    @Test
    void sameNameKeepsBothContents() throws Exception {
        byte[] original = {0, 1, -1};
        String first = send(original);
        String second = send(new byte[]{42});
        assertNotEquals(first, second);
        api.perform(get(first)).andExpect(status().isOk()).andExpect(content().bytes(original));
        api.perform(get(second)).andExpect(content().bytes(new byte[]{42}));
    }

    @Test
    void emptyUploadIsRejected() throws Exception {
        api.perform(multipart("/api/files").file("file", new byte[0]))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdReturns404() throws Exception {
        api.perform(get("/api/files/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }
}
