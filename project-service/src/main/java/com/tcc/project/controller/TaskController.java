package com.tcc.project.controller;

import com.tcc.project.model.Task;
import com.tcc.project.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/projects/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    public ResponseEntity<List<Task>> getTasksByProject(
            @PathVariable UUID projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID assignedTo) {
        
        List<Task> tasks = taskService.getTasksByProjectId(projectId);
        // TODO: Implementar filtrado
        return ResponseEntity.ok(tasks);
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<Task> getTaskById(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId) {
        Task task = taskService.getTaskById(projectId, taskId);
        return ResponseEntity.ok(task);
    }

    @PostMapping
    public ResponseEntity<Task> createTask(
            @PathVariable UUID projectId,
            @RequestBody Task task) {
        Task created = taskService.createTask(projectId, task);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<Task> updateTask(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @RequestBody Task task) {
        Task updated = taskService.updateTask(projectId, taskId, task);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId) {
        taskService.deleteTask(projectId, taskId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{taskId}/assign")
    public ResponseEntity<Task> assignTask(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @RequestBody AssignTaskRequest request) {
        Task assigned = taskService.assignTask(
                projectId, 
                taskId, 
                request.getAssignedToId(), 
                request.getAssignedToName()
        );
        return ResponseEntity.ok(assigned);
    }

    public static class AssignTaskRequest {
        private UUID assignedToId;
        private String assignedToName;

        public UUID getAssignedToId() {
            return assignedToId;
        }

        public void setAssignedToId(UUID assignedToId) {
            this.assignedToId = assignedToId;
        }

        public String getAssignedToName() {
            return assignedToName;
        }

        public void setAssignedToName(String assignedToName) {
            this.assignedToName = assignedToName;
        }
    }
}

