package com.christmaswish.platform.report;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentReportRepository extends JpaRepository<ContentReport, String> {

    List<ContentReport> findByStatusOrderByCreatedAtAsc(String status);

    boolean existsByMessageIdAndReporterUserIdAndStatus(
            String messageId,
            String reporterUserId,
            String status);
}
