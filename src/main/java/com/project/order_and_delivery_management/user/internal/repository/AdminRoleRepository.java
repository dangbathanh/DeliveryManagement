package com.project.order_and_delivery_management.user.internal.repository;

import com.project.order_and_delivery_management.user.internal.entity.AdminRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdminRoleRepository extends JpaRepository<AdminRole, Long> {
    Optional<AdminRole> findByCode(String code);
}
