package com.resume.service;

import com.resume.entity.Resume;
import com.resume.repo.ResumeDataRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResumeServiceTest {

    @Mock
    private ResumeDataRepository resumeRepository;

    @InjectMocks
    private ResumeService resumeService;

    private Resume resume1;
    private Resume resume2;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        resume1 = new Resume();
        resume1.setId(1L);
        resume1.setVendorId("vendor1");
        resume1.setDeveloperName("Alice");

        resume2 = new Resume();
        resume2.setId(2L);
        resume2.setVendorId("vendor2");
        resume2.setDeveloperName("Bob");
    }

    // ------------------ getAllResumes ------------------
    @Test
    void testGetAllResumes() {
        when(resumeRepository.findAll()).thenReturn(List.of(resume1, resume2));

        List<Resume> result = resumeService.getAllResumes();

        assertEquals(2, result.size());
        verify(resumeRepository, times(1)).findAll();
    }

    // ------------------ getResumesByVendor ------------------
    @Test
    void testGetResumesByVendor() {
        when(resumeRepository.findByVendorId("vendor1")).thenReturn(List.of(resume1));

        List<Resume> result = resumeService.getResumesByVendor("vendor1");

        assertEquals(1, result.size());
        assertEquals("Alice", result.get(0).getDeveloperName());
        verify(resumeRepository, times(1)).findByVendorId("vendor1");
    }

    // ------------------ getResumeById ------------------
    @Test
    void testGetResumeById_Found() {
        when(resumeRepository.findById(1L)).thenReturn(Optional.of(resume1));

        Optional<Resume> result = resumeService.getResumeById(1L, "vendor1");

        assertTrue(result.isPresent());
        assertEquals("Alice", result.get().getDeveloperName());
    }

    @Test
    void testGetResumeById_WrongVendor() {
        when(resumeRepository.findById(1L)).thenReturn(Optional.of(resume1));

        Optional<Resume> result = resumeService.getResumeById(1L, "vendorX");

        assertTrue(result.isEmpty());
    }

    @Test
    void testGetResumeById_NotFound() {
        when(resumeRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<Resume> result = resumeService.getResumeById(99L, "vendor1");

        assertTrue(result.isEmpty());
    }

    // ------------------ updateResume ------------------
    @Test
    void testUpdateResume_Success() {
        Resume updated = new Resume();
        updated.setDeveloperName("Updated Alice");
        updated.setSubject("New Subject");
        updated.setAttachmentLink("link");
        updated.setAttachmentPath("path");
        updated.setTimestamp(Instant.now());

        when(resumeRepository.findById(1L)).thenReturn(Optional.of(resume1));
        when(resumeRepository.save(any(Resume.class))).thenReturn(resume1);

        Resume result = resumeService.updateResume(1L, "vendor1", updated);

        assertEquals("Updated Alice", result.getDeveloperName());
        assertEquals("New Subject", result.getSubject());
        verify(resumeRepository, times(1)).save(resume1);
    }

    @Test
    void testUpdateResume_WrongVendor() {
        Resume updated = new Resume();

        when(resumeRepository.findById(1L)).thenReturn(Optional.of(resume1));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> resumeService.updateResume(1L, "vendorX", updated));

        assertEquals("Resume not found or unauthorized", ex.getMessage());
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void testUpdateResume_NotFound() {
        Resume updated = new Resume();

        when(resumeRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> resumeService.updateResume(99L, "vendor1", updated));

        assertEquals("Resume not found or unauthorized", ex.getMessage());
    }

    // ------------------ deleteResume ------------------
    @Test
    void testDeleteResume_Success() {
        when(resumeRepository.findById(1L)).thenReturn(Optional.of(resume1));
        doNothing().when(resumeRepository).delete(resume1);

        assertDoesNotThrow(() -> resumeService.deleteResume(1L, "vendor1"));
        verify(resumeRepository, times(1)).delete(resume1);
    }

    @Test
    void testDeleteResume_WrongVendor() {
        when(resumeRepository.findById(1L)).thenReturn(Optional.of(resume1));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> resumeService.deleteResume(1L, "vendorX"));

        assertEquals("Resume not found or unauthorized", ex.getMessage());
        verify(resumeRepository, never()).delete(any());
    }

    @Test
    void testDeleteResume_NotFound() {
        when(resumeRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> resumeService.deleteResume(99L, "vendor1"));

        assertEquals("Resume not found or unauthorized", ex.getMessage());
    }
}
