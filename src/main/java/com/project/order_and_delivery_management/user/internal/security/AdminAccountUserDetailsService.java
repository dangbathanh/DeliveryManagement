package com.project.order_and_delivery_management.user.internal.security;

import com.project.order_and_delivery_management.user.internal.entity.AdminAccount;
import com.project.order_and_delivery_management.user.internal.entity.AdminRole;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.repository.AdminAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service("adminAccountUserDetailsService")
@RequiredArgsConstructor
public class AdminAccountUserDetailsService implements UserDetailsService {

    private final AdminAccountRepository adminAccountRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        AdminAccount admin = adminAccountRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản hệ thống với email: " + email));

        Set<String> roles = admin.getRoles().stream()
                .map(AdminRole::getCode)
                .collect(Collectors.toUnmodifiableSet());

        AdminPrincipal principal = new AdminPrincipal(
                admin.getId(),
                admin.getEmail(),
                admin.getPassword(),
                roles,
                admin.isActive()
        );

        return new AdminAccountUserDetails(principal);
    }

}
