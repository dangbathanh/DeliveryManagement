package com.project.delivery.shipper.internal.security;

import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("shipperUserDetailsService")
@RequiredArgsConstructor
public class ShipperUserDetailsService implements UserDetailsService {

    private final ShipperRepository shipperRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(@NonNull String phoneNumber) throws UsernameNotFoundException {
        Shipper shipper = shipperRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản Shipper"));

        ShipperAuthenticationSnapshot snapshot =
                new ShipperAuthenticationSnapshot(
                        shipper.getId(),
                        shipper.getPhoneNumber(),
                        shipper.getPassword(),
                        shipper.getFullName(),
                        shipper.getAccessStatus()
                );

        return new ShipperUserDetails(snapshot);
    }
}
