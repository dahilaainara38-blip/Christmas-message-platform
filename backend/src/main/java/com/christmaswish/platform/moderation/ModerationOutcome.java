package com.christmaswish.platform.moderation;

public record ModerationOutcome(
        boolean approved,
        String reasonCode) {
}
