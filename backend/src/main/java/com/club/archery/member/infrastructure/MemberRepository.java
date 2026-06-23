package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.AccountStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @Override
    @EntityGraph(attributePaths = "roles")
    Optional<Member> findById(Long id);

    Optional<Member> findByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<Member> findByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    boolean existsByDni(String dni);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByDniIgnoreCase(String dni);

    List<Member> findAllByAccountStatusOrderByCreatedAtAsc(AccountStatus accountStatus);
}
