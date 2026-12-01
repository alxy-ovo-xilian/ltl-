package com.ltl.runclub;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 关键规则测试：权限与鉴权（对应缓冲期"权限校验"技术债验收）
 * - 无 token 访问受保护接口 → HTTP 401
 * - 普通跑友访问管理员接口 → HTTP 403
 * - 管理员登录 → code=0 且拿到 token
 * 依赖种子数据账号 admin/runner1（密码 123456）。
 */
@SpringBootTest
@AutoConfigureMockMvc
class PermissionRuleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String username) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"credential\":\"123456\"}";
        MvcResult r = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode node = objectMapper.readTree(r.getResponse().getContentAsString());
        return node.path("data").path("token").asText();
    }

    @Test
    void noToken_profile_should401() throws Exception {
        mockMvc.perform(get("/api/v1/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void runner_accessAdminApi_should403() throws Exception {
        String token = login("runner1");
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_accessAdminApi_should200() throws Exception {
        String token = login("admin");
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void wrongPassword_shouldBusinessCode2001() throws Exception {
        String body = "{\"username\":\"admin\",\"credential\":\"wrong-\"}";
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2001));
    }
}
