package com.christmaswish.platform.wall;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "wall_theme")
public class WallTheme {

    @Id
    @Column(name = "wall_id", length = 26, nullable = false)
    private String wallId;

    @Column(name = "schema_version", nullable = false)
    private int schemaVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private Map<String, Object> config;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "optimistic_version", nullable = false)
    private long optimisticVersion;

    protected WallTheme() {
    }

    public WallTheme(String wallId, int schemaVersion, Map<String, Object> config) {
        this.wallId = wallId;
        this.schemaVersion = schemaVersion;
        this.config = config;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public Map<String, Object> getConfig() {
        return config;
    }

    public int getSchemaVersion() {
        return schemaVersion;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateConfig(Map<String, Object> nextConfig) {
        this.config = new LinkedHashMap<>(nextConfig);
        this.updatedAt = Instant.now();
    }
}
