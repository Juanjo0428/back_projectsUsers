package com.tcc.project.listeners;

import com.tcc.project.events.ProjectEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ProjectEventListener {

    @EventListener
    @Async
    public void handleProjectCreated(ProjectEvent event) {
        if (event.getEventType() == ProjectEvent.EventType.CREATED) {
            log.info("📢 Project created event: {} - {}", 
                event.getProject().getId(), event.getProject().getName());
            // TODO: Enviar notificación, actualizar analytics, etc.
        }
    }

    @EventListener
    @Async
    public void handleProjectUpdated(ProjectEvent event) {
        if (event.getEventType() == ProjectEvent.EventType.UPDATED) {
            log.info("📢 Project updated event: {} - {}", 
                event.getProject().getId(), event.getProject().getName());
            // TODO: Sincronizar con Analytics Service
        }
    }

    @EventListener
    @Async
    public void handleProjectCompleted(ProjectEvent event) {
        if (event.getEventType() == ProjectEvent.EventType.COMPLETED) {
            log.info("📢 Project completed event: {} - {}", 
                event.getProject().getId(), event.getProject().getName());
            // TODO: Generar reporte final, notificar stakeholders
        }
    }

    @EventListener
    @Async
    public void handleProjectDeleted(ProjectEvent event) {
        if (event.getEventType() == ProjectEvent.EventType.DELETED) {
            log.info("📢 Project deleted event: {} - {}", 
                event.getProject().getId(), event.getProject().getName());
        }
    }
}

