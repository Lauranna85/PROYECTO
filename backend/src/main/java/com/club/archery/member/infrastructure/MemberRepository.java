package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.AccountStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @Override
    @EntityGraph(attributePaths = "roles")
    Optional<Member> findById(Long id);

    Optional<Member> findByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<Member> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "roles")
    List<Member> findAllByOrderByLastNameAscFirstNameAscIdAsc();

    @EntityGraph(attributePaths = "roles")
    @Query("""
            select m
            from Member m
            where lower(m.firstName) like concat('%', :query, '%')
               or lower(m.lastName) like concat('%', :query, '%')
               or lower(concat(m.firstName, ' ', m.lastName)) like concat('%', :query, '%')
               or lower(concat(m.lastName, ' ', m.firstName)) like concat('%', :query, '%')
               or lower(m.licenseNumber) like concat('%', :query, '%')
            order by m.lastName asc, m.firstName asc, m.id asc
            """)
    List<Member> searchDirectoryByQuery(@Param("query") String query);

    boolean existsByEmail(String email);

    boolean existsByDni(String dni);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByDniIgnoreCase(String dni);

    List<Member> findAllByAccountStatusOrderByCreatedAtAsc(AccountStatus accountStatus);
}
