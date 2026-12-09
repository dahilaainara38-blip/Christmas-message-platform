package com.christmaswish.platform.message;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/api/v1/public/walls/{shareCode}/messages")
    public MessageService.SubmitResult submit(
            @PathVariable String shareCode,
            @Valid @RequestBody MessageRequest request) {
        return messageService.submit(
                shareCode,
                new MessageService.SubmitCommand(
                        request.content(),
                        request.senderName(),
                        request.displayMode()));
    }

    @GetMapping("/api/v1/walls/{wallId}/messages")
    public List<MessageService.PrivateMessage> ownerMessages(
            Authentication authentication,
            @PathVariable String wallId) {
        return messageService.ownerMessages(authentication.getName(), wallId);
    }

    @PostMapping("/api/v1/walls/{wallId}/messages/{messageId}/open")
    public MessageService.PrivateMessage open(
            Authentication authentication,
            @PathVariable String wallId,
            @PathVariable String messageId) {
        return messageService.openMessage(
                authentication.getName(),
                wallId,
                messageId);
    }

    @DeleteMapping("/api/v1/walls/{wallId}/messages/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            Authentication authentication,
            @PathVariable String wallId,
            @PathVariable String messageId) {
        messageService.deleteMessage(
                authentication.getName(),
                wallId,
                messageId);
    }

    public record MessageRequest(
            @NotBlank @Size(max = 500) String content,
            @Size(max = 20) String senderName,
            @NotBlank
            @Pattern(
                    regexp = "^(ANONYMOUS|NAMED)$",
                    message = "留言身份只能是匿名或实名。")
            String displayMode) {
    }
}
