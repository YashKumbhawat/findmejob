package com.findmejob.service;

import com.findmejob.config.ResumeProperties;
import com.findmejob.dto.ResumeSkillsResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Extracts text from an uploaded PDF resume and keyword-matches it against a configured
 * skills dictionary. This is intentionally rule-based (simple substring matching), not
 * ML-based NLP/NER - a deliberate scope cut for this project, called out here as a clear
 * "future improvement" area (e.g. a proper resume parser or an embedding-based skill
 * extractor) rather than something attempted half-heartedly.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeProperties resumeProperties;

    public ResumeSkillsResponse extractSuggestedSkills(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Resume file must not be empty");
        }

        Path storedPath = storeFile(file);
        String text = extractText(storedPath);
        String lowerText = text.toLowerCase();

        List<String> matched = new ArrayList<>();
        for (String skill : resumeProperties.skillsDictionary().split(",")) {
            String trimmed = skill.trim();
            if (!trimmed.isEmpty() && lowerText.contains(trimmed.toLowerCase())) {
                matched.add(trimmed);
            }
        }

        return new ResumeSkillsResponse(matched);
    }

    private Path storeFile(MultipartFile file) {
        try {
            Path uploadDir = Path.of(resumeProperties.uploadDir());
            Files.createDirectories(uploadDir);

            String safeName = Instant.now().toEpochMilli() + "_" + sanitize(file.getOriginalFilename());
            Path target = uploadDir.resolve(safeName);
            file.transferTo(target);
            return target;
        } catch (IOException e) {
            log.error("Failed to store resume file", e);
            throw new IllegalStateException("Could not store resume file", e);
        }
    }

    private String extractText(Path pdfPath) {
        try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (IOException e) {
            log.error("Failed to extract text from resume PDF", e);
            throw new IllegalStateException("Could not read resume PDF", e);
        }
    }

    private String sanitize(String filename) {
        if (filename == null || filename.isBlank()) {
            return "resume.pdf";
        }
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
