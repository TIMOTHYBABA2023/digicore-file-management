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
@Schema(description = "File metadata")
public class FileMetadataResponse {

    @Schema(description = "Internal database ID", example = "1")
    private Long id;

    @Schema(description = "Stored filename", example = "abty-cghg-pisd.png")
    private String storedFileName;

    @Schema(description = "Original filename", example = "photo.png")
    private String originalFileName;

    @Schema(description = "Content type", example = "image/png")
    private String contentType;

    @Schema(description = "File size in bytes", example = "51200")
    private Long size;

    @Schema(description = "Human-readable file size", example = "50.0 KB")
    private String humanReadableSize;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "Upload timestamp")
    private LocalDateTime createdAt;
}