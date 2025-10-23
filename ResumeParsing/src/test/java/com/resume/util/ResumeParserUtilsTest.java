package com.resume.util;

import org.junit.jupiter.api.Test;
import com.resume.utils.ResumeParserUtils;

import java.io.File;
import java.io.FileWriter;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ResumeParserUtils — validates extraction of text,
 * name, email, phone, and categorized skills from resume content.
 */
class ResumeParserUtilsTest {

    /**
     * ✅ Test extracting text from a temporary .txt file.
     * Ensures ResumeParserUtils correctly reads and returns file content.
     */
    @Test
    void testExtractText_txtFile() throws Exception {
        File tempFile = File.createTempFile("resume", ".txt");
        try (FileWriter writer = new FileWriter(tempFile)) {
            writer.write("John Doe\nEmail: john@example.com\nPhone: +91 9876543210");
        }

        String text = ResumeParserUtils.extractText(tempFile);
        assertTrue(text.contains("John Doe"));
        assertTrue(text.contains("john@example.com"));
    }

    /**
     * ✅ Test extracting name when a proper name line is present at the top of the text.
     * Verifies that the first suitable line is identified as the candidate name.
     */
    @Test
    void testExtractName_fromSimpleResume() {
        String text = "John Doe\nEmail: john@example.com\nPhone: 9876543210\nSkills: Java, Spring Boot";
        String name = ResumeParserUtils.extractName(text);
        assertEquals("John Doe", name);
    }

    /**
     * ✅ Test fallback name extraction when no direct name is available.
     * The method should infer the name from the email prefix (e.g., john.doe123@gmail.com → John Doe).
     */
    @Test
    void testExtractName_fallbackFromEmail() {
        String text = "Email: john.doe123@gmail.com\nPhone: 9876543210\nSkills: Java, SQL";
        String name = ResumeParserUtils.extractName(text);
        assertEquals("John Doe", name);
    }

    /**
     * ✅ Test email extraction when a valid email address exists in the text.
     */
    @Test
    void testExtractEmail_found() {
        String text = "Contact me at jane.doe@mail.com for more info.";
        String email = ResumeParserUtils.extractEmail(text);
        assertEquals("jane.doe@mail.com", email);
    }

    /**
     * ✅ Test email extraction when no email address exists.
     * The method should return "Not Found".
     */
    @Test
    void testExtractEmail_notFound() {
        String text = "No email address in this text.";
        String email = ResumeParserUtils.extractEmail(text);
        assertEquals("Not Found", email);
    }

    /**
     * ✅ Test phone number extraction when a valid international format is found.
     * The extracted number should be cleaned of special characters.
     */
    @Test
    void testExtractPhone_found() {
        String text = "Phone: +1 (555) 123-4567";
        String phone = ResumeParserUtils.extractPhone(text);
        assertEquals("+15551234567", phone);
    }

    /**
     * ✅ Test phone extraction when no valid number is available.
     * The method should return "Not Found".
     */
    @Test
    void testExtractPhone_notFound() {
        String text = "No contact number mentioned.";
        String phone = ResumeParserUtils.extractPhone(text);
        assertEquals("Not Found", phone);
    }

    /**
     * ✅ Test skill extraction logic for a Java Developer resume.
     * Ensures correct detection of Java-related keywords and proper categorization.
     */
    @Test
    void testExtractSkillsByCategory_javaDeveloper() {
        String text = "Skilled in Java, Spring Boot, MySQL, and Docker.";
        Map<String, String> skills = ResumeParserUtils.extractSkillsByCategory(text);

        System.out.println("Extracted Skills: " + skills);

        // Should detect Java Developer category
        assertTrue(skills.containsKey("Java Developer"), "Should detect Java Developer category");
        String javaSkills = skills.get("Java Developer").toLowerCase();

        assertTrue(javaSkills.contains("java"));
        assertTrue(javaSkills.contains("spring boot"));
        assertTrue(javaSkills.contains("mysql"));
    }

    /**
     * ✅ Test behavior when no known tech keywords are found.
     * The method should return "Unknown" category with "Not Found".
     */
    @Test
    void testExtractSkillsByCategory_unknown() {
        String text = "Some random unrelated text with no tech keywords.";
        Map<String, String> skills = ResumeParserUtils.extractSkillsByCategory(text);

        assertTrue(skills.containsKey("Unknown"));
        assertEquals("Not Found", skills.get("Unknown"));
    }

    /**
     * ✅ Test edge case where input text is empty.
     * The method should safely return "Unknown" as the extracted name.
     */
    @Test
    void testExtractName_shouldReturnUnknown_whenEmpty() {
        String text = "";
        String name = ResumeParserUtils.extractName(text);
        assertEquals("Unknown", name);
    }
}
