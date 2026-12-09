package com.christmaswish.platform.wall;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/walls")
public class WallController {

    private final WallService wallService;

    public WallController(WallService wallService) {
        this.wallService = wallService;
    }

    @GetMapping("/my")
    public List<WallService.WallSummary> mine(Authentication authentication) {
        return wallService.listMine(authentication.getName());
    }

    @PostMapping
    public WallService.WallDetail create(
            Authentication authentication,
            @Valid @RequestBody WallRequest request) {
        return wallService.create(authentication.getName(), request.toCreateCommand());
    }

    @GetMapping("/{wallId}")
    public WallService.WallDetail detail(
            Authentication authentication,
            @PathVariable String wallId) {
        return wallService.detailForOwner(authentication.getName(), wallId);
    }

    @PutMapping("/{wallId}")
    public WallService.WallDetail update(
            Authentication authentication,
            @PathVariable String wallId,
            @Valid @RequestBody WallRequest request) {
        return wallService.update(authentication.getName(), wallId, request.toUpdateCommand());
    }

    @PostMapping("/{wallId}/publish")
    public WallService.WallDetail publish(
            Authentication authentication,
            @PathVariable String wallId) {
        return wallService.publish(authentication.getName(), wallId);
    }

    @PutMapping("/{wallId}/accepting-messages")
    public WallService.WallDetail acceptingMessages(
            Authentication authentication,
            @PathVariable String wallId,
            @Valid @RequestBody AcceptingMessagesRequest request) {
        return wallService.setAcceptingMessages(
                authentication.getName(),
                wallId,
                request.accepting());
    }

    public record WallRequest(
            @NotBlank @Size(max = 60) String title,
            @Size(max = 40) String recipientName,
            @Size(max = 160) String intro,
            @NotNull @Future Instant unlockAt) {

        WallService.CreateWallCommand toCreateCommand() {
            return new WallService.CreateWallCommand(title, recipientName, intro, unlockAt);
        }

        WallService.UpdateWallCommand toUpdateCommand() {
            return new WallService.UpdateWallCommand(title, recipientName, intro, unlockAt);
        }
    }

    public record AcceptingMessagesRequest(boolean accepting) {
    }
}
