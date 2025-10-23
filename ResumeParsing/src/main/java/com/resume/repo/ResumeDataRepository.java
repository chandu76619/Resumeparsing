package com.resume.repo;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.resume.entity.Resume;
public interface ResumeDataRepository extends JpaRepository<Resume, Long> {
	 List<Resume> findByVendorId(String vendorId);
	 boolean existsByAttachmentLinkAndVendorId(String attachmentLink, String vendorId);
	
	 @Query("SELECT r FROM Resume r WHERE LOWER(r.skill) LIKE LOWER(CONCAT('%', :keyword, '%'))")
	 List<Resume> findBySkillsContaining(@Param("keyword") String keyword);

	 }



