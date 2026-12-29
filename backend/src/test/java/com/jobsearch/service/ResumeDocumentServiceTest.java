package com.jobsearch.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ResumeDocumentServiceTest {

    private final ResumeDocumentService service = new ResumeDocumentService();

    @Test
    void extractsPlainTextResume() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.txt",
                "text/plain",
                "Senior Java and Spring Boot engineer".getBytes(StandardCharsets.UTF_8)
        );
        String text = service.extractText(file);
        assertTrue(text.contains("Senior Java and Spring Boot engineer"));
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.extractText(file));
        assertEquals("Choose a non-empty resume file.", ex.getMessage());
    }

    @Test
    void rejectsOversizedFile() {
        byte[] oversized = new byte[(4 * 1024 * 1024) + 1];
        MockMultipartFile file = new MockMultipartFile("file", "huge.txt", "text/plain", oversized);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.extractText(file));
        assertEquals("File is too large. Upload a file no larger than 4 MB.", ex.getMessage());
    }

    @Test
    void rejectsUnsupportedFileType() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.html",
                "text/html",
                "<!DOCTYPE html><html><body><h1>Not a resume</h1></body></html>".getBytes(StandardCharsets.UTF_8)
        );
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.extractText(file));
        assertEquals("Unsupported file. Choose a PDF, DOCX, DOC, or TXT file.", ex.getMessage());
    }
}
