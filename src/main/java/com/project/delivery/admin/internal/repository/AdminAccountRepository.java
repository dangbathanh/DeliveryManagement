package com.project.delivery.admin.internal.repository;

import com.project.delivery.admin.internal.entity.AdminAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdminAccountRepository extends JpaRepository<AdminAccount, Long> {

    Optional<AdminAccount> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select admin
        from AdminAccount admin
        where admin.id = :id
        """)
    Optional<AdminAccount> findByIdForUpdate(@Param("id") Long id);
}
