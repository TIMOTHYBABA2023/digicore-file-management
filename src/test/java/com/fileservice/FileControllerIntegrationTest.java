package com.fileservice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for {@link com.fileservice.controller.FileController}.
 *
 * <p>Spins up the full Spring context with an embedded H2 database and
 * performs real HTTP calls via {@link MockMvc}. Each test class gets a
 * fresh application context ({@code @DirtiesContext}) to avoid state leakage.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class FileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // ─── POST /files/upload ──────────────────────────────────────────────────

    @Test
    @DisplayName("POST /files/upload with valid PDF – returns 201 with body")
    void upload_validPdf_returns201() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "sample.pdf", "application/pdf", "PDF content".getBytes());

        mockMvc.perform(multipart("/files/upload").file(file))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.originalFileName").value("sample.pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.downloadUrl").value(startsWith("/files/")));
    }

    @Test
    @DisplayName("POST /files/upload with valid JPG – returns 201")
    void upload_validJpg_returns201() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", "JPEG-bytes".getBytes());

        mockMvc.perform(multipart("/files/upload").file(file))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFileName").value("photo.jpg"));
    }

    @Test
    @DisplayName("POST /files/upload with invalid type (.exe) – returns 415")
    void upload_invalidType_returns415() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "virus.exe", "application/octet-stream", "bad".getBytes());

        mockMvc.perform(multipart("/files/upload").file(file))
                .andDo(print())
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("INVALID_FILE_TYPE"))
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    @DisplayName("POST /files/upload with oversized file – returns 413")
    void upload_oversizedFile_returns413() throws Exception {
        byte[] oversized = new byte[6 * 1024 * 1024]; // 6 MB
        MockMultipartFile file = new MockMultipartFile(
                "file", "huge.pdf", "application/pdf", oversized);

        mockMvc.perform(multipart("/files/upload").file(file))
                .andDo(print())
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.error").value("FILE_SIZE_EXCEEDED"));
    }

    @Test
    @DisplayName("POST /files/upload with empty file – returns 415")
    void upload_emptyFile_returns415() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);

        mockMvc.perform(multipart("/files/upload").file(file))
                .andDo(print())
                .andExpect(status().isUnsupportedMediaType());
    }

    // ─── GET /files/{id} ─────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /files/{id} with valid ID – returns 200 with file content")
    void download_existingFile_returns200() throws Exception {
        // First upload
        MockMultipartFile file = new MockMultipartFile(
                "file", "download-test.pdf", "application/pdf", "Hello PDF".getBytes());

        MvcResult uploadResult = mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(status().isCreated())
                .andReturn();

        String responseBody = uploadResult.getResponse().getContentAsString();
        String id = extractId(responseBody);

        // Then download
        mockMvc.perform(get("/files/" + id))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("download-test.pdf")));
    }

    @Test
    @DisplayName("GET /files/{id} with unknown ID – returns 404")
    void download_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/files/00000000-0000-0000-0000-000000000000"))
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("FILE_NOT_FOUND"));
    }

    // ─── GET /files/{id}/metadata ─────────────────────────────────────────────

    @Test
    @DisplayName("GET /files/{id}/metadata – returns 200 with metadata JSON")
    void metadata_existingFile_returns200() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "meta-test.png", "image/png", "PNG data".getBytes());

        MvcResult upload = mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(status().isCreated())
                .andReturn();

        String id = extractId(upload.getResponse().getContentAsString());

        mockMvc.perform(get("/files/" + id + "/metadata"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.originalFileName").value("meta-test.png"))
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.humanReadableSize").isNotEmpty());
    }

    // ─── GET /files ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /files – returns 200 with list of uploaded files")
    void listAll_afterUploads_returnsList() throws Exception {
        // Upload two files
        for (String name : new String[]{"a.pdf", "b.png"}) {
            String ct = name.endsWith(".pdf") ? "application/pdf" : "image/png";
            MockMultipartFile f = new MockMultipartFile("file", name, ct, "data".getBytes());
            mockMvc.perform(multipart("/files/upload").file(f))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/files"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    // ─── DELETE /files/{id} ───────────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /files/{id} with valid ID – returns 204")
    void delete_existingFile_returns204() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "to-delete.pdf", "application/pdf", "bye".getBytes());

        MvcResult upload = mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(status().isCreated())
                .andReturn();

        String id = extractId(upload.getResponse().getContentAsString());

        mockMvc.perform(delete("/files/" + id))
                .andDo(print())
                .andExpect(status().isNoContent());

        // Confirm it's gone
        mockMvc.perform(get("/files/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /files/{id} with unknown ID – returns 404")
    void delete_unknownId_returns404() throws Exception {
        mockMvc.perform(delete("/files/non-existent-id"))
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("FILE_NOT_FOUND"));
    }

    // ─── Helper ──────────────────────────────────────────────────────────────

    /**
     * Extracts the {@code id} field from a raw JSON string without pulling in an extra library.
     */
    private String extractId(String json) {
        // Pattern: "id":"<value>"
        int start = json.indexOf("\"id\":\"") + 6;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
