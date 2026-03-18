package com.fileservice.repository;

import com.fileservice.model.FileRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<FileRecord, String> {

    Optional<FileRecord> findByUuid(String uuid);

    Optional<FileRecord> findByStoredFileName(String storedFileName);
}
