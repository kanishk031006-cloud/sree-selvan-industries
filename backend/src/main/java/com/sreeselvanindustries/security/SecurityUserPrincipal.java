package com.sreeselvanindustries.security;

import com.sreeselvanindustries.users.UserStatus;
import com.sreeselvanindustries.users.UserType;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class SecurityUserPrincipal implements UserDetails {

    private final UUID userId;
    private final String email;
    private final String phone;
    private final String fullName;
    private final String passwordHash;
    private final UserType userType;
    private final UserStatus status;
    private final boolean active;
    private final UUID customerId;
    private final UUID employeeId;
    private final Set<String> roleCodes;
    private final Set<String> permissionCodes;
    private final Collection<? extends GrantedAuthority> authorities;

    public SecurityUserPrincipal(
            UUID userId,
            String email,
            String phone,
            String fullName,
            String passwordHash,
            UserType userType,
            UserStatus status,
            boolean active,
            UUID customerId,
            UUID employeeId,
            Set<String> roleCodes,
            Set<String> permissionCodes,
            Collection<? extends GrantedAuthority> authorities
    ) {
        this.userId = userId;
        this.email = email;
        this.phone = phone;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.userType = userType;
        this.status = status;
        this.active = active;
        this.customerId = customerId;
        this.employeeId = employeeId;
        this.roleCodes = roleCodes;
        this.permissionCodes = permissionCodes;
        this.authorities = authorities;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getFullName() {
        return fullName;
    }

    public UserType getUserType() {
        return userType;
    }

    public UserStatus getStatus() {
        return status;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public Set<String> getRoleCodes() {
        return roleCodes;
    }

    public Set<String> getPermissionCodes() {
        return permissionCodes;
    }

    public boolean hasRole(String roleCode) {
        return roleCodes.contains(roleCode);
    }

    public boolean hasAnyRole(String... codes) {
        for (String code : codes) {
            if (roleCodes.contains(code)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email != null ? email : phone;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != UserStatus.LOCKED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active && status == UserStatus.ACTIVE;
    }
}
