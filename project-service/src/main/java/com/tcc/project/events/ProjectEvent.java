package com.tcc.project.events;

import com.tcc.project.model.Project;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class ProjectEvent extends ApplicationEvent {

    private final Project project;
    private final EventType eventType;

    public ProjectEvent(Object source, Project project, EventType eventType) {
        super(source);
        this.project = project;
        this.eventType = eventType;
    }

    public enum EventType {
        CREATED,
        UPDATED,
        DELETED,
        COMPLETED
    }
}

