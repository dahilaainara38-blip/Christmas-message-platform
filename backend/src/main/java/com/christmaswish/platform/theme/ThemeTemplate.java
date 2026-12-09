package com.christmaswish.platform.theme;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "theme_template")
public class ThemeTemplate {

    @Id
    @Column(length = 26, nullable = false)
    private String id;

    @Column(name = "festival_id", nullable = false, length = 26)
    private String festivalId;

    @Column(name = "template_key", nullable = false, length = 64)
    private String templateKey;

    @Column(name = "template_version", nullable = false)
    private int templateVersion;

    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Column(name = "renderer_key", nullable = false, length = 80)
    private String rendererKey;

    @Column(name = "config_schema_version", nullable = false)
    private int configSchemaVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private Map<String, Object> capabilities;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "default_config", nullable = false, columnDefinition = "json")
    private Map<String, Object> defaultConfig;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ThemeTemplate() {
    }

    public String getId() {
        return id;
    }

    public String getFestivalId() {
        return festivalId;
    }

    public String getTemplateKey() {
        return templateKey;
    }

    public int getTemplateVersion() {
        return templateVersion;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getRendererKey() {
        return rendererKey;
    }

    public int getConfigSchemaVersion() {
        return configSchemaVersion;
    }

    public Map<String, Object> getCapabilities() {
        return capabilities;
    }

    public Map<String, Object> getDefaultConfig() {
        return defaultConfig;
    }
}
