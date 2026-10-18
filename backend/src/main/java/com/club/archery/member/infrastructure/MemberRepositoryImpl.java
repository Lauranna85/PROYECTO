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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

        criteriaQuery.select(member)
                .distinct(true)
                .where(buildDirectoryPredicate(criteriaBuilder, member, tokens))
                .orderBy(
                        criteriaBuilder.asc(member.get("lastName")),
                        criteriaBuilder.asc(member.get("firstName")),
                        criteriaBuilder.asc(member.get("id"))
                );

        return entityManager.createQuery(criteriaQuery).getResultList();
    }

    @Override
    public MemberDirectoryPage searchDirectory(String query, int page, int pageSize) {
        String normalizedQuery = normalizeQuery(query);
        List<String> tokens = Arrays.stream(normalizedQuery.split(" "))
                .filter(token -> !token.isBlank())
                .toList();
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        var idQuery = criteriaBuilder.createQuery(Long.class);
        Root<Member> member = idQuery.from(Member.class);

        idQuery.select(member.get("id"))
                .where(buildDirectoryPredicate(criteriaBuilder, member, tokens))
                .orderBy(
                        criteriaBuilder.asc(member.get("lastName")),
                        criteriaBuilder.asc(member.get("firstName")),
                        criteriaBuilder.asc(member.get("id"))
                );

        List<Long> memberIds = entityManager.createQuery(idQuery)
                .setFirstResult(page * pageSize)
                .setMaxResults(pageSize + 1)
                .getResultList();
        boolean hasMore = memberIds.size() > pageSize;
        List<Long> pageMemberIds = hasMore ? memberIds.subList(0, pageSize) : memberIds;

        if (pageMemberIds.isEmpty()) {
            return new MemberDirectoryPage(List.of(), false);
        }

        var membersQuery = criteriaBuilder.createQuery(Member.class);
        Root<Member> memberWithRoles = membersQuery.from(Member.class);
        memberWithRoles.fetch("roles", JoinType.LEFT);
        membersQuery.select(memberWithRoles)
                .distinct(true)
                .where(memberWithRoles.get("id").in(pageMemberIds));

        Map<Long, Member> membersById = new LinkedHashMap<>();
        entityManager.createQuery(membersQuery).getResultList()
                .forEach(result -> membersById.put(result.getId(), result));

        return new MemberDirectoryPage(
                pageMemberIds.stream().map(membersById::get).toList(),
                hasMore
        );
    }

    private Predicate buildDirectoryPredicate(CriteriaBuilder criteriaBuilder, Root<Member> member, List<String> tokens) {
        Predicate[] tokenPredicates = tokens.stream()
                .map(token -> buildTokenPredicate(criteriaBuilder, member, token))
                .toArray(Predicate[]::new);

        return criteriaBuilder.and(
                criteriaBuilder.equal(member.get("accountStatus"), AccountStatus.ACTIVE),
                criteriaBuilder.and(tokenPredicates)
        );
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
