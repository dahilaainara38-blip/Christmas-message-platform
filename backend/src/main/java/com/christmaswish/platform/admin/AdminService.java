package com.christmaswish.platform.admin;

import com.christmaswish.platform.auth.AppUser;
import com.christmaswish.platform.auth.AuthService;
import com.christmaswish.platform.common.api.ApiException;
import com.christmaswish.platform.message.DecorationAllocator;
import com.christmaswish.platform.message.MessageCryptoService;
import com.christmaswish.platform.message.WallMessage;
import com.christmaswish.platform.message.WallMessageRepository;
import com.christmaswish.platform.report.ContentReport;
import com.christmaswish.platform.report.ContentReportRepository;
import com.christmaswish.platform.wall.MessageWall;
import com.christmaswish.platform.wall.MessageWallRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;

@Service
public class AdminService {

    private final AuthService authService;
    private final WallMessageRepository messageRepository;
    private final MessageWallRepository wallRepository;
    private final MessageCryptoService cryptoService;
    private final DecorationAllocator decorationAllocator;
    private final AuditLogRepository auditLogRepository;
    private final ContentReportRepository reportRepository;
    private final Clock clock;

    public AdminService(
            AuthService authService,
            WallMessageRepository messageRepository,
            MessageWallRepository wallRepository,
            MessageCryptoService cryptoService,
            DecorationAllocator decorationAllocator,
            AuditLogRepository auditLogRepository,
            ContentReportRepository reportRepository,
            Clock clock) {
        this.authService = authService;
        this.messageRepository = messageRepository;
        this.wallRepository = wallRepository;
        this.cryptoService = cryptoService;
        this.decorationAllocator = decorationAllocator;
        this.auditLogRepository = auditLogRepository;
        this.reportRepository = reportRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AdminMessageView> quarantineQueue() {
        return messageRepository.findByModerationStatusOrderByCreatedAtAsc("QUARANTINED")
                .stream()
                .map(this::view)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminMessageView> hiddenMessages() {
        return messageRepository.findByModerationStatusOrderByCreatedAtAsc("HIDDEN")
                .stream()
                .map(this::view)
                .toList();
    }

    @Transactional
    public AdminMessageView approve(
            String adminEmail,
            String messageId,
            String reason,
            String requestId) {
        WallMessage message = requireQuarantined(messageId);
        message.approve();
        messageRepository.save(message);
        decorationAllocator.allocate(message);
        audit(adminEmail, "MODERATION_APPROVE", messageId, reason, requestId);
        return view(message);
    }

    @Transactional
    public AdminMessageView reject(
            String adminEmail,
            String messageId,
            String reason,
            String requestId) {
        WallMessage message = requireQuarantined(messageId);
        message.reject("ADMIN_REJECTED");
        messageRepository.save(message);
        audit(adminEmail, "MODERATION_REJECT", messageId, reason, requestId);
        return view(message);
    }

    @Transactional
    public AdminMessageView restore(
            String adminEmail,
            String messageId,
            String reason,
            String requestId) {
        WallMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MESSAGE_NOT_FOUND",
                        "留言不存在。"));
        if (!"HIDDEN".equals(message.getModerationStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "MESSAGE_NOT_HIDDEN",
                    "这条留言当前不需要恢复。");
        }
        message.approve();
        messageRepository.save(message);
        decorationAllocator.allocate(message);
        audit(adminEmail, "MODERATION_RESTORE", messageId, reason, requestId);
        return view(message);
    }

    @Transactional(readOnly = true)
    public List<ReportView> openReports() {
        return reportRepository.findByStatusOrderByCreatedAtAsc("OPEN")
                .stream()
                .map(this::reportView)
                .toList();
    }

    @Transactional
    public ReportView resolveReport(
            String adminEmail,
            String reportId,
            String action,
            String reason,
            String requestId) {
        ContentReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "REPORT_NOT_FOUND",
                        "举报记录不存在。"));
        if (!"OPEN".equals(report.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "REPORT_ALREADY_RESOLVED",
                    "这条举报已经处理过了。");
        }

        WallMessage message = messageRepository.findById(report.getMessageId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MESSAGE_NOT_FOUND",
                        "举报对应的留言不存在。"));
        if ("HIDE".equals(action)) {
            message.hide();
            messageRepository.save(message);
        } else if (!"DISMISS".equals(action)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_REPORT_ACTION",
                    "举报处置方式无效。");
        }

        AppUser admin = authService.requireByEmail(adminEmail);
        report.resolve(reason, admin.getId(), Instant.now(clock));
        reportRepository.save(report);
        audit(
                adminEmail,
                "HIDE".equals(action) ? "REPORT_HIDE" : "REPORT_DISMISS",
                report.getMessageId(),
                reason,
                requestId);
        return reportView(report);
    }

    private WallMessage requireQuarantined(String messageId) {
        WallMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MESSAGE_NOT_FOUND",
                        "留言不存在。"));
        if (!"QUARANTINED".equals(message.getModerationStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "MESSAGE_NOT_IN_QUEUE",
                    "这条留言已经处理过了。");
        }
        return message;
    }

    private AdminMessageView view(WallMessage message) {
        MessageWall wall = wallRepository.findByIdAndDeletedAtIsNull(message.getWallId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "WALL_NOT_FOUND",
                        "留言墙不存在。"));
        String senderName = "NAMED".equals(message.getDisplayMode())
                ? cryptoService.decrypt(
                        message.getSenderNameCiphertext(),
                        message.getSenderNameNonce(),
                        message.getWallId())
                : null;
        return new AdminMessageView(
                message.getId(),
                wall.getId(),
                wall.getShareCode(),
                wall.getTitle(),
                cryptoService.decrypt(
                        message.getContentCiphertext(),
                        message.getContentNonce(),
                        message.getWallId()),
                senderName,
                message.getDisplayMode(),
                message.getModerationStatus(),
                message.getModerationReasonCode(),
                message.getCreatedAt());
    }

    private ReportView reportView(ContentReport report) {
        WallMessage message = messageRepository.findById(report.getMessageId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MESSAGE_NOT_FOUND",
                        "举报对应的留言不存在。"));
        MessageWall wall = wallRepository.findByIdAndDeletedAtIsNull(report.getWallId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "WALL_NOT_FOUND",
                        "留言墙不存在。"));
        return new ReportView(
                report.getId(),
                report.getWallId(),
                report.getMessageId(),
                wall.getTitle(),
                cryptoService.decrypt(
                        message.getContentCiphertext(),
                        message.getContentNonce(),
                        message.getWallId()),
                report.getReasonCode(),
                report.getDetail(),
                report.getStatus(),
                message.getModerationStatus(),
                report.getCreatedAt());
    }

    private void audit(
            String adminEmail,
            String action,
            String messageId,
            String reason,
            String requestId) {
        AppUser admin = authService.requireByEmail(adminEmail);
        auditLogRepository.save(new AuditLog(
                admin.getId(),
                admin.getRole(),
                action,
                "WALL_MESSAGE",
                messageId,
                requestId,
                Map.of("reason", reason)));
    }

    public record AdminMessageView(
            String id,
            String wallId,
            String shareCode,
            String wallTitle,
            String content,
            String senderName,
            String displayMode,
            String moderationStatus,
            String reasonCode,
            Instant createdAt) {
    }

    public record ReportView(
            String id,
            String wallId,
            String messageId,
            String wallTitle,
            String content,
            String reasonCode,
            String detail,
            String status,
            String messageStatus,
            Instant createdAt) {
    }
}
