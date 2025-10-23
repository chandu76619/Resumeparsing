package com.resume.utils;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;

public class ResumeParserUtils {

	public static String extractText(File file) throws Exception {
	    String fileName = file.getName().toLowerCase();

	    try {
	        if (fileName.endsWith(".pdf")) {
	            try (PDDocument doc = PDDocument.load(file)) {
	                PDFTextStripper stripper = new PDFTextStripper();
	                return stripper.getText(doc);
	            }
	        } else if (fileName.endsWith(".docx")) {
	            try (FileInputStream fis = new FileInputStream(file);
	                 XWPFDocument docx = new XWPFDocument(fis)) {
	                XWPFWordExtractor extractor = new XWPFWordExtractor(docx);
	                return extractor.getText();
	            }
	        } else if (fileName.endsWith(".txt")) {
	            return new String(Files.readAllBytes(file.toPath()));
	        }
	    } catch (Exception e) {
	        // fallback: treat as plain text
	        return new String(Files.readAllBytes(file.toPath()));
	    }

	    return "";
	}


    public static String extractName(String text) {
        String[] lines = text.split("\\r?\\n");
        Pattern emailPattern = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
        Pattern phonePattern = Pattern.compile("\\+?\\d[\\d\\s\\-()]{7,}");

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            if (emailPattern.matcher(line).find()) continue;
            if (phonePattern.matcher(line).find()) continue;
            if (line.toLowerCase().matches("skills|experience|projects|education.*")) continue;
            if (line.matches("[A-Za-z ,.'-]+") && line.split(" ").length <= 5) return line;
        }

        Matcher m = emailPattern.matcher(text);
        if (m.find()) {
            String prefix = m.group().split("@")[0].replaceAll("[0-9._]", " ").trim();
            return capitalizeWords(prefix);
        }

        return "Unknown";
    }

    public static Map<String, String> extractSkillsByCategory(String text) {
        // 🔹 Define categories with keywords
        Map<String, String[]> categories = new LinkedHashMap<>();
        categories.put("Java Developer", new String[]{
            "java", "spring", "spring boot", "hibernate", "sql", "mysql",
            "oracle", "mongodb", "docker", "kubernetes", "aws", "azure",
            "html", "css", "bootstrap", "javascript", "jquery", "git", "jenkins"
        });

        categories.put("Python Developer", new String[]{
            "python", "django", "flask", "fastapi", "pandas", "numpy",
            "tensorflow", "pytorch", "scikit-learn", "sql", "mysql", "postgresql",
            "docker", "kubernetes", "aws", "azure"
        });

        categories.put("UI/UX Designer", new String[]{
            "ui", "ux", "adobe xd", "figma", "sketch", "photoshop",
            "illustrator", "wireframing", "prototyping", "user research",
            "html", "css", "javascript"
        });

        categories.put("Data Engineer", new String[]{
            "python", "sql", "spark", "hadoop", "hive", "airflow",
            "kafka", "aws", "azure", "gcp", "etl", "snowflake", "databricks"
        });

        // 🔹 Convert text to lowercase for matching
        String lower = text.toLowerCase();

        // 🔹 Result map with category -> matched skills
        Map<String, String> result = new LinkedHashMap<>();

        for (Map.Entry<String, String[]> entry : categories.entrySet()) {
            String category = entry.getKey();
            String[] keywords = entry.getValue();

            List<String> foundSkills = new ArrayList<>();
            for (String keyword : keywords) {
                if (lower.contains(keyword.toLowerCase())) {
                    foundSkills.add(keyword);
                }
            }

            if (!foundSkills.isEmpty()) {
                // Join skills as comma-separated string
                result.put(category, String.join(", ", foundSkills));
            }
        }

        return result.isEmpty() ? Map.of("Unknown", "Not Found") : result;
    }


    public static String extractPhone(String text) {
        Matcher m = Pattern.compile("(?:\\+\\d{1,3}[-.\\s]?)?\\(?\\d{3,4}\\)?[-.\\s]?\\d{3}[-.\\s]?\\d{3,4}").matcher(text);
        if (m.find()) return m.group().replaceAll("[^\\d+]", "");
        return "Not Found";
    }

    private static String capitalizeWords(String input) {
        String[] words = input.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0)))
                                 .append(w.substring(1).toLowerCase())
                                 .append(" ");
        }
        return sb.toString().trim();
    }
    public static String extractEmail(String text) {
        Pattern emailPattern = Pattern.compile(
            "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"
        );
        Matcher matcher = emailPattern.matcher(text);
        if (matcher.find()) {
            return matcher.group();
        }
        return "Not Found";
    }
}
