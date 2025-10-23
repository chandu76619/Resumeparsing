package com.resume.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resume.Authentication.MicrosoftTokenService;
import com.resume.dto.ResumeDTO;
import com.resume.entity.Resume;
import com.resume.repo.ResumeDataRepository;
import com.resume.utils.ResumeParserUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/email")
public class EmailNotificationController {

    private final ResumeDataRepository resumeRepository;
    private final ObjectMapper objectMapper;
    private final WebClient webClient;
    private final MicrosoftTokenService tokenService;

    @Value("${app.base.url}")   // e.g., http://localhost:8080
    private String baseUrl;
    //private static final String ATTACHMENT_FOLDER = "D:\\Accelgrowth\\ResumeParsing\\attachments";
    @Value("${app.attachmentpath.url}")
    private String ATTACHMENT_FOLDER;

    public EmailNotificationController(ResumeDataRepository resumeRepository,
                                       ObjectMapper objectMapper,
                                       WebClient webClient,
                                       MicrosoftTokenService tokenService) {
        this.resumeRepository = resumeRepository;
        this.objectMapper = objectMapper;
        this.webClient = webClient;
        this.tokenService = tokenService;
    }

    @PostMapping("/notifications")
    public ResponseEntity<String> receiveNotification(
            @RequestParam(value = "validationToken", required = false) String validationToken,
            @RequestBody(required = false) String body) {

        try {
            // ✅ Step 1: Validation handshake
            if (validationToken != null) {
                return ResponseEntity.ok(validationToken);
            }

            if (body == null) return ResponseEntity.ok("No body received");

            JsonNode json = objectMapper.readTree(body);
            JsonNode valueArray = json.get("value");

            if (valueArray == null || !valueArray.isArray()) {
                return ResponseEntity.ok("No notifications found");
            }

            // ✅ Step 2: Ensure access token is valid or refresh if expired
            Instant tokenExpiry = AuthController.getTokenExpiryTime();
            String accessToken = AuthController.getSavedAccessToken();

            if (accessToken == null || tokenExpiry == null) {
                System.out.println("⚠️ No access token or expiry found — fetching new token...");
                Map<String, Object> newTokens = tokenService.refreshToken(AuthController.getSavedRefreshToken());
                accessToken = (String) newTokens.get("access_token");
                AuthController.setSavedAccessToken(accessToken);
                AuthController.setSavedRefreshToken((String) newTokens.get("refresh_token"));
                AuthController.setTokenExpiryTime(
                        Instant.now().plusSeconds(((Number) newTokens.get("expires_in")).longValue())
                );
            } else if (Instant.now().isAfter(tokenExpiry.minusSeconds(60))) {
                System.out.println("🔄 Token is about to expire — refreshing...");
                Map<String, Object> newTokens = tokenService.refreshToken(AuthController.getSavedRefreshToken());
                accessToken = (String) newTokens.get("access_token");
                AuthController.setSavedAccessToken(accessToken);
                AuthController.setSavedRefreshToken((String) newTokens.get("refresh_token"));
                AuthController.setTokenExpiryTime(
                        Instant.now().plusSeconds(((Number) newTokens.get("expires_in")).longValue())
                );
            } else {
                System.out.println("✅ Token is valid — no refresh needed.");
            }

            // ✅ Step 3: Process notifications
            for (JsonNode notification : valueArray) {
                String messageId = notification.path("resourceData").path("id").asText();

                // Fetch message safely
                JsonNode message;
                try {
                    message = webClient.get()
                            .uri("https://graph.microsoft.com/v1.0/me/messages/{id}", messageId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .retrieve()
                            .bodyToMono(JsonNode.class)
                            .block();
                } catch (Exception ex) {
                    System.out.println("⚠️ Message not found/deleted: " + messageId);
                    continue; // Skip this notification
                }

                if (message == null || message.isEmpty()) continue;

                String vendorId = message.path("from").path("emailAddress").path("address").asText("");
                String subject = message.path("subject").asText("");

                // Fetch attachments safely
                JsonNode attachmentsResponse;
                try {
                    attachmentsResponse = webClient.get()
                            .uri("https://graph.microsoft.com/v1.0/me/messages/{id}/attachments", messageId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .retrieve()
                            .bodyToMono(JsonNode.class)
                            .block();
                } catch (Exception ex) {
                    System.out.println("⚠️ No attachments or message inaccessible: " + messageId);
                    continue;
                }

                if (attachmentsResponse == null || !attachmentsResponse.has("value")) continue;

                for (JsonNode att : attachmentsResponse.get("value")) {
                    String attId = att.path("id").asText("");
                    String attName = att.path("name").asText("unknown_file");

                    Path filePath = Paths.get(ATTACHMENT_FOLDER, attName);
                    Files.createDirectories(filePath.getParent());

                    // Save attachment
                    try {
                        String contentBytes = att.path("contentBytes").asText(null);
                        if (contentBytes != null && !contentBytes.isEmpty()) {
                            Files.write(filePath, Base64.getDecoder().decode(contentBytes));
                        } else {
                            webClient.get()
                                    .uri("https://graph.microsoft.com/v1.0/me/messages/{messageId}/attachments/{attachmentId}/$value",
                                            messageId, attId)
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                                    .retrieve()
                                    .bodyToFlux(DataBuffer.class)
                                    .map(DataBuffer::asInputStream)
                                    .doOnNext(inputStream -> {
                                        try (InputStream in = inputStream;
                                             OutputStream out = Files.newOutputStream(filePath)) {
                                            in.transferTo(out);
                                        } catch (IOException e) {
                                            throw new RuntimeException("Error saving file: " + attName, e);
                                        }
                                    })
                                    .blockLast();
                        }
                    } catch (Exception e) {
                        System.out.println("⚠️ Failed to save attachment: " + attName);
                        continue;
                    }
/*
                    String encodedFileName = URLEncoder.encode(attName, StandardCharsets.UTF_8);
                    String fileUrl = baseUrl + "/attachments/" + encodedFileName;
*/
                    String encodedFileName = URLEncoder.encode(attName, StandardCharsets.UTF_8)
                            .replaceAll("\\+", "%20"); // Replace + with %20 for spaces
                    String fileUrl = baseUrl + "/attachments/" + encodedFileName;

                    // Parse resume
                    File savedFile = filePath.toFile();
                    String text = "";
                    try {
                        text = ResumeParserUtils.extractText(savedFile);
                    } catch (Exception e) {
                        System.out.println("⚠️ Failed to parse resume: " + attName);
                        continue;
                    }

                    String developerName = ResumeParserUtils.extractName(text);
                    Map<String, String> skillsByCategory = ResumeParserUtils.extractSkillsByCategory(text);
                    String phone = ResumeParserUtils.extractPhone(text);

                    // Validation
                    Predicate<String> isValidField = value ->
                            value != null && !value.isBlank() &&
                                    !value.equalsIgnoreCase("unknown") &&
                                    !value.equalsIgnoreCase("not found") &&
                                    !value.equalsIgnoreCase("null");

                    boolean hasValidSkills = skillsByCategory != null && !skillsByCategory.isEmpty() &&
                            skillsByCategory.entrySet().stream()
                                    .noneMatch(e -> e.getKey().equalsIgnoreCase("unknown") ||
                                            e.getValue().equalsIgnoreCase("not found") ||
                                            e.getValue().equalsIgnoreCase("null"));

                    if (isValidField.test(developerName) &&
                            isValidField.test(vendorId) &&
                            isValidField.test(subject) &&
                            isValidField.test(phone) &&
                            hasValidSkills) {

                        Resume resume = new Resume();
                        resume.setDeveloperName(developerName);
                        resume.setVendorId(vendorId);
                        resume.setSubject(subject);
                        resume.setAttachmentLink(fileUrl);
                        resume.setAttachmentPath(filePath.toString());
                        resume.setTimestamp(Instant.now());
                        resume.setSkill(skillsByCategory);
                        resume.setPhone(phone);

                        resumeRepository.save(resume);
                        System.out.println("✅ Saved resume: " + developerName);
                    } else {
                        System.out.println("⚠️ Skipping save — invalid details for file: " + attName);
                    }
                }
            }

            return ResponseEntity.ok("Notification processed");
        } catch (Exception e) {
           // e.printStackTrace();
            return ResponseEntity.status(500).body("Error processing notification");
        }
    }

    // ---------------- Search resumes by skills -----------------
    @GetMapping("/search")
    public ResponseEntity<List<ResumeDTO>> searchBySkill(@RequestParam("skill") String skills) {
        // split on commas so we can support multiple
        List<String> searchSkills = Arrays.stream(skills.split(","))
                                          .map(String::trim)
                                          .map(String::toLowerCase)
                                          .toList();

        List<Resume> resumes = resumeRepository.findAll();

        List<ResumeDTO> result = resumes.stream().map(resume -> {
            ResumeDTO dto = new ResumeDTO();
            dto.setId(resume.getId());
            dto.setDeveloperName(resume.getDeveloperName());
            dto.setVendorId(resume.getVendorId());
            dto.setSubject(resume.getSubject());
            dto.setAttachmentLink(resume.getAttachmentLink());
            dto.setAttachmentPath(resume.getAttachmentPath());
            dto.setPhone(resume.getPhone());
            dto.setTimestamp(resume.getTimestamp());

            // Keep only skill categories that match at least one search skill
            Map<String, String> filteredSkills = resume.getSkill().entrySet().stream()
                    .filter(e -> searchSkills.stream().anyMatch(searchSkill ->
                            Arrays.stream(e.getValue().split(","))
                                  .map(String::trim)
                                  .map(String::toLowerCase)
                                  .anyMatch(s -> s.contains(searchSkill)) // partial match support
                    ))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

            dto.setSkill(filteredSkills);
            return dto;
        })
        .filter(dto -> !dto.getSkill().isEmpty()) // ✅ exclude non-matching resumes
        .toList();

        return ResponseEntity.ok(result);
    }
   
    @PostMapping("/upload-multiple")
    public ResponseEntity<?> uploadMultipleResumes(@RequestParam("files") List<MultipartFile> files) {
        // ✅ Step 1: Validate number of files
        if (files.size() > 10) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("message", "You can upload only up to 10 resumes at a time.");
            errorResponse.put("uploadedCount", files.size());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }

        List<Map<String, Object>> uploadedResumes = new ArrayList<>();
        List<Map<String, Object>> skippedResumes = new ArrayList<>();

        try {
            // Define manual folder inside attachments
            Path manualFolder = Paths.get(ATTACHMENT_FOLDER, "manual_attachments");
            Files.createDirectories(manualFolder); // Ensure folder exists

            for (MultipartFile file : files) {

                // ✅ Step 2: Save uploaded file into manual_attachments folder
                Path filePath = manualFolder.resolve(file.getOriginalFilename());
                file.transferTo(filePath.toFile());

                // ✅ Step 3: Extract text and details
                String text = ResumeParserUtils.extractText(filePath.toFile());
                String developerName = ResumeParserUtils.extractName(text);
                String phone = ResumeParserUtils.extractPhone(text);
                Map<String, String> skillsByCategory = ResumeParserUtils.extractSkillsByCategory(text);
                String vendorId = ResumeParserUtils.extractEmail(text);

                // ✅ Step 4: Validation
                Predicate<String> isValidField = value ->
                        value != null && !value.isBlank() &&
                                !value.equalsIgnoreCase("unknown") &&
                                !value.equalsIgnoreCase("not found") &&
                                !value.equalsIgnoreCase("null");

                boolean hasValidSkills = skillsByCategory != null && !skillsByCategory.isEmpty() &&
                        skillsByCategory.entrySet().stream()
                                .noneMatch(e ->
                                        e.getKey().equalsIgnoreCase("unknown") ||
                                                e.getValue().equalsIgnoreCase("not found") ||
                                                e.getValue().equalsIgnoreCase("null")
                                );

                // ✅ Step 5: Skip invalid resumes
                if (!(isValidField.test(developerName) &&
                        isValidField.test(vendorId) &&
                        isValidField.test(phone) &&
                        hasValidSkills)) {

                    Map<String, Object> invalidResume = new LinkedHashMap<>();
                    invalidResume.put("fileName", file.getOriginalFilename());
                    invalidResume.put("status", "Rejected - Missing or invalid data");
                    invalidResume.put("developerName", developerName);
                    invalidResume.put("vendorId", vendorId);
                    invalidResume.put("phone", phone);
                    invalidResume.put("skills", skillsByCategory);
                    skippedResumes.add(invalidResume);
                    continue;
                }

                // ✅ Step 6: Create Resume entity
                Resume resume = new Resume();
                resume.setDeveloperName(developerName);
                resume.setPhone(phone);
                resume.setSkill(skillsByCategory);
                resume.setVendorId(vendorId);
                resume.setAttachmentPath(filePath.toString());

                // Encode filename for URL
                String encodedFileName = URLEncoder.encode(file.getOriginalFilename(), StandardCharsets.UTF_8)
                        .replaceAll("\\+", "%20"); // Fix spaces
                resume.setAttachmentLink(baseUrl + "/attachments/manual_attachments/" + encodedFileName);

                resume.setTimestamp(Instant.now());
                resume.setSubject("Manual Upload");

                // ✅ Step 7: Save to DB
                resumeRepository.save(resume);

                // ✅ Step 8: Add successful upload info
                Map<String, Object> resumeJson = new LinkedHashMap<>();
                resumeJson.put("fileName", file.getOriginalFilename());
                resumeJson.put("developerName", developerName);
                resumeJson.put("vendorId", vendorId);
                resumeJson.put("subject", "Manual Upload");
                resumeJson.put("attachmentLink", resume.getAttachmentLink());
                resumeJson.put("attachmentPath", resume.getAttachmentPath());
                resumeJson.put("phone", phone);
                resumeJson.put("timestamp", resume.getTimestamp());
                resumeJson.put("skills", skillsByCategory);
                resumeJson.put("status", "Uploaded Successfully");

                uploadedResumes.add(resumeJson);
            }

            // ✅ Step 9: Prepare final response
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("uploadedCount", uploadedResumes.size());
            response.put("skippedCount", skippedResumes.size());
            response.put("uploadedResumes", uploadedResumes);
            response.put("skippedResumes", skippedResumes);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Error occurred while uploading resumes", "error", e.getMessage()));
        }
    }


}
