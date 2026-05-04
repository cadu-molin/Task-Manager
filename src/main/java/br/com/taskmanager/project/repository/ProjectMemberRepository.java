package br.com.taskmanager.project.repository;

import br.com.taskmanager.project.domain.MemberRole;
import br.com.taskmanager.project.domain.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID> {

    boolean existsByProjectIdAndUserId(UUID projectId, UUID userId);

    @Query("SELECT m.role FROM ProjectMember m WHERE m.project.id = :projectId AND m.user.id = :userId")
    Optional<MemberRole> findRoleByProjectIdAndUserId(UUID projectId, UUID userId);
}
