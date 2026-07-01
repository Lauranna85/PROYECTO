package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.Arrays;
import java.util.List;

public class MemberRepositoryImpl implements MemberDirectorySearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<Member> searchDirectoryByQuery(String query) {
        String normalizedQuery = normalizeQuery(query);
        List<String> tokens = Arrays.stream(normalizedQuery.split(" "))
                .filter(token -> !token.isBlank())
                .toList();

        if (tokens.isEmpty()) {
            return List.of();
        }

        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        var criteriaQuery = criteriaBuilder.createQuery(Member.class);
        Root<Member> member = criteriaQuery.from(Member.class);
        member.fetch("roles", JoinType.LEFT);

        Predicate[] tokenPredicates = tokens.stream()
                .map(token -> buildTokenPredicate(criteriaBuilder, member, token))
                .toArray(Predicate[]::new);

        criteriaQuery.select(member)
                .distinct(true)
                .where(criteriaBuilder.and(
                        criteriaBuilder.notEqual(member.get("accountStatus"), AccountStatus.DISABLED),
                        criteriaBuilder.and(tokenPredicates)
                ))
                .orderBy(
                        criteriaBuilder.asc(member.get("lastName")),
                        criteriaBuilder.asc(member.get("firstName")),
                        criteriaBuilder.asc(member.get("id"))
                );

        return entityManager.createQuery(criteriaQuery).getResultList();
    }

    private Predicate buildTokenPredicate(CriteriaBuilder criteriaBuilder, Root<Member> member, String token) {
        String pattern = "%" + token + "%";

        return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(member.get("firstName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(member.get("lastName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(member.get("licenseNumber")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(member.get("email")), pattern)
        );
    }

    private String normalizeQuery(String query) {
        if (query == null) {
            return "";
        }

        return query.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ");
    }
}
