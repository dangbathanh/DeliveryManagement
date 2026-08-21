package com.project.order_and_delivery_management.user.internal.security;

import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service("shipperUserDetailsService")
@RequiredArgsConstructor
public class ShipperUserDetailsService implements UserDetailsService {

    private final ShipperRepository shipperRepository;

    @Override
    @Transactional
    public UserDetails loadUserByUsername(@NonNull String phoneNumber) throws UsernameNotFoundException {
        Shipper shipper = shipperRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản Shipper"));

        shipper.restoreExpiredSuspension(Instant.now());

        ShipperPrincipal principal = new ShipperPrincipal(
                shipper.getId(),
                shipper.getPhoneNumber(),
                shipper.getPassword(),
                shipper.getFullName(),
                shipper.getAccountStatus()
        );

        return new ShipperUserDetails(principal);
    }
}