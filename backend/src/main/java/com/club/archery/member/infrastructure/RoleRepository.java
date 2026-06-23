package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.Role;
import com.club.archery.member.domain.RoleCode;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(RoleCode code);
}
