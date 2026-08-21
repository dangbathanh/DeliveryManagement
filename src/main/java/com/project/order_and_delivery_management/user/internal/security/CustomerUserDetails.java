package com.project.order_and_delivery_management.user.internal.security;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.security.Principal;
import java.util.Collection;
import java.util.List;

public class CustomerUserDetails implements UserDetails, Principal {

    private final CustomerPrincipal principal;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomerUserDetails(CustomerPrincipal principal) {
        this.principal = principal;
        this.authorities = List.of(new SimpleGrantedAuthority(AuthDomain.CUSTOMER.accountAuthority()));
    }

    public Long getId() { return principal.id(); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return this.authorities; }

    @Override
    public String getPassword() { return principal.password(); }

    @Override
    public String getUsername() { return principal.email(); }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }

    @Override
    public String getName() { return principal.email(); }

    public AccountStatus getAccountStatus() {
        return principal.accountStatus();
    }

}
