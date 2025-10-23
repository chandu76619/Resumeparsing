package com.resume.controller;

import com.resume.entity.Resume;
import com.resume.service.ResumeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;

import java.io.File;
import java.nio.file.Files;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ResumeControllerTest {

    @Mock
    private ResumeService resumeService;

    @InjectMocks
    private ResumeController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // ------------------ Get All Resumes ------------------
    @Test
    void testGetAllResumes() {
        Resume r1 = new Resume();
        Resume r2 = new Resume();
        when(resumeService.getAllResumes()).thenReturn(List.of(r1, r2));

        ResponseEntity<List<Resume>> response = controller.getAllResumes();

        assertEquals(2, response.getBody().size());
        verify(resumeService, times(1)).getAllResumes();
    }

    // ------------------ Get Resumes by Vendor ------------------
    @Test
    void testGetResumesByVendor() {
        Resume r1 = new Resume();
        Resume r2 = new Resume();
        when(resumeService.getResumesByVendor("vendor1")).thenReturn(List.of(r1, r2));

        List<Resume> resumes = controller.getResumesByVendor("vendor1");

        assertEquals(2, resumes.size());
        verify(resumeService, times(1)).getResumesByVendor("vendor1");
    }

    // ------------------ Get Resume by ID ------------------
    @Test
    void testGetResumeById_Found() {
        Resume r = new Resume();
        when(resumeService.getResumeById(1L, "vendor1")).thenReturn(Optional.of(r));

        ResponseEntity<Resume> response = controller.getResumeById(1L, "vendor1");

        assertEquals(r, response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void testGetResumeById_NotFound() {
        when(resumeService.getResumeById(1L, "vendor1")).thenReturn(Optional.empty());

        ResponseEntity<Resume> response = controller.getResumeById(1L, "vendor1");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    // ------------------ Update Resume ------------------
    @Test
    void testUpdateResume_Success() {
        Resume updated = new Resume();
        when(resumeService.updateResume(eq(1L), eq("vendor1"), any(Resume.class))).thenReturn(updated);

        ResponseEntity<Resume> response = controller.updateResume(1L, "vendor1", new Resume());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(updated, response.getBody());
    }

    @Test
    void testUpdateResume_NotFound() {
        when(resumeService.updateResume(eq(1L), eq("vendor1"), any(Resume.class)))
                .thenThrow(new RuntimeException());

        ResponseEntity<Resume> response = controller.updateResume(1L, "vendor1", new Resume());

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    // ------------------ Delete Resume ------------------
    @Test
    void testDeleteResume_Success() {
        doNothing().when(resumeService).deleteResume(1L, "vendor1");

        ResponseEntity<Void> response = controller.deleteResume(1L, "vendor1");

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(resumeService, times(1)).deleteResume(1L, "vendor1");
    }

    @Test
    void testDeleteResume_NotFound() {
        doThrow(new RuntimeException()).when(resumeService).deleteResume(1L, "vendor1");

        ResponseEntity<Void> response = controller.deleteResume(1L, "vendor1");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    // ------------------ Download Resume ------------------
    @Test
    void testDownloadResume_Success() throws Exception {
        File tempFile = Files.createTempFile("resume_", ".txt").toFile();
        tempFile.deleteOnExit();

        Resume r = new Resume();
        r.setAttachmentPath(tempFile.getAbsolutePath());
        when(resumeService.getResumeById(1L, "vendor1")).thenReturn(Optional.of(r));

        ResponseEntity<FileSystemResource> response = controller.downloadResume(1L, "vendor1", "download");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(tempFile.getName(), response.getBody().getFilename());
    }

    @Test
    void testDownloadResume_NotFound() {
        when(resumeService.getResumeById(1L, "vendor1")).thenReturn(Optional.empty());

        ResponseEntity<FileSystemResource> response = controller.downloadResume(1L, "vendor1", "download");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testDownloadResume_FileMissing() {
        Resume r = new Resume();
        r.setAttachmentPath("nonexistent_file.txt");
        when(resumeService.getResumeById(1L, "vendor1")).thenReturn(Optional.of(r));

        ResponseEntity<FileSystemResource> response = controller.downloadResume(1L, "vendor1", "download");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
