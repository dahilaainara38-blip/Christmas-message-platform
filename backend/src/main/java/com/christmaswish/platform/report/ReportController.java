package com.christmaswish.platform.report;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {

    private final ReportingService reportingService;

    public ReportController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @PostMapping("/api/v1/walls/{wallId}/messages/{messageId}/reports")
    public ReportingService.ReportReceipt report(
            Authentication authentication,
            @PathVariable String wallId,
            @PathVariable String messageId,
            @Valid @RequestBody ReportRequest request) {
        return reportingService.report(
                authentication.getName(),
                wallId,
                messageId,
                request.reasonCode(),
                request.detail());
    }

    public record ReportRequest(
            @NotBlank
            @Pattern(regexp = "^(INAPPROPRIATE|SPAM|PRIVACY|OTHER)$")
            String reasonCode,
            @Size(max = 500)
            String detail) {
    }
}
