package com.tcc.project.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tcc.project.model.Project;
import com.tcc.project.service.JwtService;
import com.tcc.project.service.ProjectService;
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

@WebMvcTest(ProjectController.class)
@DisplayName("ProjectController Tests")
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProjectService projectService;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private Project testProject;
    private UUID projectId;
    private UUID ownerId;
    private String token;

    @BeforeEach
    void setUp() {
        projectId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        token = "Bearer valid.token.here";

        testProject = Project.builder()
                .id(projectId)
                .name("Test Project")
                .description("Test Description")
                .status(Project.ProjectStatus.PLANNING)
                .startDate(LocalDate.now())
                .ownerId(ownerId)
                .ownerName("John Doe")
                .build();

        // Configurar ObjectMapper para manejar LocalDate
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    @DisplayName("Should get all projects successfully")
    void testGetAllProjects() throws Exception {
        // Given
        List<Project> projects = Arrays.asList(testProject);
        when(projectService.getAllProjects()).thenReturn(projects);
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(get("/projects")
                .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(projectId.toString()))
                .andExpect(jsonPath("$[0].name").value("Test Project"));
    }

    @Test
    @DisplayName("Should get project by id successfully")
    void testGetProjectById() throws Exception {
        // Given
        when(projectService.getProjectById(projectId)).thenReturn(testProject);
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(get("/projects/{id}", projectId)
                .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId.toString()))
                .andExpect(jsonPath("$.name").value("Test Project"));
    }

    @Test
    @DisplayName("Should create project successfully")
    void testCreateProject() throws Exception {
        // Given
        Project newProject = Project.builder()
                .name("New Project")
                .description("New Description")
                .startDate(LocalDate.now())
                .ownerId(ownerId)
                .ownerName("John Doe")
                .build();

        when(projectService.createProject(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(projectId);
            return project;
        });
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(post("/projects")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(newProject)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(projectId.toString()))
                .andExpect(jsonPath("$.name").value("New Project"));
    }

    @Test
    @DisplayName("Should update project successfully")
    void testUpdateProject() throws Exception {
        // Given
        Project updatedProject = Project.builder()
                .name("Updated Project")
                .description("Updated Description")
                .status(Project.ProjectStatus.IN_PROGRESS)
                .startDate(LocalDate.now())
                .build();

        when(projectService.updateProject(any(UUID.class), any(Project.class))).thenReturn(testProject);
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(put("/projects/{id}", projectId)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatedProject)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId.toString()));
    }

    @Test
    @DisplayName("Should delete project successfully")
    void testDeleteProject() throws Exception {
        // Given
        when(jwtService.validateToken(any())).thenReturn(true);
        when(jwtService.getUserIdFromToken(any())).thenReturn(ownerId);

        // When/Then
        mockMvc.perform(delete("/projects/{id}", projectId)
                .header("Authorization", token))
                .andExpect(status().isNoContent());
    }
}

