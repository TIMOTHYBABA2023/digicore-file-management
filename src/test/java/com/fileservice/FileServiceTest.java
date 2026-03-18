package com.fileservice;

import com.fileservice.dto.GenericResponse;
import com.fileservice.dto.response.FileMetadataResponse;
import com.fileservice.dto.response.FileUploadResponse;
import com.fileservice.exception.FileSizeExceededException;
import com.fileservice.exception.FileNotFoundException;
import com.fileservice.exception.InvalidFileTypeException;
import com.fileservice.model.FileRecord;
import com.fileservice.repository.FileRepository;
import com.fileservice.service.serviceImpl.FileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    @InjectMocks
    private FileServiceImpl fileService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fileService, "storagePath", System.getProperty("java.io.tmpdir") + "/test-uploads");
        ReflectionTestUtils.setField(fileService, "allowedTypesRaw", "jpg,jpeg,png,pdf");
        ReflectionTestUtils.setField(fileService, "maxSizeBytes", 5_242_880L);
    }

    @Test
    @DisplayName("Upload valid PDF – response contains all five spec fields, storedFileName is UUID-based")
    void upload_validPdf_returnsGenericResponse() {
        byte[] content = "dummy-pdf-content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.pdf", "application/pdf", content);

        FileRecord saved = FileRecord.builder()
                .originalFileName("test.pdf")
                .storedFileName("3fa85f64-5717-4562-b3fc-2c963f66afa6.pdf")
                .contentType("application/pdf")
                .size((long) content.length)
                .filePath(System.getProperty("java.io.tmpdir") + "/test-uploads/3fa85f64-5717-4562-b3fc-2c963f66afa6.pdf")
                .build();
        ReflectionTestUtils.setField(saved, "id", 1L);
        ReflectionTestUtils.setField(saved, "createdAt", LocalDateTime.now());

        when(fileRepository.save(any(FileRecord.class))).thenReturn(saved);

        GenericResponse response = fileService.upload(file);
        FileUploadResponse data = (FileUploadResponse) response.getData();

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getMessage()).isEqualTo("File uploaded successfully.");
        assertThat(data.getId()).isEqualTo(1L);
        assertThat(data.getOriginalFileName()).isEqualTo("test.pdf");
        assertThat(data.getStoredFileName()).isEqualTo("3fa85f64-5717-4562-b3fc-2c963f66afa6.pdf");
        assertThat(data.getContentType()).isEqualTo("application/pdf");
        assertThat(data.getSize()).isEqualTo((long) content.length);
        assertThat(data.getStoredFileName()).matches("^[a-f0-9\\-]{36}\\.pdf$");
        verify(fileRepository, times(1)).save(any(FileRecord.class));
    }

    @Test
    @DisplayName("Upload valid PNG – storedFileName carries .png extension")
    void upload_validPng_returnsGenericResponse() {
        byte[] content = new byte[100];
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", content);

        FileRecord saved = FileRecord.builder()
                .originalFileName("photo.png")
                .storedFileName("abc-uuid-456.png")
                .contentType("image/png")
                .size((long) content.length)
                .filePath(System.getProperty("java.io.tmpdir") + "/test-uploads/abc-uuid-456.png")
                .build();
        ReflectionTestUtils.setField(saved, "id", 2L);
        ReflectionTestUtils.setField(saved, "createdAt", LocalDateTime.now());

        when(fileRepository.save(any(FileRecord.class))).thenReturn(saved);

        GenericResponse response = fileService.upload(file);
        FileUploadResponse data = (FileUploadResponse) response.getData();

        assertThat(response.isSuccess()).isTrue();
        assertThat(data.getOriginalFileName()).isEqualTo("photo.png");
        assertThat(data.getStoredFileName()).endsWith(".png");
    }

    @Test
    @DisplayName("Upload with disallowed extension – throws InvalidFileTypeException")
    void upload_invalidFileType_throwsException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "virus.exe", "application/octet-stream", "data".getBytes());

        assertThatThrownBy(() -> fileService.upload(file))
                .isInstanceOf(InvalidFileTypeException.class)
                .hasMessageContaining("exe");
    }

    @Test
    @DisplayName("Upload file exceeding 5 MB – throws FileSizeExceededException")
    void upload_fileTooLarge_throwsException() {
        byte[] oversized = new byte[6 * 1024 * 1024];
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.pdf", "application/pdf", oversized);

        assertThatThrownBy(() -> fileService.upload(file))
                .isInstanceOf(FileSizeExceededException.class)
                .hasMessageContaining("limit");
    }

    @Test
    @DisplayName("Upload empty file – throws InvalidFileTypeException")
    void upload_emptyFile_throwsException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> fileService.upload(file))
                .isInstanceOf(InvalidFileTypeException.class)
                .hasMessageContaining("empty");
    }

    @Test
    @DisplayName("Upload .docx file – throws InvalidFileTypeException")
    void upload_docxFile_throwsException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "content".getBytes());

        assertThatThrownBy(() -> fileService.upload(file))
                .isInstanceOf(InvalidFileTypeException.class)
                .hasMessageContaining("docx");
    }

    @Test
    @DisplayName("getMetadata with valid storedFileName – response contains all five spec fields")
    void getMetadata_validStoredFileName_returnsGenericResponse() {
        FileRecord record = FileRecord.builder()
                .originalFileName("doc.pdf")
                .storedFileName("xyz-789.pdf")
                .contentType("application/pdf")
                .size(2048L)
                .filePath("/tmp/xyz-789.pdf")
                .build();
        ReflectionTestUtils.setField(record, "id", 3L);
        ReflectionTestUtils.setField(record, "createdAt", LocalDateTime.now());

        when(fileRepository.findByStoredFileName("xyz-789.pdf")).thenReturn(Optional.of(record));

        GenericResponse response = fileService.getMetadata("xyz-789.pdf");
        FileMetadataResponse data = (FileMetadataResponse) response.getData();

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.OK);
        assertThat(data.getId()).isEqualTo(3L);
        assertThat(data.getOriginalFileName()).isEqualTo("doc.pdf");
        assertThat(data.getStoredFileName()).isEqualTo("xyz-789.pdf");
        assertThat(data.getContentType()).isEqualTo("application/pdf");
        assertThat(data.getSize()).isEqualTo(2048L);
    }

    @Test
    @DisplayName("getMetadata with unknown storedFileName – throws FileNotFoundException")
    void getMetadata_unknownStoredFileName_throwsNotFound() {
        when(fileRepository.findByStoredFileName("no-such-file.pdf")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fileService.getMetadata("no-such-file.pdf"))
                .isInstanceOf(FileNotFoundException.class)
                .hasMessageContaining("no-such-file.pdf");
    }

    @Test
    @DisplayName("listAll – returns list with correct storedFileName and originalFileName per record")
    void listAll_returnsGenericResponseWithList() {
        FileRecord r1 = FileRecord.builder()
                .originalFileName("a.jpg")
                .storedFileName("uuid-1.jpg")
                .contentType("image/jpeg")
                .size(100L)
                .filePath("/tmp/uuid-1.jpg")
                .build();
        ReflectionTestUtils.setField(r1, "id", 1L);

        FileRecord r2 = FileRecord.builder()
                .originalFileName("b.png")
                .storedFileName("uuid-2.png")
                .contentType("image/png")
                .size(200L)
                .filePath("/tmp/uuid-2.png")
                .build();
        ReflectionTestUtils.setField(r2, "id", 2L);

        when(fileRepository.findAll()).thenReturn(List.of(r1, r2));

        GenericResponse response = fileService.listAll();

        @SuppressWarnings("unchecked")
        List<FileMetadataResponse> data = (List<FileMetadataResponse>) response.getData();

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.OK);
        assertThat(data).hasSize(2);
        assertThat(data).extracting("storedFileName").containsExactly("uuid-1.jpg", "uuid-2.png");
        assertThat(data).extracting("originalFileName").containsExactly("a.jpg", "b.png");
    }

    @Test
    @DisplayName("delete with unknown storedFileName – throws FileNotFoundException")
    void delete_unknownStoredFileName_throwsNotFound() {
        when(fileRepository.findByStoredFileName("ghost-file.pdf")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fileService.delete("ghost-file.pdf"))
                .isInstanceOf(FileNotFoundException.class)
                .hasMessageContaining("ghost-file.pdf");
    }

    @Test
    @DisplayName("delete with valid storedFileName – confirms deletion and removes from repo")
    void delete_validStoredFileName_returnsSuccessResponse() throws Exception {
        String tmpPath = System.getProperty("java.io.tmpdir") + "/test-uploads/del-uuid-001.pdf";
        java.nio.file.Path path = java.nio.file.Paths.get(tmpPath);
        java.nio.file.Files.createDirectories(path.getParent());
        java.nio.file.Files.write(path, "content".getBytes());

        FileRecord record = FileRecord.builder()
                .originalFileName("original.pdf")
                .storedFileName("del-uuid-001.pdf")
                .contentType("application/pdf")
                .size(7L)
                .filePath(tmpPath)
                .build();
        ReflectionTestUtils.setField(record, "id", 10L);

        when(fileRepository.findByStoredFileName("del-uuid-001.pdf")).thenReturn(Optional.of(record));

        GenericResponse response = fileService.delete("del-uuid-001.pdf");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.OK);
        assertThat(response.getMessage()).isEqualTo("File deleted successfully.");
        verify(fileRepository, times(1)).delete(record);
    }
}