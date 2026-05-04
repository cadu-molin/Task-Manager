package br.com.taskmanager.project.repository;

import br.com.taskmanager.project.domain.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @Query("""
        SELECT DISTINCT p FROM Project p
        JOIN p.members m
        WHERE m.user.id = :userId
        """)
    Page<Project> findAllByMemberUserId(UUID userId, Pageable pageable);
}
