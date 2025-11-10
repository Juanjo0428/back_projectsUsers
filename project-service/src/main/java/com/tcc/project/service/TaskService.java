package com.tcc.project.service;

import com.tcc.project.model.Task;
import com.tcc.project.repository.TaskRepository;
import com.tcc.project.events.TaskEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private final ApplicationEventPublisher eventPublisher;

    private final TaskRepository taskRepository;

    @Transactional(readOnly = true)
    public List<Task> getTasksByProjectId(UUID projectId) {
        // La consulta con JOIN FETCH carga las tags automáticamente dentro de la transacción
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        // Forzar inicialización de tags dentro de la transacción para asegurar que estén cargadas
        tasks.forEach(task -> {
            // Acceder a las tags dentro de la transacción para forzar su carga
            if (task.getTags() != null) {
                task.getTags().size(); // Forzar carga de la colección
            } else {
                task.setTags(new java.util.ArrayList<>());
            }
        });
        return tasks;
    }

    @Transactional(readOnly = true)
    public Task getTaskById(UUID projectId, UUID taskId) {
        // Usar consulta con JOIN FETCH para cargar tags
        Task task = taskRepository.findByIdWithTags(taskId)
                .filter(t -> t.getProjectId().equals(projectId))
                .orElseThrow(() -> new RuntimeException("Tarea no encontrada"));
        // Asegurar que las tags estén inicializadas (con JOIN FETCH y EAGER deberían estar cargadas)
        if (task.getTags() == null) {
            task.setTags(new java.util.ArrayList<>());
        } else {
            task.getTags().size(); // Forzar carga dentro de la transacción
        }
        return task;
    }

    @Transactional
    public Task createTask(UUID projectId, Task task) {
        try {
            log.debug("Creating task: title={}, projectId={}", task.getTitle(), projectId);
            
            // Validar campos requeridos
            if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
                throw new IllegalArgumentException("El título de la tarea es requerido");
            }
            
            // Asegurar que el status tenga un valor por defecto
            if (task.getStatus() == null) {
                task.setStatus(Task.TaskStatus.TODO);
            }
            
            // Asegurar que la prioridad tenga un valor por defecto
            if (task.getPriority() == null) {
                task.setPriority(Task.TaskPriority.MEDIUM);
            }
            
            // Asegurar que las tags estén inicializadas
            if (task.getTags() == null) {
                task.setTags(new java.util.ArrayList<>());
            }
            
            // Setear el projectId (viene del path variable)
            task.setProjectId(projectId);
            
            Task saved = taskRepository.save(task);
            log.info("Task created successfully: id={}, title={}, projectId={}", saved.getId(), saved.getTitle(), projectId);
            
            // Publicar evento de forma asíncrona para no bloquear
            try {
                eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.CREATED));
            } catch (Exception e) {
                log.warn("Error publishing task event: {}", e.getMessage());
                // No fallar la creación por un error en el evento
            }
            
            return saved;
        } catch (Exception e) {
            log.error("Error creating task: ", e);
            throw e;
        }
    }

    @Transactional
    public Task updateTask(UUID projectId, UUID taskId, Task task) {
        Task existingTask = getTaskById(projectId, taskId);
        Task.TaskStatus oldStatus = existingTask.getStatus();
        UUID oldAssignedTo = existingTask.getAssignedToId();
        
        existingTask.setTitle(task.getTitle());
        existingTask.setDescription(task.getDescription());
        existingTask.setStatus(task.getStatus());
        existingTask.setPriority(task.getPriority());
        existingTask.setAssignedToId(task.getAssignedToId());
        existingTask.setAssignedToName(task.getAssignedToName());
        existingTask.setDueDate(task.getDueDate());
        existingTask.setEstimatedHours(task.getEstimatedHours());
        existingTask.setActualHours(task.getActualHours());
        existingTask.setTags(task.getTags());
        
        Task saved = taskRepository.save(existingTask);
        
        // Publicar eventos según cambios
        if (oldStatus != saved.getStatus()) {
            if (saved.getStatus() == Task.TaskStatus.DONE) {
                eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.COMPLETED));
            } else {
                eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.STATUS_CHANGED));
            }
        }
        
        if (oldAssignedTo == null && saved.getAssignedToId() != null) {
            eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.ASSIGNED));
        } else if (oldAssignedTo != null && !oldAssignedTo.equals(saved.getAssignedToId())) {
            eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.ASSIGNED));
        } else {
            eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.UPDATED));
        }
        
        log.info("Task updated: {} in project: {}", taskId, projectId);
        return saved;
    }

    @Transactional
    public void deleteTask(UUID projectId, UUID taskId) {
        Task task = getTaskById(projectId, taskId);
        taskRepository.delete(task);
        eventPublisher.publishEvent(new TaskEvent(this, task, TaskEvent.EventType.DELETED));
        log.info("Task deleted: {} in project: {}", taskId, projectId);
    }

    @Transactional
    public Task assignTask(UUID projectId, UUID taskId, UUID assignedToId, String assignedToName) {
        Task task = getTaskById(projectId, taskId);
        UUID oldAssignedTo = task.getAssignedToId();
        
        task.setAssignedToId(assignedToId);
        task.setAssignedToName(assignedToName);
        
        Task saved = taskRepository.save(task);
        
        // Publicar evento si la asignación cambió
        if (oldAssignedTo == null && saved.getAssignedToId() != null) {
            eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.ASSIGNED));
        } else if (oldAssignedTo != null && !oldAssignedTo.equals(saved.getAssignedToId())) {
            eventPublisher.publishEvent(new TaskEvent(this, saved, TaskEvent.EventType.ASSIGNED));
        }
        
        log.info("Task {} assigned to user {} in project: {}", taskId, assignedToId, projectId);
        return saved;
    }
}

