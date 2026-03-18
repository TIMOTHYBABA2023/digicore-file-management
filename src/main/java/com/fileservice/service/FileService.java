package com.fileservice.service;

import com.fileservice.dto.GenericResponse;
import com.fileservice.model.FileRecord;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {

    GenericResponse upload(MultipartFile file);
    Resource download(String uuid);
    FileRecord getRecord(String uuid);
    GenericResponse getMetadata(String uuid);
    GenericResponse listAll();
    GenericResponse delete(String uuid);
}
