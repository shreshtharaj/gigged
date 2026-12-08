package com.gigged.trust.repository;

import com.gigged.trust.model.ContentReport;
import com.gigged.trust.model.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContentReportRepository extends JpaRepository<ContentReport, UUID> {
    List<ContentReport> findAllByOrderByCreatedAtDesc();
    List<ContentReport> findByStatusOrderByCreatedAtDesc(ReportStatus status);
}
