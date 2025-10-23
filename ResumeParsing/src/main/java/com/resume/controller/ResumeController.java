package com.resume.controller;

import com.resume.entity.Resume;
import com.resume.service.ResumeService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @GetMapping("/all")
    public ResponseEntity<List<Resume>> getAllResumes() {
        return ResponseEntity.ok(resumeService.getAllResumes());
    }

    // Get all resumes for vendor
    @GetMapping("/vendor/{vendorId}")
    public List<Resume> getResumesByVendor(@PathVariable String vendorId) {
        return resumeService.getResumesByVendor(vendorId);
    }

    // Get resume by ID (vendor-specific)
    @GetMapping("/{id}/vendor/{vendorId}")
    public ResponseEntity<Resume> getResumeById(@PathVariable Long id, @PathVariable String vendorId) {
        return resumeService.getResumeById(id, vendorId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    // Update resume (vendor-specific)
    @PutMapping("/{id}/vendor/{vendorId}")
    public ResponseEntity<Resume> updateResume(@PathVariable Long id,
                                               @PathVariable String vendorId,
                                               @RequestBody Resume resume) {
        try {
            Resume updated = resumeService.updateResume(id, vendorId, resume);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    // Delete resume (vendor-specific)
    @DeleteMapping("/{id}/vendor/{vendorId}")
    public ResponseEntity<Void> deleteResume(@PathVariable Long id, @PathVariable String vendorId) {
        try {
            resumeService.deleteResume(id, vendorId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping("/{id}/vendor/{vendorId}/download")
    public ResponseEntity<FileSystemResource> downloadResume(@PathVariable Long id,
                                                             @PathVariable String vendorId,
                                                             @RequestParam(defaultValue = "open") String mode) {
        Optional<Resume> optionalResume = resumeService.getResumeById(id, vendorId);

        if (optionalResume.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        Resume resume = optionalResume.get();
        File file = new File(resume.getAttachmentPath());

        if (!file.exists()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        FileSystemResource resource = new FileSystemResource(file);

        // Detect file MIME type dynamically
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            String mimeType = Files.probeContentType(file.toPath());
            if (mimeType != null) {
                mediaType = MediaType.parseMediaType(mimeType);
            }
        } catch (IOException ignored) {}

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);

        // inline → open in browser, attachment → force download
        ContentDisposition disposition = ContentDisposition.builder(
                mode.equalsIgnoreCase("download") ? "attachment" : "inline"
        ).filename(file.getName()).build();

        headers.setContentDisposition(disposition);

        return new ResponseEntity<>(resource, headers, HttpStatus.OK);
    }

}
