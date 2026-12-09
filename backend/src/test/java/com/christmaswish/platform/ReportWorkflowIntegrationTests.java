package com.christmaswish.platform;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.christmaswish.platform.admin.AdminRoleBootstrap;
import com.jayway.jsonpath.JsonPath;
import java.sql.Timestamp;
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
class ReportWorkflowIntegrationTests {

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
                    JSON_OBJECT('schemaVersion', 1, 'templateKey', 'christmas-tree'),
                    'PUBLISHED', current_timestamp, current_timestamp, current_timestamp)
                """,
                TEMPLATE_ID,
                FESTIVAL_ID);
    }

    @Test
    void reportsHidesRestoresAndDismissesWithAudit() throws Exception {
        MockHttpSession owner = registerAndLogin("report-owner@example.com", "树主人", false);
        MockHttpSession admin = registerAndLogin("admin@example.com", "审核员", true);

        MvcResult create = mockMvc.perform(post("/api/v1/walls")
                        .session(owner)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "举报测试树",
                                  "recipientName": "朋友",
                                  "intro": "用于举报流程测试",
                                  "unlockAt": "%s"
                                }
                                """.formatted(Instant.now().plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isOk())
                .andReturn();
        String wallId = JsonPath.read(create.getResponse().getContentAsString(), "$.id");
        MvcResult publish = mockMvc.perform(post("/api/v1/walls/{wallId}/publish", wallId)
                        .session(owner)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andReturn();
        String shareCode = JsonPath.read(
                publish.getResponse().getContentAsString(),
                "$.shareCode");

        mockMvc.perform(post("/api/v1/public/walls/{shareCode}/messages", shareCode)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "一条需要举报测试的祝福。",
                                  "senderName": "朋友",
                                  "displayMode": "NAMED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageCount").value(1));

        jdbcTemplate.update(
                "update message_wall set unlock_at = ? where id = ?",
                Timestamp.from(Instant.now().minusSeconds(2)),
                wallId);
        MvcResult messages = mockMvc.perform(get("/api/v1/walls/{wallId}/messages", wallId)
                        .session(owner))
                .andExpect(status().isOk())
                .andReturn();
        String messageId = JsonPath.read(
                messages.getResponse().getContentAsString(),
                "$[0].id");

        mockMvc.perform(post(
                        "/api/v1/walls/{wallId}/messages/{messageId}/reports",
                        wallId,
                        messageId)
                        .session(owner)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reasonCode": "INAPPROPRIATE", "detail": "不适合公开展示"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));

        mockMvc.perform(get("/api/v1/admin/reports").session(owner))
                .andExpect(status().isForbidden());

        MvcResult reports = mockMvc.perform(get("/api/v1/admin/reports").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].messageStatus").value("APPROVED"))
                .andReturn();
        String reportId = JsonPath.read(
                reports.getResponse().getContentAsString(),
                "$[0].id");

        mockMvc.perform(post("/api/v1/admin/reports/{reportId}/resolve", reportId)
                        .session(admin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action": "HIDE", "reason": "举报成立，隐藏留言"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageStatus").value("HIDDEN"));

        mockMvc.perform(get("/api/v1/public/walls/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageCount").value(0))
                .andExpect(jsonPath("$.decorations.length()").value(0));

        mockMvc.perform(post("/api/v1/admin/messages/{messageId}/restore", messageId)
                        .session(admin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "复核后恢复展示"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"));

        mockMvc.perform(get("/api/v1/public/walls/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageCount").value(1));

        MvcResult secondReport = mockMvc.perform(post(
                        "/api/v1/walls/{wallId}/messages/{messageId}/reports",
                        wallId,
                        messageId)
                        .session(owner)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reasonCode": "OTHER", "detail": "再次举报用于驳回测试"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String secondReportId = JsonPath.read(
                secondReport.getResponse().getContentAsString(),
                "$.reportId");

        mockMvc.perform(post("/api/v1/admin/reports/{reportId}/resolve", secondReportId)
                        .session(admin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action": "DISMISS", "reason": "举报不成立"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageStatus").value("APPROVED"));

        Integer auditCount = jdbcTemplate.queryForObject(
                "select count(*) from audit_log",
                Integer.class);
        if (auditCount == null || auditCount != 3) {
            throw new AssertionError("expected three audit records, got " + auditCount);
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
}
