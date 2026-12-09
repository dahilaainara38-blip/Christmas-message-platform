package com.christmaswish.platform.admin;

import com.christmaswish.platform.common.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/messages/quarantine")
    public List<AdminService.AdminMessageView> quarantineQueue() {
        return adminService.quarantineQueue();
    }

    @GetMapping("/messages/hidden")
    public List<AdminService.AdminMessageView> hiddenMessages() {
        return adminService.hiddenMessages();
    }

    @PostMapping("/messages/{messageId}/approve")
    public AdminService.AdminMessageView approve(
            Authentication authentication,
            @PathVariable String messageId,
            @Valid @RequestBody ModerationDecisionRequest request,
            HttpServletRequest httpRequest) {
        return adminService.approve(
                authentication.getName(),
                messageId,
                request.reason(),
                requestId(httpRequest));
    }

    @PostMapping("/messages/{messageId}/reject")
    public AdminService.AdminMessageView reject(
            Authentication authentication,
            @PathVariable String messageId,
            @Valid @RequestBody ModerationDecisionRequest request,
            HttpServletRequest httpRequest) {
        return adminService.reject(
                authentication.getName(),
                messageId,
                request.reason(),
                requestId(httpRequest));
    }

    @PostMapping("/messages/{messageId}/restore")
    public AdminService.AdminMessageView restore(
            Authentication authentication,
            @PathVariable String messageId,
            @Valid @RequestBody ModerationDecisionRequest request,
            HttpServletRequest httpRequest) {
        return adminService.restore(
                authentication.getName(),
                messageId,
                request.reason(),
                requestId(httpRequest));
    }

    @GetMapping("/reports")
    public List<AdminService.ReportView> reports() {
        return adminService.openReports();
    }

    @PostMapping("/reports/{reportId}/resolve")
    public AdminService.ReportView resolveReport(
            Authentication authentication,
            @PathVariable String reportId,
            @Valid @RequestBody ReportDecisionRequest request,
            HttpServletRequest httpRequest) {
        return adminService.resolveReport(
                authentication.getName(),
                reportId,
                request.action(),
                request.reason(),
                requestId(httpRequest));
    }

    private String requestId(HttpServletRequest request) {
        Object value = request.getAttribute(RequestIdFilter.ATTRIBUTE);
        return value == null ? "unknown" : value.toString();
    }

    public record ModerationDecisionRequest(
            @NotBlank @Size(max = 500) String reason) {
    }

    public record ReportDecisionRequest(
            @NotBlank
            @jakarta.validation.constraints.Pattern(regexp = "^(HIDE|DISMISS)$")
            String action,
            @NotBlank @Size(max = 500) String reason) {
    }
}
