package com.sreeselvanindustries.security;

import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.employees.EmployeeEntity;
import com.sreeselvanindustries.employees.EmployeeRepository;
import com.sreeselvanindustries.users.PermissionEntity;
import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository
    ) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        UserEntity user = userRepository.findByEmailOrPhoneWithRoles(identifier)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return buildPrincipal(user);
    }

    @Transactional(readOnly = true)
    public SecurityUserPrincipal loadPrincipalByUserId(UUID userId) {
        UserEntity user = userRepository.findWithRolesById(userId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return buildPrincipal(user);
    }

    public SecurityUserPrincipal buildPrincipal(UserEntity user) {
        Set<String> roleCodes = new HashSet<>();
        Set<String> permissionCodes = new HashSet<>();
        Set<GrantedAuthority> authorities = new HashSet<>();

        for (RoleEntity role : user.getRoles()) {
            roleCodes.add(role.getCode());
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getCode()));
            for (PermissionEntity perm : role.getPermissions()) {
                permissionCodes.add(perm.getCode());
                authorities.add(new SimpleGrantedAuthority(perm.getCode()));
            }
        }

        UUID customerId = customerRepository.findByUserIdAndDeletedAtIsNull(user.getId())
                .map(CustomerEntity::getId)
                .orElse(null);

        UUID employeeId = employeeRepository.findByUserIdAndDeletedAtIsNull(user.getId())
                .map(EmployeeEntity::getId)
                .orElse(null);

        return new SecurityUserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                user.getFullName(),
                user.getPasswordHash(),
                user.getUserType(),
                user.getStatus(),
                user.isActive(),
                customerId,
                employeeId,
                Set.copyOf(roleCodes),
                Set.copyOf(permissionCodes),
                Set.copyOf(authorities)
        );
    }
}
