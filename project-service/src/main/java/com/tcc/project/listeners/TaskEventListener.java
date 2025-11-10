package com.tcc.project.listeners;

import com.tcc.project.events.TaskEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TaskEventListener {

    @EventListener
    @Async
    public void handleTaskCreated(TaskEvent event) {
        if (event.getEventType() == TaskEvent.EventType.CREATED) {
            log.info("📢 Task created event: {} - {}", 
                event.getTask().getId(), event.getTask().getTitle());
            // TODO: Notificar al usuario asignado
        }
    }

    @EventListener
    @Async
    public void handleTaskAssigned(TaskEvent event) {
        if (event.getEventType() == TaskEvent.EventType.ASSIGNED) {
            log.info("📢 Task assigned event: {} to user: {}", 
                event.getTask().getId(), event.getTask().getAssignedToId());
            // TODO: Enviar notificación al usuario
        }
    }

    @EventListener
    @Async
    public void handleTaskStatusChanged(TaskEvent event) {
        if (event.getEventType() == TaskEvent.EventType.STATUS_CHANGED) {
            log.info("📢 Task status changed event: {} - {} -> {}", 
                event.getTask().getId(), event.getTask().getTitle(), event.getTask().getStatus());
        }
    }

    @EventListener
    @Async
    public void handleTaskCompleted(TaskEvent event) {
        if (event.getEventType() == TaskEvent.EventType.COMPLETED) {
            log.info("📢 Task completed event: {} - {}", 
                event.getTask().getId(), event.getTask().getTitle());
            // TODO: Actualizar métricas del proyecto
        }
    }
}

