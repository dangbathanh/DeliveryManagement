package com.project.order_and_delivery_management.user.internal.repository;

import com.project.order_and_delivery_management.user.internal.entity.AdminAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdminAccountRepository extends JpaRepository<AdminAccount, Long> {
    Optional<AdminAccount> findByEmail(String email);

    boolean existsByEmail(String email);
}
