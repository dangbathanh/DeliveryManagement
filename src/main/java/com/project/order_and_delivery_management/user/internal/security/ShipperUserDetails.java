package com.project.order_and_delivery_management.user.internal.security;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.security.Principal;
import java.util.Collection;
import java.util.List;

public class ShipperUserDetails implements UserDetails, Principal {

    private final ShipperPrincipal principal;
    private final Collection<? extends GrantedAuthority> authorities;

    public ShipperUserDetails(ShipperPrincipal principal) {
        this.principal = principal;
        this.authorities = List.of(new SimpleGrantedAuthority(AuthDomain.SHIPPER.accountAuthority()));
    }

    public Long getId() { return principal.id(); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return this.authorities; }

    @Override
    public String getPassword() { return principal.password(); }

    @Override
    public String getUsername() { return principal.phoneNumber(); }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() {
        return principal.accountStatus() != AccountStatus.INACTIVE;
    }

    @Override
    public String getName() { return principal.phoneNumber(); }

    public String getFullName() { return principal.fullName(); }

    public AccountStatus getAccountStatus() {
        return principal.accountStatus();
    }
}
