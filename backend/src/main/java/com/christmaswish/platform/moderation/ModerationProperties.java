package com.christmaswish.platform.moderation;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.moderation")
public class ModerationProperties {

    private List<String> blockedTerms = new ArrayList<>();

    public List<String> getBlockedTerms() {
        return blockedTerms;
    }

    public void setBlockedTerms(List<String> blockedTerms) {
        this.blockedTerms = blockedTerms;
    }
}
