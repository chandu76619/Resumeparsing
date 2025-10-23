package com.resume.dto;

import java.time.Instant;
import java.util.Map;

public class ResumeDTO {
    private Long id;
    private String developerName;
    private String vendorId;
    private String subject;
    private String attachmentLink;
    private String attachmentPath;
    private String phone;
    private Instant timestamp;
    private Map<String,String> skill;  // Map instead of String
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
	public String getAttachmentPath() {
		return attachmentPath;
	}
	public void setAttachmentPath(String attachmentPath) {
		this.attachmentPath = attachmentPath;
	}
	public String getPhone() {
		return phone;
	}
	public void setPhone(String phone) {
		this.phone = phone;
	}
	public Instant getTimestamp() {
		return timestamp;
	}
	public void setTimestamp(Instant timestamp) {
		this.timestamp = timestamp;
	}
	public Map<String, String> getSkill() {
		return skill;
	}
	public void setSkill(Map<String, String> skill) {
		this.skill = skill;
	}

    // getters & setters
    
}

