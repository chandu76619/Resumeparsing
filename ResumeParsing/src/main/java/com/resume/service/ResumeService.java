package com.resume.service;

import com.resume.entity.Resume;
import com.resume.repo.ResumeDataRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ResumeService {

    private final ResumeDataRepository resumeRepository;

    public ResumeService(ResumeDataRepository resumeRepository) {
        this.resumeRepository = resumeRepository;
    }
    public List<Resume> getAllResumes() {
        return resumeRepository.findAll();
    }

    // Read all resumes for a vendor
    public List<Resume> getResumesByVendor(String vendorId) {
        return resumeRepository.findByVendorId(vendorId);
    }

    // Read by ID (only if it belongs to vendor)
    public Optional<Resume> getResumeById(Long id, String vendorId) {
        return resumeRepository.findById(id)
                .filter(resume -> resume.getVendorId().equals(vendorId));
    }

    // Update (only if it belongs to vendor)
    public Resume updateResume(Long id, String vendorId, Resume updatedResume) {
        return resumeRepository.findById(id)
                .filter(resume -> resume.getVendorId().equals(vendorId))
                .map(resume -> {
                    resume.setDeveloperName(updatedResume.getDeveloperName());
                    resume.setSubject(updatedResume.getSubject());
                    resume.setAttachmentLink(updatedResume.getAttachmentLink());
                    resume.setAttachmentPath(updatedResume.getAttachmentPath());
                    resume.setTimestamp(updatedResume.getTimestamp());
                    return resumeRepository.save(resume);
                })
                .orElseThrow(() -> new RuntimeException("Resume not found or unauthorized"));
    }

    // Delete (only if it belongs to vendor)
    public void deleteResume(Long id, String vendorId) {
        resumeRepository.findById(id)
                .filter(resume -> resume.getVendorId().equals(vendorId))
                .ifPresentOrElse(resumeRepository::delete,
                        () -> { throw new RuntimeException("Resume not found or unauthorized"); });
    }
}
