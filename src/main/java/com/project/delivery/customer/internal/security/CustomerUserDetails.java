package com.project.delivery.customer.internal.security;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.AccountType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.security.Principal;
import java.util.Collection;
import java.util.List;

public class CustomerUserDetails implements UserDetails, Principal {

    private final CustomerAuthenticationSnapshot snapshot;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomerUserDetails(CustomerAuthenticationSnapshot snapshot) {
        this.snapshot = snapshot;
        this.authorities = List.of(new SimpleGrantedAuthority(AccountType.CUSTOMER.accountAuthority()));
    }

    public Long getId() { return snapshot.id(); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return this.authorities; }

    @Override
    public String getPassword() { return snapshot.password(); }

    @Override
    public String getUsername() { return snapshot.email(); }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }

    @Override
    public String getName() { return snapshot.email(); }

    public AccountStatus getAccountStatus() {
        return snapshot.accountStatus();
    }

}
