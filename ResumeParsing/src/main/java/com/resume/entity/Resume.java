package com.resume.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resume.security.MapToJsonConverter;

@Entity
@Table(name = "resumes")
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "developer_name", nullable = false)
    private String developerName;

    @Column(name = "vendor_id", nullable = false)
    private String vendorId;

    @Column(name = "subject", nullable = false)
    private String subject;

    @Column(name = "attachment_links", columnDefinition = "TEXT")
    private String attachmentLink;

    @Column(name = "timestamp", nullable = false)
    private Instant timestamp;
    @Column(name = "attachment_path", columnDefinition = "TEXT")
    private String attachmentPath;

    // Add getter and setter
    public String getAttachmentPath() {
        return attachmentPath;
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }
    
    @Column(name = "phone", columnDefinition = "TEXT")
    private String phone;

    @Convert(converter = MapToJsonConverter.class)
    private Map<String, String> skill;

    
	public Map<String, String> getSkill() {
		return skill;
	}

	public void setSkill(Map<String, String> skill) {
		this.skill = skill;
	}

	
	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	// Default constructor
    public Resume() {
    }

    // Constructor for easy object creation
    public Resume(String developerName, String vendorId, String subject, String attachmentLink, Instant timestamp) {
        this.developerName = developerName;
        this.vendorId = vendorId;
        this.subject = subject;
        this.attachmentLink = attachmentLink;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public void setDeveloperName(String developerName) {
        this.developerName = developerName;
    }

    public String getVendorId() {
        return vendorId;
    }

    public void setVendorId(String vendorId) {
        this.vendorId = vendorId;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getAttachmentLink() {
        return attachmentLink;
    }

    public void setAttachmentLink(String attachmentLink) {
        this.attachmentLink = attachmentLink;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
    

}
