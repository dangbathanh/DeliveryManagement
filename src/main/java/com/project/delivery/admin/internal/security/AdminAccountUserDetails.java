package com.project.delivery.admin.internal.security;

import com.project.delivery.core.constant.AccountType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public class AdminAccountUserDetails implements UserDetails, Principal {

    private final AdminAuthenticationSnapshot snapshot;
    private final Collection<? extends GrantedAuthority> authorities;

    public AdminAccountUserDetails(AdminAuthenticationSnapshot snapshot) {
        this.snapshot = snapshot;

        List<SimpleGrantedAuthority> authorityList = new ArrayList<>();
        authorityList.add(new SimpleGrantedAuthority(AccountType.ADMIN.accountAuthority()));
        snapshot.roles().forEach(role ->
                authorityList.add(new SimpleGrantedAuthority("ROLE_" + role))
        );
        this.authorities = authorityList;
    }

    public Long getId() {
        return snapshot.id();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return snapshot.password();
    }

    @Override
    public String getUsername() {
        return snapshot.email();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return snapshot.active();
    }

    @Override
    public String getName() {
        return snapshot.email();
    }

    public Set<String> getRoles() {
        return snapshot.roles();
    }
}
