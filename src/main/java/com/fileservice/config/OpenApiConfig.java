package com.fileservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fileUploadOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Timothy's File Management API")
                        .version("1.0.0")
                        .description("""
                                A Spring Boot 3 REST API for managing file uploads and retrievals.
                                
                                **Supported Operations**
                                - Upload a file and receive a unique `storedFileName` for future access
                                - Download a file by its `storedFileName`
                                - Fetch file metadata (id, originalFileName, storedFileName, contentType, size)
                                - List all files currently in the system
                                - Delete a file by its `storedFileName`
                                
                                **Constraints**
                                - Accepted formats: JPG, JPEG, PNG, PDF
                                - Maximum file size: 5 MB
                                
                                **Storage**
                                Binary files are written to local disk using a UUID-based filename.
                                File metadata is persisted in an H2 in-memory database.
                                """)
                )
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Timothy's Local Dev Server")
                ));
    }
}