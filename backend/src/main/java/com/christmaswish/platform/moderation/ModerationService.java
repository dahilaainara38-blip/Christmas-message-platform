package com.christmaswish.platform.moderation;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class ModerationService {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "(https?://|www\\.)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern REPEATED_CHARACTERS = Pattern.compile("(.)\\1{19,}");

    private final ModerationProperties properties;

    public ModerationService(ModerationProperties properties) {
        this.properties = properties;
    }

    public ModerationOutcome review(String content) {
        String normalized = content.toLowerCase(Locale.ROOT);
        for (String term : properties.getBlockedTerms()) {
            String normalizedTerm = term.trim().toLowerCase(Locale.ROOT);
            if (!normalizedTerm.isBlank() && normalized.contains(normalizedTerm)) {
                return new ModerationOutcome(false, "BLOCKED_TERM");
            }
        }

        Matcher urls = URL_PATTERN.matcher(content);
        int linkCount = 0;
        while (urls.find()) {
            linkCount++;
        }
        if (linkCount >= 2) {
            return new ModerationOutcome(false, "TOO_MANY_LINKS");
        }
        if (REPEATED_CHARACTERS.matcher(content).find()) {
            return new ModerationOutcome(false, "REPEATED_CHARACTERS");
        }
        return new ModerationOutcome(true, null);
    }
}
