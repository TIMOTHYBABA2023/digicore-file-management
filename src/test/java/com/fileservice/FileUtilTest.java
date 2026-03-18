package com.fileservice;

import com.fileservice.util.FileUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link FileUtil}.
 */
class FileUtilTest {

    // ─── getExtension ────────────────────────────────────────────────────────

    @ParameterizedTest(name = "filename={0} → extension={1}")
    @CsvSource({
            "document.pdf,  pdf",
            "image.PNG,     png",
            "photo.JPeG,    jpeg",
            "archive.tar.gz,gz",
            "no-extension,  ''"
    })
    @DisplayName("getExtension returns correct lower-case extension")
    void getExtension_variousInputs(String filename, String expected) {
        assertThat(FileUtil.getExtension(filename.trim())).isEqualTo(expected.trim());
    }

    @Test
    @DisplayName("getExtension with null returns empty string")
    void getExtension_null_returnsEmpty() {
        assertThat(FileUtil.getExtension(null)).isEmpty();
    }

    // ─── toHumanReadableSize ──────────────────────────────────────────────────

    @ParameterizedTest(name = "{0} bytes → {1}")
    @CsvSource({
            "512,        512 B",
            "1024,       1.0 KB",
            "2048,       2.0 KB",
            "1048576,    1.0 MB",
            "5242880,    5.0 MB",
            "1073741824, 1.0 GB"
    })
    @DisplayName("toHumanReadableSize converts bytes correctly")
    void toHumanReadableSize_variousInputs(long bytes, String expected) {
        assertThat(FileUtil.toHumanReadableSize(bytes)).isEqualTo(expected);
    }

    // ─── sanitise ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("sanitise strips path separators")
    void sanitise_pathSeparators_stripped() {
        assertThat(FileUtil.sanitise("../../etc/passwd")).isEqualTo(".._.._etc_passwd");
    }

    @Test
    @DisplayName("sanitise replaces spaces")
    void sanitise_spaces_replaced() {
        assertThat(FileUtil.sanitise("my file name.pdf")).isEqualTo("my_file_name.pdf");
    }

    @Test
    @DisplayName("sanitise with null returns 'unknown'")
    void sanitise_null_returnsUnknown() {
        assertThat(FileUtil.sanitise(null)).isEqualTo("unknown");
    }

    @Test
    @DisplayName("sanitise leaves normal filenames unchanged")
    void sanitise_normalFilename_unchanged() {
        assertThat(FileUtil.sanitise("invoice.pdf")).isEqualTo("invoice.pdf");
    }
}
