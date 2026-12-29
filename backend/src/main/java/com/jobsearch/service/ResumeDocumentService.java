package com.jobsearch.service;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Set;

/** Parses only supported, bounded documents without retaining the resume. */
@Service
public class ResumeDocumentService {
    private static final long MAX_BYTES = 4L * 1024 * 1024;
    private static final Set<String> TYPES = Set.of("application/pdf", "text/plain",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/msword");
    private final Tika tika = new Tika();

    public String extractText(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Choose a non-empty resume file.");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("File is too large. Upload a file no larger than 4 MB.");
        byte[] bytes = file.getBytes();
        String type = tika.detect(bytes);
        if (!TYPES.contains(type)) throw new IllegalArgumentException("Unsupported file. Choose a PDF, DOCX, DOC, or TXT file.");
        String text;
        try (var input = new ByteArrayInputStream(bytes)) {
            text = tika.parseToString(input);
        } catch (Exception e) {
            throw new IllegalArgumentException("We could not read this file. Try another file or paste your resume text.");
        }
        if (text == null || text.isBlank()) throw new IllegalArgumentException("No readable text was found. Try another file or paste your resume text.");
        return text;
    }
}
