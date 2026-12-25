package com.project.delivery.shipper.internal.security;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.security.Principal;
import java.util.Collection;
import java.util.List;

public class ShipperUserDetails implements UserDetails, Principal {

    private final ShipperAuthenticationSnapshot snapshot;
    private final Collection<? extends GrantedAuthority> authorities;

    public ShipperUserDetails(ShipperAuthenticationSnapshot snapshot) {
        this.snapshot = snapshot;
        this.authorities = List.of(new SimpleGrantedAuthority(AccountType.SHIPPER.accountAuthority()));
    }

    public Long getId() { return snapshot.id(); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return this.authorities; }

    @Override
    public String getPassword() { return snapshot.password(); }

    @Override
    public String getUsername() { return snapshot.phoneNumber(); }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() {
        return snapshot.accessStatus() != ShipperAccessStatus.INACTIVE;
    }

    @Override
    public String getName() { return snapshot.phoneNumber(); }

    public String getFullName() { return snapshot.fullName(); }

    public ShipperAccessStatus getAccessStatus() {
        return snapshot.accessStatus();
    }
}
