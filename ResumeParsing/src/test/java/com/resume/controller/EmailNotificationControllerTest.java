package com.resume.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resume.Authentication.MicrosoftTokenService;
import com.resume.dto.ResumeDTO;
import com.resume.entity.Resume;
import com.resume.repo.ResumeDataRepository;
import com.resume.utils.ResumeParserUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.http.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.*;
import reactor.core.publisher.Mono;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EmailNotificationControllerTest {

    @Mock
    private ResumeDataRepository resumeRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private WebClient webClient;

    @Mock
    private MicrosoftTokenService tokenService;

    @Mock
    private WebClient.RequestHeadersUriSpec<?> uriSpecMock;

    @Mock
    private WebClient.RequestHeadersSpec<?> headersSpecMock;

    @Mock
    private WebClient.ResponseSpec responseSpecMock;

    @InjectMocks
    private EmailNotificationController controller;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        controller = new EmailNotificationController(resumeRepository, objectMapper, webClient, tokenService);

        // Inject test values for @Value fields using reflection
        var baseUrlField = EmailNotificationController.class.getDeclaredField("baseUrl");
        baseUrlField.setAccessible(true);
        baseUrlField.set(controller, "http://localhost:8080");

        var folderField = EmailNotificationController.class.getDeclaredField("ATTACHMENT_FOLDER");
        folderField.setAccessible(true);
        folderField.set(controller, System.getProperty("java.io.tmpdir") + "/attachments");
    }

    // ---------------- Validation token -----------------
    @Test
    void testReceiveNotification_ValidationToken() {
        ResponseEntity<String> response = controller.receiveNotification("12345", null);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("12345", response.getBody());
    }

    // ---------------- No body -----------------
    @Test
    void testReceiveNotification_NoBody() {
        ResponseEntity<String> response = controller.receiveNotification(null, null);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("No body received", response.getBody());
    }

    // ---------------- No notifications found -----------------
    @Test
    void testReceiveNotification_NoNotificationsFound() throws Exception {
        String json = "{\"somethingElse\": []}";
        JsonNode mockJson = mock(JsonNode.class);
        when(objectMapper.readTree(json)).thenReturn(mockJson);
        when(mockJson.get("value")).thenReturn(null);

        ResponseEntity<String> response = controller.receiveNotification(null, json);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("No notifications found", response.getBody());
    }

    // ---------------- Error during processing -----------------
    @Test
    void testReceiveNotification_ErrorDuringProcessing() throws Exception {
        when(objectMapper.readTree(anyString())).thenThrow(new RuntimeException("Invalid JSON"));

        ResponseEntity<String> response = controller.receiveNotification(null, "{bad json}");

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertTrue(response.getBody().contains("Error processing notification"));
    }

    // ---------------- Search resumes -----------------
    @Test
    void testSearchBySkill() {
        Resume r1 = new Resume();
        r1.setId(1L);
        r1.setDeveloperName("Alice");
        r1.setSkill(Map.of("Java Developer", "Java, Spring Boot"));
        r1.setVendorId("vendor1");
        r1.setAttachmentLink("link1");
        r1.setAttachmentPath("path1");
        r1.setTimestamp(Instant.now());
        r1.setPhone("1234567890");
        r1.setSubject("Test");

        Resume r2 = new Resume();
        r2.setId(2L);
        r2.setDeveloperName("Bob");
        r2.setSkill(Map.of("Frontend", "React, HTML"));
        r2.setVendorId("vendor2");
        r2.setAttachmentLink("link2");
        r2.setAttachmentPath("path2");
        r2.setTimestamp(Instant.now());
        r2.setPhone("9999999999");
        r2.setSubject("Test");

        when(resumeRepository.findAll()).thenReturn(List.of(r1, r2));

        ResponseEntity<List<ResumeDTO>> response = controller.searchBySkill("java");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("Alice", response.getBody().get(0).getDeveloperName());
    }

    // ---------------- Upload multiple resumes -----------------
    @Test
    void testUploadMultipleResumes_Success() throws Exception {
        MultipartFile fileMock = mock(MultipartFile.class);
        when(fileMock.getOriginalFilename()).thenReturn("test_resume.pdf");

        Path tempFile = Files.createTempFile("resume_", ".pdf");
        when(fileMock.getInputStream()).thenReturn(Files.newInputStream(tempFile));
        doNothing().when(fileMock).transferTo(any(File.class));

        List<MultipartFile> files = List.of(fileMock);

        // Mock ResumeParserUtils static methods
        mockStatic(ResumeParserUtils.class);
        when(ResumeParserUtils.extractText(any(File.class))).thenReturn("Sample Resume Text");
        when(ResumeParserUtils.extractName(anyString())).thenReturn("John Doe");
        when(ResumeParserUtils.extractPhone(anyString())).thenReturn("9876543210");
        when(ResumeParserUtils.extractSkillsByCategory(anyString()))
                .thenReturn(Map.of("Java Developer", "Java, Spring Boot"));
        when(ResumeParserUtils.extractEmail(anyString())).thenReturn("vendor@example.com");

        ResponseEntity<?> response = controller.uploadMultipleResumes(files);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(1, responseBody.get("uploadedCount"));
        verify(resumeRepository, times(1)).save(any(Resume.class));
    }

    // ---------------- Upload more than 10 files -----------------
    @Test
    void testUploadMultipleResumes_TooManyFiles() {
        List<MultipartFile> files = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            MultipartFile mockFile = mock(MultipartFile.class);
            when(mockFile.getOriginalFilename()).thenReturn("resume" + i + ".pdf");
            files.add(mockFile);
        }

        ResponseEntity<?> response = controller.uploadMultipleResumes(files);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals("You can upload only up to 10 resumes at a time.", responseBody.get("message"));
    }
}
