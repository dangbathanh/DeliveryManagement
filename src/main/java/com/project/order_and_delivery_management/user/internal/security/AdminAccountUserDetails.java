package com.project.order_and_delivery_management.user.internal.security;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public class AdminAccountUserDetails implements UserDetails, Principal {

    private final AdminPrincipal principal;
    private final Collection<? extends GrantedAuthority> authorities;

    public AdminAccountUserDetails(AdminPrincipal principal) {
        this.principal = principal;

        List<SimpleGrantedAuthority> authList = new ArrayList<>();
        authList.add(new SimpleGrantedAuthority(AuthDomain.ADMIN.accountAuthority()));
            principal.roles().forEach(role ->
                    authList.add(new SimpleGrantedAuthority("ROLE_" + role))
            );
        this.authorities = authList;
    }

    public Long getId() { return principal.id(); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return this.authorities; }

    @Override
    public String getPassword() { return principal.password(); }

    @Override
    public String getUsername() { return principal.email(); } // Trả về email làm username hệ thống

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() {
        return principal.active();
    }

    @Override
    public String getName() { return principal.email(); }

    public Set<String> getRoles() {
        return principal.roles();
    }
}