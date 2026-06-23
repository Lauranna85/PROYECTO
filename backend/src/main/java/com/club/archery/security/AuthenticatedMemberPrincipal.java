package com.club.archery.security;

import com.club.archery.member.domain.Member;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record AuthenticatedMemberPrincipal(
        Long memberId,
        String username,
        String accountStatus,
        Collection<? extends GrantedAuthority> authorities
) implements UserDetails {

    public static AuthenticatedMemberPrincipal from(Member member) {
        List<SimpleGrantedAuthority> authorities = member.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getCode().name()))
                .toList();

        return new AuthenticatedMemberPrincipal(
                member.getId(),
                member.getEmail(),
                member.getAccountStatus().name(),
                authorities
        );
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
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
