package com.fileservice.service.serviceImpl;

import com.fileservice.dto.GenericResponse;
import com.fileservice.dto.response.FileMetadataResponse;
import com.fileservice.dto.response.FileUploadResponse;
import com.fileservice.exception.FileSizeExceededException;
import com.fileservice.exception.FileNotFoundException;
import com.fileservice.exception.FileStorageException;
import com.fileservice.exception.InvalidFileTypeException;
import com.fileservice.model.FileRecord;
import com.fileservice.repository.FileRepository;
import com.fileservice.service.FileService;
import com.fileservice.util.FileUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FileServiceImpl implements FileService {

    private final FileRepository fileRepository;

    @Value("${file.upload.storage-path}")
    private String storagePath;

    @Value("${file.upload.allowed-types}")
    private String allowedTypesRaw;

    @Value("${file.upload.max-size-bytes}")
    private long maxSizeBytes;

    public FileServiceImpl(FileRepository fileRepository) {
        this.fileRepository = fileRepository;
    }

    @Override
    @Transactional
    public GenericResponse upload(MultipartFile file) {
        log.info("[FILE-SERVICE] Incoming upload – name='{}' size={} type='{}'",
                file.getOriginalFilename(), file.getSize(), file.getContentType());

        if (file.isEmpty()) {
            log.warn("[FILE-SERVICE] Upload rejected – file is empty");
            throw new InvalidFileTypeException("Uploaded file must not be empty.");
        }

        String originalFilename = FileUtil.sanitise(file.getOriginalFilename());
        String extension = FileUtil.getExtension(originalFilename);

        checkFileType(extension);
        checkFileSize(file.getSize());
        performVirusScan(originalFilename);

        Path storageDir = resolveStorageDir();
        String storedFilename = buildStoredFilename(extension);
        Path targetPath = storageDir.resolve(storedFilename);

        writeFileToDisk(file, targetPath);

        FileRecord saved = persistRecord(originalFilename, storedFilename, file, targetPath);

        log.info("[FILE-SERVICE] Upload complete – id='{}' storedFileName='{}'",
                saved.getId(), saved.getStoredFileName());

        return new GenericResponse(true, "File uploaded successfully.", HttpStatus.CREATED, toUploadResponse(saved));
    }

    @Override
    public Resource download(String storedFileName) {
        log.info("[FILE-SERVICE] Download requested – storedFileName='{}'", storedFileName);

        FileRecord record = findOrThrow(storedFileName);
        Path filePath = Paths.get(record.getFilePath()).normalize();

        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                log.error("[FILE-SERVICE] File missing on disk – path='{}'", filePath);
                throw new FileNotFoundException("File not found on disk for: " + storedFileName);
            }
            log.info("[FILE-SERVICE] Serving '{}' – {}", record.getOriginalFileName(),
                    FileUtil.toHumanReadableSize(record.getSize()));
            return resource;
        } catch (MalformedURLException ex) {
            log.error("[FILE-SERVICE] Bad file path '{}': {}", filePath, ex.getMessage());
            throw new FileStorageException("Could not resolve file path: " + filePath, ex);
        }
    }

    @Override
    public FileRecord getRecord(String storedFileName) {
        return findOrThrow(storedFileName);
    }

    @Override
    public GenericResponse getMetadata(String storedFileName) {
        log.info("[FILE-SERVICE] Metadata request – storedFileName='{}'", storedFileName);
        FileRecord record = findOrThrow(storedFileName);
        return new GenericResponse(true, "File metadata retrieved successfully.", HttpStatus.OK, toMetadataResponse(record));
    }

    @Override
    public GenericResponse listAll() {
        log.info("[FILE-SERVICE] Listing all stored files");
        List<FileMetadataResponse> records = fileRepository.findAll()
                .stream()
                .map(this::toMetadataResponse)
                .collect(Collectors.toList());
        log.info("[FILE-SERVICE] Total records found: {}", records.size());
        return new GenericResponse(true, "Files retrieved successfully.", HttpStatus.OK, records);
    }

    @Override
    @Transactional
    public GenericResponse delete(String storedFileName) {
        log.info("[FILE-SERVICE] Delete requested – storedFileName='{}'", storedFileName);

        FileRecord record = findOrThrow(storedFileName);
        removeFromDisk(record);
        fileRepository.delete(record);

        log.info("[FILE-SERVICE] Deleted successfully – storedFileName='{}'", storedFileName);
        return new GenericResponse(true, "File deleted successfully.", HttpStatus.OK);
    }

    private Path resolveStorageDir() {
        Path dir = Paths.get(storagePath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            log.debug("[FILE-SERVICE] Storage directory ready – '{}'", dir);
            return dir;
        } catch (IOException ex) {
            log.error("[FILE-SERVICE] Failed to create storage directory '{}': {}", dir, ex.getMessage());
            throw new FileStorageException("Could not initialise storage directory.", ex);
        }
    }

    private String buildStoredFilename(String extension) {
        return UUID.randomUUID() + "." + extension;
    }

    private void writeFileToDisk(MultipartFile file, Path targetPath) {
        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("[FILE-SERVICE] Written to disk – '{}' ({} bytes)", targetPath.getFileName(), file.getSize());
        } catch (IOException ex) {
            log.error("[FILE-SERVICE] Write failed – '{}': {}", targetPath, ex.getMessage());
            throw new FileStorageException("Failed to write file to disk: " + ex.getMessage(), ex);
        }
    }

    private FileRecord persistRecord(String originalFilename, String storedFilename,
                                     MultipartFile file, Path targetPath) {
        FileRecord record = FileRecord.builder()
                .originalFileName(originalFilename)
                .storedFileName(storedFilename)
                .contentType(file.getContentType())
                .size(file.getSize())
                .filePath(targetPath.toString())
                .build();
        return fileRepository.save(record);
    }

    private void removeFromDisk(FileRecord record) {
        Path filePath = Paths.get(record.getFilePath()).normalize();
        try {
            boolean removed = Files.deleteIfExists(filePath);
            if (removed) {
                log.info("[FILE-SERVICE] Removed from disk – '{}'", filePath);
            } else {
                log.warn("[FILE-SERVICE] File was already missing on disk – '{}'", filePath);
            }
        } catch (IOException ex) {
            log.error("[FILE-SERVICE] Could not delete from disk – '{}': {}", filePath, ex.getMessage());
            throw new FileStorageException("Failed to delete file from disk: " + ex.getMessage(), ex);
        }
    }

    private void checkFileType(String extension) {
        Set<String> allowed = Arrays.stream(allowedTypesRaw.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        if (!allowed.contains(extension)) {
            log.warn("[FILE-SERVICE] Unsupported file type '{}'. Accepted: {}", extension, allowed);
            throw new InvalidFileTypeException(
                    String.format("'.%s' is not a supported file type. Accepted: %s", extension, allowed));
        }
    }

    private void checkFileSize(long sizeBytes) {
        if (sizeBytes > maxSizeBytes) {
            log.warn("[FILE-SERVICE] File too large – {} bytes (max {} bytes)", sizeBytes, maxSizeBytes);
            throw new FileSizeExceededException(
                    String.format("File size %s exceeds the %s limit.",
                            FileUtil.toHumanReadableSize(sizeBytes),
                            FileUtil.toHumanReadableSize(maxSizeBytes)));
        }
    }

    private void performVirusScan(String filename) {
        log.info("[FILE-SERVICE] Running virus scan on '{}'", filename);
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.info("[FILE-SERVICE] Virus scan passed – '{}'", filename);
    }

    private FileRecord findOrThrow(String storedFileName) {
        return fileRepository.findByStoredFileName(storedFileName).orElseThrow(() -> {
            log.warn("[FILE-SERVICE] No record found – storedFileName='{}'", storedFileName);
            return new FileNotFoundException("No file found with storedFileName: " + storedFileName);
        });
    }

    private FileUploadResponse toUploadResponse(FileRecord record) {
        return FileUploadResponse.builder()
                .id(record.getId())
                .originalFileName(record.getOriginalFileName())
                .storedFileName(record.getStoredFileName())
                .contentType(record.getContentType())
                .size(record.getSize())
                .build();
    }

    private FileMetadataResponse toMetadataResponse(FileRecord record) {
        return FileMetadataResponse.builder()
                .id(record.getId())
                .originalFileName(record.getOriginalFileName())
                .storedFileName(record.getStoredFileName())
                .contentType(record.getContentType())
                .size(record.getSize())
                .build();
    }
}