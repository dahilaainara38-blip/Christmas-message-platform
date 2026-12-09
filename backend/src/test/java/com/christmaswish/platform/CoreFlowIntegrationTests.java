package com.christmaswish.platform;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

import com.jayway.jsonpath.JsonPath;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@ActiveProfiles("test")
@AutoConfigureMockMvc
@SpringBootTest
class CoreFlowIntegrationTests {

    private static final String FESTIVAL_ID = "01JZZZZZZZZZZZZZZZZZZZZZ00";
    private static final String TEMPLATE_ID = "01JZZZZZZZZZZZZZZZZZZZZZ01";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void seedCatalog() {
        jdbcTemplate.update("delete from content_report");
        jdbcTemplate.update("delete from share_asset");
        jdbcTemplate.update("delete from wall_decoration");
        jdbcTemplate.update("delete from wall_message");
        jdbcTemplate.update("delete from wall_theme");
        jdbcTemplate.update("delete from message_wall");
        jdbcTemplate.update("delete from audit_log");
        jdbcTemplate.update("delete from theme_template");
        jdbcTemplate.update("delete from festival");
        jdbcTemplate.update("delete from app_user");

        jdbcTemplate.update("""
                insert into festival (id, code, name, description, enabled, created_at, updated_at)
                values (?, 'CHRISTMAS', '圣诞节', '测试节日', true, current_timestamp, current_timestamp)
                """, FESTIVAL_ID);
        jdbcTemplate.update("""
                insert into theme_template (
                    id, festival_id, template_key, template_version, display_name, renderer_key,
                    config_schema_version, capabilities, default_config, status, published_at,
                    created_at, updated_at
                )
                values (?, ?, 'christmas-tree', 1, '冬夜森林', 'christmas-tree-v1',
                    1,
                    JSON_OBJECT(
                        'backgrounds', JSON_ARRAY('snow-night', 'forest-dawn'),
                        'palettes', JSON_ARRAY('winter-wonderland', 'champagne-gold', 'snow-silver'),
                        'toppers', JSON_ARRAY('star', 'snowflake', 'ribbon')
                    ),
                    JSON_OBJECT(
                        'schemaVersion', 1,
                        'templateKey', 'christmas-tree',
                        'templateVersion', 1,
                        'palette', 'winter-wonderland',
                        'background', 'snow-night',
                        'topper', 'star'
                    ),
                    'PUBLISHED', current_timestamp, current_timestamp, current_timestamp)
                """,
                TEMPLATE_ID,
                FESTIVAL_ID);
    }

    @Test
    void completesCreateShareSubmitAndUnlockWithoutLeakingLockedContent() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "owner@example.com",
                                  "password": "winterwish2026",
                                  "nickname": "树主人"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner@example.com"));

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "owner@example.com",
                                  "password": "winterwish2026"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession ownerSession = (MockHttpSession) loginResult.getRequest().getSession(false);

        String unlockAt = Instant.now().plus(1, ChronoUnit.DAYS).toString();
        MvcResult createResult = mockMvc.perform(post("/api/v1/walls")
                        .session(ownerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "给你的一棵圣诞树",
                                  "recipientName": "小满",
                                  "intro": "愿所有美好如约而至",
                                  "unlockAt": "%s"
                                }
                                """.formatted(unlockAt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleStatus").value("DRAFT"))
                .andReturn();
        String wallId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        MvcResult publishResult = mockMvc.perform(post("/api/v1/walls/{wallId}/publish", wallId)
                        .session(ownerSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleStatus").value("PUBLISHED"))
                .andReturn();
        String shareCode = JsonPath.read(
                publishResult.getResponse().getContentAsString(),
                "$.shareCode");

        mockMvc.perform(get("/api/v1/public/themes/christmas-tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateKey").value("christmas-tree"))
                .andExpect(jsonPath("$.options.backgrounds.length()").value(2))
                .andExpect(jsonPath("$.options.palettes.length()").value(3))
                .andExpect(jsonPath("$.options.toppers.length()").value(3));

        mockMvc.perform(get("/api/v1/walls/{wallId}/theme", wallId)
                        .session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.config.background").value("snow-night"))
                .andExpect(jsonPath("$.config.palette").value("winter-wonderland"))
                .andExpect(jsonPath("$.config.topper").value("star"));

        mockMvc.perform(put("/api/v1/walls/{wallId}/theme", wallId)
                        .session(ownerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "background": "forest-dawn",
                                  "palette": "champagne-gold",
                                  "topper": "snowflake"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.config.background").value("forest-dawn"))
                .andExpect(jsonPath("$.config.palette").value("champagne-gold"))
                .andExpect(jsonPath("$.config.topper").value("snowflake"));

        mockMvc.perform(put("/api/v1/walls/{wallId}/theme", wallId)
                        .session(ownerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "background": "not-a-theme",
                                  "palette": "champagne-gold",
                                  "topper": "snowflake"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_THEME_OPTION"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "friend@example.com",
                                  "password": "winterwish2026",
                                  "nickname": "朋友"
                                }
                                """))
                .andExpect(status().isOk());
        MvcResult friendLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "friend@example.com",
                                  "password": "winterwish2026"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession friendSession =
                (MockHttpSession) friendLogin.getRequest().getSession(false);
        mockMvc.perform(get("/api/v1/walls/{wallId}", wallId)
                        .session(friendSession))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/walls/{wallId}/theme", wallId)
                        .session(friendSession))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/public/walls/{shareCode}/messages", shareCode)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "愿你平安喜乐，万事胜意。",
                                  "senderName": null,
                                  "displayMode": "ANONYMOUS"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(true))
                .andExpect(jsonPath("$.messageCount").value(1));

        mockMvc.perform(get("/api/v1/public/walls/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.messageCount").value(1))
                .andExpect(jsonPath("$.decorations.length()").value(1))
                .andExpect(jsonPath("$.theme.background").value("forest-dawn"))
                .andExpect(jsonPath("$.theme.palette").value("champagne-gold"))
                .andExpect(jsonPath("$.theme.topper").value("snowflake"))
                .andExpect(jsonPath("$.content").doesNotExist())
                .andExpect(jsonPath("$.senderName").doesNotExist());

        mockMvc.perform(get("/share/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"))
                .andExpect(content().string(containsString("og:title")))
                .andExpect(content().string(containsString(shareCode)))
                .andExpect(content().string(
                        org.hamcrest.Matchers.not(containsString("愿你平安喜乐"))));
        mockMvc.perform(get("/api/v1/public/walls/{shareCode}/share/qr", shareCode))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
        mockMvc.perform(get("/api/v1/public/walls/{shareCode}/share/poster", shareCode))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
        mockMvc.perform(get("/api/v1/public/walls/{shareCode}/share/og-image", shareCode))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        mockMvc.perform(get("/api/v1/walls/{wallId}/messages", wallId)
                        .session(ownerSession))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("MESSAGE_LOCKED"));

        jdbcTemplate.update(
                "update message_wall set unlock_at = ? where id = ?",
                Timestamp.from(Instant.now().minusSeconds(2)),
                wallId);

        mockMvc.perform(get("/api/v1/walls/{wallId}/messages", wallId)
                        .session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("愿你平安喜乐，万事胜意。"))
                .andExpect(jsonPath("$[0].senderName").doesNotExist())
                .andExpect(jsonPath("$[0].displayMode").value("ANONYMOUS"))
                .andExpect(jsonPath("$[0].openedAt").doesNotExist());

        String messageId = jdbcTemplate.queryForObject(
                "select id from wall_message where wall_id = ?",
                String.class,
                wallId);
        MvcResult openedResult = mockMvc.perform(post(
                                "/api/v1/walls/{wallId}/messages/{messageId}/open",
                                wallId,
                                messageId)
                        .session(ownerSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openedAt").isNotEmpty())
                .andReturn();
        String openedAt = JsonPath.read(
                openedResult.getResponse().getContentAsString(),
                "$.openedAt");

        mockMvc.perform(post("/api/v1/walls/{wallId}/messages/{messageId}/open", wallId, messageId)
                        .session(ownerSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openedAt").value(openedAt));

        mockMvc.perform(get("/api/v1/walls/{wallId}/messages", wallId)
                        .session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].openedAt").value(openedAt));

        mockMvc.perform(delete(
                        "/api/v1/walls/{wallId}/messages/{messageId}",
                        wallId,
                        messageId)
                        .session(ownerSession)
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/walls/{wallId}/messages", wallId)
                        .session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/public/walls/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageCount").value(0))
                .andExpect(jsonPath("$.decorations.length()").value(0));

        mockMvc.perform(get("/api/v1/walls/{wallId}/messages", wallId))
                .andExpect(status().isUnauthorized());
    }
}
