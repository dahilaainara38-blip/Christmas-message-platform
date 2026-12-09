package com.christmaswish.platform.publicapi;

import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
public class PlatformStatusController {

    private final Clock clock;
    private final String version;

    public PlatformStatusController(
            Clock clock,
            @Value("${info.app.version:dev}") String version) {
        this.clock = clock;
        this.version = version;
    }

    @GetMapping("/status")
    public PlatformStatus status() {
        return new PlatformStatus(
                "Christmas Wish",
                version,
                "initializing",
                Instant.now(clock));
    }

    public record PlatformStatus(
            String name,
            String version,
            String phase,
            Instant serverTime) {
    }
}
