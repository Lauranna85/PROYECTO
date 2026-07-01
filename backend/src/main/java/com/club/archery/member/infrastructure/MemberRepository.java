package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.AccountStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long>, MemberDirectorySearchRepository {

    @Override
    @EntityGraph(attributePaths = "roles")
    Optional<Member> findById(Long id);

    Optional<Member> findByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<Member> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<Member> findByDniIgnoreCase(String dni);

    @EntityGraph(attributePaths = "roles")
    List<Member> findAllByOrderByLastNameAscFirstNameAscIdAsc();

    boolean existsByEmail(String email);

    boolean existsByDni(String dni);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByDniIgnoreCase(String dni);

    long countByAccountStatus(AccountStatus accountStatus);

    long countByAccountStatusNot(AccountStatus accountStatus);

    List<Member> findAllByAccountStatusOrderByCreatedAtAsc(AccountStatus accountStatus);
}
