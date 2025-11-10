package com.tcc.project.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tcc.project.model.Task;
import com.tcc.project.service.JwtService;
import com.tcc.project.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
@DisplayName("TaskController Tests")
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TaskService taskService;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private Task testTask;
    private UUID taskId;
    private UUID projectId;
    private UUID ownerId;
    private String token;

    @BeforeEach
    void setUp() {
        taskId = UUID.randomUUID();
        projectId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        token = "Bearer valid.token.here";

        testTask = Task.builder()
                .id(taskId)
                .title("Test Task")
                .description("Test Description")
                .status(Task.TaskStatus.TODO)
                .priority(Task.TaskPriority.MEDIUM)
                .projectId(projectId)
                .dueDate(LocalDate.now().plusDays(7))
                .build();

        // Configurar ObjectMapper para manejar LocalDate
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    @DisplayName("Should get tasks by project id successfully")
    void testGetTasksByProjectId() throws Exception {
        // Given
        List<Task> tasks = Arrays.asList(testTask);
        when(taskService.getTasksByProjectId(projectId)).thenReturn(tasks);
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(get("/projects/{projectId}/tasks", projectId)
                .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(taskId.toString()))
                .andExpect(jsonPath("$[0].title").value("Test Task"));
    }

    @Test
    @DisplayName("Should get task by id successfully")
    void testGetTaskById() throws Exception {
        // Given
        when(taskService.getTaskById(projectId, taskId)).thenReturn(testTask);
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(get("/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.title").value("Test Task"));
    }

    @Test
    @DisplayName("Should create task successfully")
    void testCreateTask() throws Exception {
        // Given
        Task newTask = Task.builder()
                .title("New Task")
                .description("New Description")
                .projectId(projectId)
                .build();

        when(taskService.createTask(any(UUID.class), any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(1);
            task.setId(taskId);
            return task;
        });
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(post("/projects/{projectId}/tasks", projectId)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.title").value("New Task"));
    }

    @Test
    @DisplayName("Should update task successfully")
    void testUpdateTask() throws Exception {
        // Given
        Task updatedTask = Task.builder()
                .title("Updated Task")
                .description("Updated Description")
                .status(Task.TaskStatus.IN_PROGRESS)
                .priority(Task.TaskPriority.HIGH)
                .build();

        when(taskService.updateTask(any(UUID.class), any(UUID.class), any(Task.class))).thenReturn(testTask);
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(put("/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatedTask)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId.toString()));
    }

    @Test
    @DisplayName("Should delete task successfully")
    void testDeleteTask() throws Exception {
        // Given
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(delete("/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                .header("Authorization", token))
                .andExpect(status().isNoContent());
    }
}

