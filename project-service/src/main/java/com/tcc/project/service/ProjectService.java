package com.tcc.project.service;

import com.tcc.project.model.Project;
import com.tcc.project.repository.ProjectRepository;
import com.tcc.project.events.ProjectEvent;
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
public class ProjectService {

    private final ApplicationEventPublisher eventPublisher;

    private final ProjectRepository projectRepository;

    @Transactional(readOnly = true)
    public List<Project> getAllProjects() {
        List<Project> projects = projectRepository.findAll();
        // Las listas tasks y teamMembers están con @JsonIgnore, no necesitan inicialización
        return projects;
    }

    @Transactional(readOnly = true)
    public Project getProjectById(UUID id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Proyecto no encontrado"));
        // Las listas tasks y teamMembers están con @JsonIgnore, no necesitan inicialización
        return project;
    }

    @Transactional
    public Project createProject(Project project) {
        try {
            log.debug("Creating project: name={}, ownerId={}, startDate={}", 
                    project.getName(), project.getOwnerId(), project.getStartDate());
            
            // Validar campos requeridos
            if (project.getName() == null || project.getName().trim().isEmpty()) {
                throw new IllegalArgumentException("El nombre del proyecto es requerido");
            }
            if (project.getStartDate() == null) {
                throw new IllegalArgumentException("La fecha de inicio es requerida");
            }
            if (project.getOwnerId() == null) {
                throw new IllegalArgumentException("El ID del dueño es requerido");
            }
            
            // Asegurar que el status tenga un valor por defecto
            if (project.getStatus() == null) {
                project.setStatus(Project.ProjectStatus.PLANNING);
            }
            
            // Asegurar que las listas estén inicializadas
            if (project.getTasks() == null) {
                project.setTasks(new java.util.ArrayList<>());
            }
            if (project.getTeamMembers() == null) {
                project.setTeamMembers(new java.util.ArrayList<>());
            }
            
            Project saved = projectRepository.save(project);
            log.info("Project created successfully: id={}, name={}", saved.getId(), saved.getName());
            
            // Publicar evento de forma asíncrona para no bloquear
            try {
                eventPublisher.publishEvent(new ProjectEvent(this, saved, ProjectEvent.EventType.CREATED));
            } catch (Exception e) {
                log.warn("Error publishing project event: {}", e.getMessage());
                // No fallar la creación por un error en el evento
            }
            
            return saved;
        } catch (Exception e) {
            log.error("Error creating project: ", e);
            throw e;
        }
    }

    @Transactional
    public Project updateProject(UUID id, Project project) {
        Project existingProject = getProjectById(id);
        existingProject.setName(project.getName());
        existingProject.setDescription(project.getDescription());
        existingProject.setStatus(project.getStatus());
        existingProject.setStartDate(project.getStartDate());
        existingProject.setEndDate(project.getEndDate());
        Project saved = projectRepository.save(existingProject);
        
        if (saved.getStatus() == Project.ProjectStatus.COMPLETED) {
            eventPublisher.publishEvent(new ProjectEvent(this, saved, ProjectEvent.EventType.COMPLETED));
        } else {
            eventPublisher.publishEvent(new ProjectEvent(this, saved, ProjectEvent.EventType.UPDATED));
        }
        log.info("Project updated: {}", saved.getId());
        return saved;
    }

    @Transactional
    public void deleteProject(UUID id) {
        Project project = getProjectById(id);
        projectRepository.deleteById(id);
        eventPublisher.publishEvent(new ProjectEvent(this, project, ProjectEvent.EventType.DELETED));
        log.info("Project deleted: {}", id);
    }
}

