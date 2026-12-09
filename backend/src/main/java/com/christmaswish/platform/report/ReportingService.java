package com.christmaswish.platform.report;

import com.christmaswish.platform.auth.AppUser;
import com.christmaswish.platform.auth.AuthService;
import com.christmaswish.platform.common.api.ApiException;
import com.christmaswish.platform.message.WallMessage;
import com.christmaswish.platform.message.WallMessageRepository;
import com.christmaswish.platform.wall.MessageWall;
import com.christmaswish.platform.wall.WallService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportingService {

    private final WallService wallService;
    private final WallMessageRepository messageRepository;
    private final ContentReportRepository reportRepository;
    private final AuthService authService;
    private final Clock clock;

    public ReportingService(
            WallService wallService,
            WallMessageRepository messageRepository,
            ContentReportRepository reportRepository,
            AuthService authService,
            Clock clock) {
        this.wallService = wallService;
        this.messageRepository = messageRepository;
        this.reportRepository = reportRepository;
        this.authService = authService;
        this.clock = clock;
    }

    @Transactional
    public ReportReceipt report(
            String ownerEmail,
            String wallId,
            String messageId,
            String reasonCode,
            String detail) {
        MessageWall wall = wallService.requireOwnedWall(ownerEmail, wallId);
        if (wall.isLocked(Instant.now(clock))) {
            throw new ApiException(
                    HttpStatus.LOCKED,
                    "MESSAGE_LOCKED",
                    "解锁后才能举报留言。");
        }

        AppUser owner = authService.requireByEmail(ownerEmail);
        WallMessage message = messageRepository.findById(messageId)
                .filter(value -> wallId.equals(value.getWallId()))
                .filter(value -> "APPROVED".equals(value.getModerationStatus()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MESSAGE_NOT_FOUND",
                        "留言不存在。"));

        if (reportRepository.existsByMessageIdAndReporterUserIdAndStatus(
                messageId,
                owner.getId(),
                "OPEN")) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "REPORT_ALREADY_OPEN",
                    "这条留言已经在处理中。");
        }

        ContentReport report = reportRepository.save(new ContentReport(
                wallId,
                message.getId(),
                owner.getId(),
                reasonCode,
                trimToNull(detail)));
        return new ReportReceipt(report.getId(), report.getStatus());
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record ReportReceipt(String reportId, String status) {
    }
}
