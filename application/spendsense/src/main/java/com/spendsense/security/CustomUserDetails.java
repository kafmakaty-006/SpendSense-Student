package com.spendsense.security;

import com.spendsense.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String password;
    private final String currencyCode;
    private final String currencySymbol;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.id = user.getId();
        this.fullName = user.getFullName();
        this.email = user.getEmail();
        this.password = user.getPasswordHash();
        this.currencyCode = user.getCurrency() != null ? user.getCurrency().getCurrencyCode() : "GHS";
        this.currencySymbol = user.getCurrency() != null ? user.getCurrency().getSymbol() : "GH₵";
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_STUDENT"));
    }

    public CustomUserDetails(Long id, String fullName, String email, String password,
                             String currencyCode, String currencySymbol) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.currencyCode = currencyCode;
        this.currencySymbol = currencySymbol;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_STUDENT"));
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String getCurrencySymbol() {
        return currencySymbol;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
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
        return true;
    }
}

