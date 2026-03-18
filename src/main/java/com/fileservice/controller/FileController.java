package com.fileservice.controller;

import com.fileservice.dto.ErrorResponse;
import com.fileservice.dto.GenericResponse;
import com.fileservice.dto.response.FileMetadataResponse;
import com.fileservice.dto.response.FileUploadResponse;
import com.fileservice.model.FileRecord;
import com.fileservice.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/files")
@Tag(name = "File Management", description = "Endpoints for uploading, downloading, listing, and deleting files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @Operation(
            summary = "Upload a file",
            description = "Accepts multipart/form-data. Allowed types: jpg, jpeg, png, pdf. Maximum size: 5 MB."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "File uploaded successfully",
                    content = @Content(schema = @Schema(implementation = FileUploadResponse.class))),
            @ApiResponse(responseCode = "415", description = "Unsupported file type",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "413", description = "File size exceeds 5 MB",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GenericResponse> upload(
            @Parameter(description = "File to upload (jpg, jpeg, png, pdf – max 5 MB)", required = true)
            @RequestParam("file") MultipartFile file) {

        GenericResponse response = fileService.upload(file);
        return ResponseEntity.status(response.getHttpStatus()).body(response);
    }

    @Operation(
            summary = "Download a file by UUID",
            description = "Returns the raw binary file with Content-Type and Content-Disposition headers set correctly."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "File stream returned successfully"),
            @ApiResponse(responseCode = "404", description = "File not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{uuid}")
    public ResponseEntity<Resource> download(
            @Parameter(description = "Unique file identifier (UUID)", required = true)
            @PathVariable String uuid) {

        Resource resource = fileService.download(uuid);
        FileRecord record = fileService.getRecord(uuid);

        String contentType = record.getContentType() != null
                ? record.getContentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + record.getOriginalFileName() + "\"")
                .body(resource);
    }

    @Operation(
            summary = "Get file metadata by UUID",
            description = "Returns metadata about the file (no binary payload)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Metadata returned",
                    content = @Content(schema = @Schema(implementation = FileMetadataResponse.class))),
            @ApiResponse(responseCode = "404", description = "File not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{uuid}/metadata")
    public ResponseEntity<GenericResponse> metadata(
            @Parameter(description = "Unique file identifier (UUID)", required = true)
            @PathVariable String uuid) {

        GenericResponse response = fileService.getMetadata(uuid);
        return ResponseEntity.status(response.getHttpStatus()).body(response);
    }

    @Operation(
            summary = "List all uploaded files",
            description = "Returns metadata for every file currently stored in the system."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "File list returned",
                    content = @Content(schema = @Schema(implementation = List.class)))
    })
    @GetMapping
    public ResponseEntity<GenericResponse> listAll() {
        GenericResponse response = fileService.listAll();
        return ResponseEntity.status(response.getHttpStatus()).body(response);
    }

    @Operation(
            summary = "Delete a file by UUID",
            description = "Removes the file from disk and its metadata record from the database."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "File deleted successfully"),
            @ApiResponse(responseCode = "404", description = "File not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{uuid}")
    public ResponseEntity<GenericResponse> delete(
            @Parameter(description = "Unique file identifier (UUID)", required = true)
            @PathVariable String uuid) {

        GenericResponse response = fileService.delete(uuid);
        return ResponseEntity.status(response.getHttpStatus()).body(response);
    }
}
