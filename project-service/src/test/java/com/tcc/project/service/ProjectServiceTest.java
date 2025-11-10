package com.tcc.project.service;

import com.tcc.project.model.Project;
import com.tcc.project.repository.ProjectRepository;
import com.tcc.project.events.ProjectEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProjectService Tests")
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ProjectService projectService;

    private Project testProject;
    private UUID projectId;
    private UUID ownerId;
    private String projectName;
    private LocalDate startDate;

    @BeforeEach
    void setUp() {
        projectId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        projectName = "Test Project";
        startDate = LocalDate.now();

        testProject = Project.builder()
                .id(projectId)
                .name(projectName)
                .description("Test Description")
                .status(Project.ProjectStatus.PLANNING)
                .startDate(startDate)
                .ownerId(ownerId)
                .ownerName("John Doe")
                .tasks(new ArrayList<>())
                .teamMembers(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("Should get all projects successfully")
    void testGetAllProjects() {
        // Given
        List<Project> projects = Arrays.asList(testProject);
        when(projectRepository.findAll()).thenReturn(projects);

        // When
        List<Project> result = projectService.getAllProjects();

        // Then
        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0)).isEqualTo(testProject);

        verify(projectRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should get project by id successfully")
    void testGetProjectById() {
        // Given
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));

        // When
        Project result = projectService.getProjectById(projectId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(projectId);
        assertThat(result.getName()).isEqualTo(projectName);

        verify(projectRepository, times(1)).findById(projectId);
    }

    @Test
    @DisplayName("Should throw exception when project not found")
    void testGetProjectByIdNotFound() {
        // Given
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> projectService.getProjectById(projectId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Proyecto no encontrado");

        verify(projectRepository, times(1)).findById(projectId);
    }

    @Test
    @DisplayName("Should create project successfully")
    void testCreateProject() {
        // Given
        Project newProject = Project.builder()
                .name(projectName)
                .description("New Project Description")
                .startDate(startDate)
                .ownerId(ownerId)
                .ownerName("John Doe")
                .build();

        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(projectId);
            return project;
        });

        // When
        Project result = projectService.createProject(newProject);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(projectId);
        assertThat(result.getName()).isEqualTo(projectName);
        assertThat(result.getStatus()).isEqualTo(Project.ProjectStatus.PLANNING);

        verify(projectRepository, times(1)).save(any(Project.class));

        // Verify event was published
        ArgumentCaptor<ProjectEvent> eventCaptor = ArgumentCaptor.forClass(ProjectEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        ProjectEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getProject()).isEqualTo(result);
        assertThat(publishedEvent.getEventType()).isEqualTo(ProjectEvent.EventType.CREATED);
    }

    @Test
    @DisplayName("Should throw exception when creating project without name")
    void testCreateProjectWithoutName() {
        // Given
        Project newProject = Project.builder()
                .description("Description")
                .startDate(startDate)
                .ownerId(ownerId)
                .build();
        newProject.setName(null);

        // When/Then
        assertThatThrownBy(() -> projectService.createProject(newProject))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El nombre del proyecto es requerido");

        verify(projectRepository, never()).save(any(Project.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Should throw exception when creating project with empty name")
    void testCreateProjectWithEmptyName() {
        // Given
        Project newProject = Project.builder()
                .name("   ")
                .description("Description")
                .startDate(startDate)
                .ownerId(ownerId)
                .build();

        // When/Then
        assertThatThrownBy(() -> projectService.createProject(newProject))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El nombre del proyecto es requerido");

        verify(projectRepository, never()).save(any(Project.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Should throw exception when creating project without start date")
    void testCreateProjectWithoutStartDate() {
        // Given
        Project newProject = Project.builder()
                .name(projectName)
                .description("Description")
                .ownerId(ownerId)
                .build();
        newProject.setStartDate(null);

        // When/Then
        assertThatThrownBy(() -> projectService.createProject(newProject))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La fecha de inicio es requerida");

        verify(projectRepository, never()).save(any(Project.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Should throw exception when creating project without owner id")
    void testCreateProjectWithoutOwnerId() {
        // Given
        Project newProject = Project.builder()
                .name(projectName)
                .description("Description")
                .startDate(startDate)
                .build();
        newProject.setOwnerId(null);

        // When/Then
        assertThatThrownBy(() -> projectService.createProject(newProject))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El ID del dueño es requerido");

        verify(projectRepository, never()).save(any(Project.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Should update project successfully")
    void testUpdateProject() {
        // Given
        Project updatedProject = Project.builder()
                .name("Updated Project Name")
                .description("Updated Description")
                .status(Project.ProjectStatus.IN_PROGRESS)
                .startDate(startDate)
                .endDate(startDate.plusDays(30))
                .build();

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));
        when(projectRepository.save(any(Project.class))).thenReturn(testProject);

        // When
        Project result = projectService.updateProject(projectId, updatedProject);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Updated Project Name");
        assertThat(result.getDescription()).isEqualTo("Updated Description");
        assertThat(result.getStatus()).isEqualTo(Project.ProjectStatus.IN_PROGRESS);

        verify(projectRepository, times(1)).findById(projectId);
        verify(projectRepository, times(1)).save(any(Project.class));

        // Verify event was published
        ArgumentCaptor<ProjectEvent> eventCaptor = ArgumentCaptor.forClass(ProjectEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        ProjectEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getEventType()).isEqualTo(ProjectEvent.EventType.UPDATED);
    }

    @Test
    @DisplayName("Should publish COMPLETED event when project status is COMPLETED")
    void testUpdateProjectToCompleted() {
        // Given
        Project updatedProject = Project.builder()
                .name(projectName)
                .description("Description")
                .status(Project.ProjectStatus.COMPLETED)
                .startDate(startDate)
                .build();

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setStatus(Project.ProjectStatus.COMPLETED);
            return project;
        });

        // When
        Project result = projectService.updateProject(projectId, updatedProject);

        // Then
        assertThat(result).isNotNull();

        // Verify COMPLETED event was published
        ArgumentCaptor<ProjectEvent> eventCaptor = ArgumentCaptor.forClass(ProjectEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        ProjectEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getEventType()).isEqualTo(ProjectEvent.EventType.COMPLETED);
    }

    @Test
    @DisplayName("Should delete project successfully")
    void testDeleteProject() {
        // Given
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));

        // When
        projectService.deleteProject(projectId);

        // Then
        verify(projectRepository, times(1)).findById(projectId);
        verify(projectRepository, times(1)).deleteById(projectId);

        // Verify event was published
        ArgumentCaptor<ProjectEvent> eventCaptor = ArgumentCaptor.forClass(ProjectEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        ProjectEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getProject()).isEqualTo(testProject);
        assertThat(publishedEvent.getEventType()).isEqualTo(ProjectEvent.EventType.DELETED);
    }

    @Test
    @DisplayName("Should initialize tasks and teamMembers lists when creating project")
    void testCreateProjectInitializesLists() {
        // Given
        Project newProject = Project.builder()
                .name(projectName)
                .description("Description")
                .startDate(startDate)
                .ownerId(ownerId)
                .build();
        newProject.setTasks(null);
        newProject.setTeamMembers(null);

        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(projectId);
            return project;
        });

        // When
        Project result = projectService.createProject(newProject);

        // Then
        assertThat(result.getTasks()).isNotNull();
        assertThat(result.getTeamMembers()).isNotNull();
        assertThat(result.getTasks()).isEmpty();
        assertThat(result.getTeamMembers()).isEmpty();
    }

    @Test
    @DisplayName("Should set default status to PLANNING when creating project without status")
    void testCreateProjectSetsDefaultStatus() {
        // Given
        Project newProject = Project.builder()
                .name(projectName)
                .description("Description")
                .startDate(startDate)
                .ownerId(ownerId)
                .build();
        newProject.setStatus(null);

        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(projectId);
            return project;
        });

        // When
        Project result = projectService.createProject(newProject);

        // Then
        assertThat(result.getStatus()).isEqualTo(Project.ProjectStatus.PLANNING);
    }
}


