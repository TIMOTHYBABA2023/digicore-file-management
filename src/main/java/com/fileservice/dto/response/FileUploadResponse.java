package com.fileservice.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Details of the successfully uploaded file")
public class FileUploadResponse {

    @Schema(description = "Internal database ID", example = "1")
    private Long id;

    @Schema(description = "Public stored file mane used for download and lookup", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6.jpeg")
    private String storedFileName;

    @Schema(description = "Original filename provided by the client", example = "invoice.pdf")
    private String originalFileName;

    @Schema(description = "Content type of the file", example = "application/pdf")
    private String contentType;

    @Schema(description = "File size in bytes", example = "204800")
    private Long size;

    @Schema(description = "Human-readable file size", example = "200.0 KB")
    private String humanReadableSize;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "Timestamp of when the file was uploaded", example = "2024-06-01 14:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "Download URL for this file", example = "/files/3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private String downloadUrl;
}