package com.christmaswish.platform;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.christmaswish.platform.admin.AdminRoleBootstrap;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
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
class ContentModerationIntegrationTests {

    private static final String FESTIVAL_ID = "01JZZZZZZZZZZZZZZZZZZZZZ00";
    private static final String TEMPLATE_ID = "01JZZZZZZZZZZZZZZZZZZZZZ01";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AdminRoleBootstrap adminRoleBootstrap;

    @BeforeEach
    void setUpCatalog() {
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
                    JSON_OBJECT('backgrounds', JSON_ARRAY('snow-night')),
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
    void quarantinesApprovesAndRejectsWithoutLeakingIntoPublicTree() throws Exception {
        MockHttpSession ownerSession = registerAndLogin(
                "moderation-owner@example.com",
                "树主人",
                false);
        MockHttpSession adminSession = registerAndLogin(
                "admin@example.com",
                "审核员",
                true);

        MvcResult createResult = mockMvc.perform(post("/api/v1/walls")
                        .session(ownerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "需要审核的圣诞树",
                                  "recipientName": "朋友",
                                  "intro": "请认真留下祝福",
                                  "unlockAt": "%s"
                                }
                                """.formatted(Instant.now().plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isOk())
                .andReturn();
        String wallId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        MvcResult publishResult = mockMvc.perform(post("/api/v1/walls/{wallId}/publish", wallId)
                        .session(ownerSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andReturn();
        String shareCode = JsonPath.read(
                publishResult.getResponse().getContentAsString(),
                "$.shareCode");

        mockMvc.perform(get("/api/v1/admin/messages/quarantine")
                        .session(ownerSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        MvcResult firstQuarantine = submit(shareCode, "这是违规示例内容");
        String firstMessageId = findQuarantinedMessageId(adminSession);
        if (firstMessageId == null) {
            throw new AssertionError("quarantined message not found");
        }

        mockMvc.perform(get("/api/v1/public/walls/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageCount").value(0))
                .andExpect(jsonPath("$.decorations.length()").value(0));

        mockMvc.perform(post("/api/v1/admin/messages/{messageId}/approve", firstMessageId)
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "人工复核后允许展示"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"));

        mockMvc.perform(get("/api/v1/public/walls/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageCount").value(1))
                .andExpect(jsonPath("$.decorations.length()").value(1))
                .andExpect(jsonPath("$.content").doesNotExist());

        submit(shareCode, "另一个违规示例");
        String secondMessageId = findQuarantinedMessageId(adminSession);
        mockMvc.perform(post("/api/v1/admin/messages/{messageId}/reject", secondMessageId)
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "内容不符合社区规范"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("REJECTED"));

        mockMvc.perform(get("/api/v1/public/walls/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageCount").value(1));

        Integer auditCount = jdbcTemplate.queryForObject(
                "select count(*) from audit_log",
                Integer.class);
        if (auditCount == null || auditCount != 2) {
            throw new AssertionError("expected two audit records, got " + auditCount);
        }

        if (firstQuarantine.getResponse().getContentAsString().contains("messageId")) {
            throw new AssertionError("public submission response leaked a message id");
        }
    }

    private MockHttpSession registerAndLogin(
            String email,
            String nickname,
            boolean admin) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "winterwish2026",
                                  "nickname": "%s"
                                }
                                """.formatted(email, nickname)))
                .andExpect(status().isOk());

        if (admin) {
            adminRoleBootstrap.run(new DefaultApplicationArguments());
        }

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "winterwish2026"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) login.getRequest().getSession(false);
    }

    private MvcResult submit(String shareCode, String content) throws Exception {
        return mockMvc.perform(post("/api/v1/public/walls/{shareCode}/messages", shareCode)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "%s",
                                  "senderName": null,
                                  "displayMode": "ANONYMOUS"
                                }
                                """.formatted(content)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(true))
                .andExpect(jsonPath("$.decoration").doesNotExist())
                .andReturn();
    }

    private String findQuarantinedMessageId(MockHttpSession adminSession) throws Exception {
        MvcResult queue = mockMvc.perform(get("/api/v1/admin/messages/quarantine")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andReturn();
        String body = queue.getResponse().getContentAsString();
        if ("[]".equals(body)) {
            throw new AssertionError("quarantine queue is empty");
        }
        return JsonPath.read(body, "$[0].id");
    }
}
