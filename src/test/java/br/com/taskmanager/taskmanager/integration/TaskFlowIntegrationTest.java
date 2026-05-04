package br.com.taskmanager.taskmanager.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskFlowIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void fullFlow_register_login_createProject_createTask_changeStatus() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Alice","email":"alice@test.com","password":"secret123"}
                    """))
            .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"alice@test.com","password":"secret123"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
            .get("accessToken").asText();
        assertThat(token).isNotBlank();

        MvcResult projectResult = mockMvc.perform(post("/api/v1/projects")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Projeto X","description":"desc"}
                    """))
            .andExpect(status().isCreated())
            .andReturn();

        String projectId = objectMapper.readTree(projectResult.getResponse().getContentAsString())
            .get("id").asText();

        MvcResult taskResult = mockMvc.perform(post("/api/v1/projects/" + projectId + "/tasks")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Tarefa 1","description":"desc","priority":"MEDIUM"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("TODO"))
            .andReturn();

        String taskId = objectMapper.readTree(taskResult.getResponse().getContentAsString())
            .get("id").asText();

        mockMvc.perform(patch("/api/v1/projects/" + projectId + "/tasks/" + taskId + "/status")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status":"IN_PROGRESS"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        MvcResult reportResult = mockMvc.perform(get("/api/v1/projects/" + projectId + "/report")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode report = objectMapper.readTree(reportResult.getResponse().getContentAsString());
        assertThat(report.get("byStatus").get("IN_PROGRESS").asLong()).isEqualTo(1);
        assertThat(report.get("byPriority").get("MEDIUM").asLong()).isEqualTo(1);
    }

    @Test
    void unauthorizedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/projects"))
            .andExpect(status().isForbidden());
    }
}
