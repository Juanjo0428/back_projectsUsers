package com.tcc.project.repository;

import com.tcc.project.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.tags WHERE t.projectId = :projectId")
    List<Task> findByProjectId(@Param("projectId") UUID projectId);

    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.tags WHERE t.id = :taskId")
    java.util.Optional<Task> findByIdWithTags(@Param("taskId") UUID taskId);

    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.tags WHERE t.projectId = :projectId AND t.status = :status")
    List<Task> findByProjectIdAndStatus(@Param("projectId") UUID projectId, @Param("status") Task.TaskStatus status);

    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.tags WHERE t.assignedToId = :userId")
    List<Task> findByAssignedToId(@Param("userId") UUID userId);
}

