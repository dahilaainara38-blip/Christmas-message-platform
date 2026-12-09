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
@RequestMapping("/api/v1/admin/messages")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/quarantine")
    public List<AdminService.AdminMessageView> quarantineQueue() {
        return adminService.quarantineQueue();
    }

    @PostMapping("/{messageId}/approve")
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

    @PostMapping("/{messageId}/reject")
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

    private String requestId(HttpServletRequest request) {
        Object value = request.getAttribute(RequestIdFilter.ATTRIBUTE);
        return value == null ? "unknown" : value.toString();
    }

    public record ModerationDecisionRequest(
            @NotBlank @Size(max = 500) String reason) {
    }
}
