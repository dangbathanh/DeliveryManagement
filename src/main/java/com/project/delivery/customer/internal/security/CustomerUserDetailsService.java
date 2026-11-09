package com.project.delivery.customer.internal.security;

import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("customerUserDetailsService")
@RequiredArgsConstructor
public class CustomerUserDetailsService implements UserDetailsService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(@NonNull String email) throws UsernameNotFoundException {
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản khách hàng"));

        CustomerAuthenticationSnapshot snapshot =
                new CustomerAuthenticationSnapshot(
                        customer.getId(),
                        customer.getEmail(),
                        customer.getPassword(),
                        customer.getAccountStatus()
                );

        return new CustomerUserDetails(snapshot);
    }
}
