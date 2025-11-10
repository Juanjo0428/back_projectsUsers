package com.tcc.project.service;

import com.tcc.project.model.Task;
import com.tcc.project.repository.TaskRepository;
import com.tcc.project.events.TaskEvent;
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
@DisplayName("TaskService Tests")
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TaskService taskService;

    private Task testTask;
    private UUID taskId;
    private UUID projectId;
    private UUID assignedUserId;
    private String taskTitle;

    @BeforeEach
    void setUp() {
        taskId = UUID.randomUUID();
        projectId = UUID.randomUUID();
        assignedUserId = UUID.randomUUID();
        taskTitle = "Test Task";

        testTask = Task.builder()
                .id(taskId)
                .title(taskTitle)
                .description("Test Task Description")
                .status(Task.TaskStatus.TODO)
                .priority(Task.TaskPriority.MEDIUM)
                .projectId(projectId)
                .assignedToId(assignedUserId)
                .assignedToName("John Doe")
                .dueDate(LocalDate.now().plusDays(7))
                .estimatedHours(8)
                .tags(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("Should get tasks by project id successfully")
    void testGetTasksByProjectId() {
        // Given
        List<Task> tasks = Arrays.asList(testTask);
        when(taskRepository.findByProjectId(projectId)).thenReturn(tasks);

        // When
        List<Task> result = taskService.getTasksByProjectId(projectId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0)).isEqualTo(testTask);

        verify(taskRepository, times(1)).findByProjectId(projectId);
    }

    @Test
    @DisplayName("Should initialize tags list when getting tasks")
    void testGetTasksByProjectIdInitializesTags() {
        // Given
        testTask.setTags(null);
        List<Task> tasks = Arrays.asList(testTask);
        when(taskRepository.findByProjectId(projectId)).thenReturn(tasks);

        // When
        List<Task> result = taskService.getTasksByProjectId(projectId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.get(0).getTags()).isNotNull();

        verify(taskRepository, times(1)).findByProjectId(projectId);
    }

    @Test
    @DisplayName("Should get task by id successfully")
    void testGetTaskById() {
        // Given
        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));

        // When
        Task result = taskService.getTaskById(projectId, taskId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(taskId);
        assertThat(result.getTitle()).isEqualTo(taskTitle);
        assertThat(result.getProjectId()).isEqualTo(projectId);

        verify(taskRepository, times(1)).findByIdWithTags(taskId);
    }

    @Test
    @DisplayName("Should throw exception when task not found")
    void testGetTaskByIdNotFound() {
        // Given
        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> taskService.getTaskById(projectId, taskId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Tarea no encontrada");

        verify(taskRepository, times(1)).findByIdWithTags(taskId);
    }

    @Test
    @DisplayName("Should throw exception when task belongs to different project")
    void testGetTaskByIdWrongProject() {
        // Given
        UUID differentProjectId = UUID.randomUUID();
        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));

        // When/Then
        assertThatThrownBy(() -> taskService.getTaskById(differentProjectId, taskId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Tarea no encontrada");

        verify(taskRepository, times(1)).findByIdWithTags(taskId);
    }

    @Test
    @DisplayName("Should create task successfully")
    void testCreateTask() {
        // Given
        Task newTask = Task.builder()
                .title(taskTitle)
                .description("New Task Description")
                .projectId(projectId)
                .build();

        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(taskId);
            return task;
        });

        // When
        Task result = taskService.createTask(projectId, newTask);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(taskId);
        assertThat(result.getTitle()).isEqualTo(taskTitle);
        assertThat(result.getProjectId()).isEqualTo(projectId);
        assertThat(result.getStatus()).isEqualTo(Task.TaskStatus.TODO);
        assertThat(result.getPriority()).isEqualTo(Task.TaskPriority.MEDIUM);

        verify(taskRepository, times(1)).save(any(Task.class));

        // Verify event was published
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        TaskEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getTask()).isEqualTo(result);
        assertThat(publishedEvent.getEventType()).isEqualTo(TaskEvent.EventType.CREATED);
    }

    @Test
    @DisplayName("Should throw exception when creating task without title")
    void testCreateTaskWithoutTitle() {
        // Given
        Task newTask = Task.builder()
                .description("Description")
                .projectId(projectId)
                .build();
        newTask.setTitle(null);

        // When/Then
        assertThatThrownBy(() -> taskService.createTask(projectId, newTask))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El título de la tarea es requerido");

        verify(taskRepository, never()).save(any(Task.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Should throw exception when creating task with empty title")
    void testCreateTaskWithEmptyTitle() {
        // Given
        Task newTask = Task.builder()
                .title("   ")
                .description("Description")
                .projectId(projectId)
                .build();

        // When/Then
        assertThatThrownBy(() -> taskService.createTask(projectId, newTask))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El título de la tarea es requerido");

        verify(taskRepository, never()).save(any(Task.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Should set default status to TODO when creating task without status")
    void testCreateTaskSetsDefaultStatus() {
        // Given
        Task newTask = Task.builder()
                .title(taskTitle)
                .description("Description")
                .projectId(projectId)
                .build();
        newTask.setStatus(null);

        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(taskId);
            return task;
        });

        // When
        Task result = taskService.createTask(projectId, newTask);

        // Then
        assertThat(result.getStatus()).isEqualTo(Task.TaskStatus.TODO);
    }

    @Test
    @DisplayName("Should set default priority to MEDIUM when creating task without priority")
    void testCreateTaskSetsDefaultPriority() {
        // Given
        Task newTask = Task.builder()
                .title(taskTitle)
                .description("Description")
                .projectId(projectId)
                .build();
        newTask.setPriority(null);

        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(taskId);
            return task;
        });

        // When
        Task result = taskService.createTask(projectId, newTask);

        // Then
        assertThat(result.getPriority()).isEqualTo(Task.TaskPriority.MEDIUM);
    }

    @Test
    @DisplayName("Should initialize tags list when creating task")
    void testCreateTaskInitializesTags() {
        // Given
        Task newTask = Task.builder()
                .title(taskTitle)
                .description("Description")
                .projectId(projectId)
                .build();
        newTask.setTags(null);

        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(taskId);
            return task;
        });

        // When
        Task result = taskService.createTask(projectId, newTask);

        // Then
        assertThat(result.getTags()).isNotNull();
        assertThat(result.getTags()).isEmpty();
    }

    @Test
    @DisplayName("Should update task successfully")
    void testUpdateTask() {
        // Given
        Task updatedTask = Task.builder()
                .title("Updated Task Title")
                .description("Updated Description")
                .status(Task.TaskStatus.IN_PROGRESS)
                .priority(Task.TaskPriority.HIGH)
                .assignedToId(assignedUserId)
                .assignedToName("John Doe")
                .build();

        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setStatus(Task.TaskStatus.IN_PROGRESS);
            return task;
        });

        // When
        Task result = taskService.updateTask(projectId, taskId, updatedTask);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Updated Task Title");
        assertThat(result.getDescription()).isEqualTo("Updated Description");
        assertThat(result.getStatus()).isEqualTo(Task.TaskStatus.IN_PROGRESS);

        verify(taskRepository, times(1)).findByIdWithTags(taskId);
        verify(taskRepository, times(1)).save(any(Task.class));

        // Verify event was published (STATUS_CHANGED + UPDATED porque no cambió la asignación)
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(2)).publishEvent(eventCaptor.capture());
        List<TaskEvent> publishedEvents = eventCaptor.getAllValues();
        assertThat(publishedEvents).hasSize(2);
        assertThat(publishedEvents).anyMatch(event -> 
            event.getEventType() == TaskEvent.EventType.STATUS_CHANGED
        );
        assertThat(publishedEvents).anyMatch(event -> 
            event.getEventType() == TaskEvent.EventType.UPDATED
        );
    }

    @Test
    @DisplayName("Should publish COMPLETED event when task status changes to DONE")
    void testUpdateTaskToCompleted() {
        // Given
        Task updatedTask = Task.builder()
                .title(taskTitle)
                .status(Task.TaskStatus.DONE)
                .assignedToId(assignedUserId)
                .assignedToName("John Doe")
                .build();

        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setStatus(Task.TaskStatus.DONE);
            return task;
        });

        // When
        Task result = taskService.updateTask(projectId, taskId, updatedTask);

        // Then
        assertThat(result).isNotNull();

        // Verify COMPLETED event was published (COMPLETED + UPDATED porque no cambió la asignación)
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(2)).publishEvent(eventCaptor.capture());
        List<TaskEvent> publishedEvents = eventCaptor.getAllValues();
        assertThat(publishedEvents).anyMatch(event -> 
            event.getEventType() == TaskEvent.EventType.COMPLETED
        );
        assertThat(publishedEvents).anyMatch(event -> 
            event.getEventType() == TaskEvent.EventType.UPDATED
        );
    }

    @Test
    @DisplayName("Should publish STATUS_CHANGED event when task status changes")
    void testUpdateTaskStatusChanged() {
        // Given
        Task updatedTask = Task.builder()
                .title(taskTitle)
                .status(Task.TaskStatus.IN_PROGRESS)
                .assignedToId(assignedUserId)
                .assignedToName("John Doe")
                .build();

        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setStatus(Task.TaskStatus.IN_PROGRESS);
            return task;
        });

        // When
        Task result = taskService.updateTask(projectId, taskId, updatedTask);

        // Then
        assertThat(result).isNotNull();

        // Verify STATUS_CHANGED event was published (STATUS_CHANGED + UPDATED porque no cambió la asignación)
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(2)).publishEvent(eventCaptor.capture());
        List<TaskEvent> publishedEvents = eventCaptor.getAllValues();
        assertThat(publishedEvents).anyMatch(event -> 
            event.getEventType() == TaskEvent.EventType.STATUS_CHANGED
        );
        assertThat(publishedEvents).anyMatch(event -> 
            event.getEventType() == TaskEvent.EventType.UPDATED
        );
    }

    @Test
    @DisplayName("Should publish ASSIGNED event when task is assigned")
    void testUpdateTaskAssigned() {
        // Given
        UUID newAssignedUserId = UUID.randomUUID();
        Task updatedTask = Task.builder()
                .title(taskTitle)
                .status(Task.TaskStatus.TODO)
                .assignedToId(newAssignedUserId)
                .assignedToName("Jane Doe")
                .build();

        testTask.setAssignedToId(null); // Task was not assigned before
        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setAssignedToId(newAssignedUserId);
            task.setAssignedToName("Jane Doe");
            return task;
        });

        // When
        Task result = taskService.updateTask(projectId, taskId, updatedTask);

        // Then
        assertThat(result).isNotNull();

        // Verify ASSIGNED event was published (ASSIGNED porque cambió la asignación y no cambió el estado)
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        TaskEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getEventType()).isEqualTo(TaskEvent.EventType.ASSIGNED);
    }

    @Test
    @DisplayName("Should delete task successfully")
    void testDeleteTask() {
        // Given
        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));

        // When
        taskService.deleteTask(projectId, taskId);

        // Then
        verify(taskRepository, times(1)).findByIdWithTags(taskId);
        verify(taskRepository, times(1)).delete(testTask);

        // Verify event was published
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        TaskEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getTask()).isEqualTo(testTask);
        assertThat(publishedEvent.getEventType()).isEqualTo(TaskEvent.EventType.DELETED);
    }

    @Test
    @DisplayName("Should assign task successfully")
    void testAssignTask() {
        // Given
        UUID newAssignedUserId = UUID.randomUUID();
        String assignedToName = "Jane Doe";
        testTask.setAssignedToId(null);

        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setAssignedToId(newAssignedUserId);
            task.setAssignedToName(assignedToName);
            return task;
        });

        // When
        Task result = taskService.assignTask(projectId, taskId, newAssignedUserId, assignedToName);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getAssignedToId()).isEqualTo(newAssignedUserId);
        assertThat(result.getAssignedToName()).isEqualTo(assignedToName);

        verify(taskRepository, times(1)).findByIdWithTags(taskId);
        verify(taskRepository, times(1)).save(any(Task.class));

        // Verify ASSIGNED event was published
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        TaskEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getEventType()).isEqualTo(TaskEvent.EventType.ASSIGNED);
    }

    @Test
    @DisplayName("Should publish ASSIGNED event when reassigning task to different user")
    void testAssignTaskReassign() {
        // Given
        UUID newAssignedUserId = UUID.randomUUID();
        String assignedToName = "Jane Doe";

        when(taskRepository.findByIdWithTags(taskId)).thenReturn(Optional.of(testTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setAssignedToId(newAssignedUserId);
            task.setAssignedToName(assignedToName);
            return task;
        });

        // When
        Task result = taskService.assignTask(projectId, taskId, newAssignedUserId, assignedToName);

        // Then
        assertThat(result).isNotNull();

        // Verify ASSIGNED event was published
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        TaskEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getEventType()).isEqualTo(TaskEvent.EventType.ASSIGNED);
    }
}

