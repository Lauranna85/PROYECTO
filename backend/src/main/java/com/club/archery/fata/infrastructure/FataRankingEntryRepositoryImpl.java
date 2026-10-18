package com.club.archery.fata.infrastructure;

import com.club.archery.fata.domain.FataRankingEntry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class FataRankingEntryRepositoryImpl implements FataRankingEntrySearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<FataRankingEntry> searchBySnapshotAndAthleteName(Long snapshotId, String query) {
        List<String> tokens = Arrays.stream(normalizeQuery(query).split(" "))
                .filter(token -> !token.isBlank())
                .toList();

        if (tokens.isEmpty()) {
            return List.of();
        }

        var criteriaBuilder = entityManager.getCriteriaBuilder();
        var criteriaQuery = criteriaBuilder.createQuery(FataRankingEntry.class);
        Root<FataRankingEntry> entry = criteriaQuery.from(FataRankingEntry.class);

        Predicate[] tokenPredicates = tokens.stream()
                .map(token -> criteriaBuilder.like(criteriaBuilder.lower(entry.get("athleteName")), "%" + token + "%"))
                .toArray(Predicate[]::new);

        criteriaQuery.select(entry)
                .where(criteriaBuilder.and(
                        criteriaBuilder.equal(entry.get("snapshot").get("id"), snapshotId),
                        criteriaBuilder.and(tokenPredicates)
                ))
                .orderBy(
                        criteriaBuilder.asc(entry.get("category")),
                        criteriaBuilder.asc(entry.get("bowType")),
                        criteriaBuilder.asc(entry.get("competitionCategory")),
                        criteriaBuilder.asc(entry.get("rankingPosition")),
                        criteriaBuilder.asc(entry.get("id"))
                );

        return entityManager.createQuery(criteriaQuery).getResultList();
    }

    private String normalizeQuery(String query) {
        if (query == null) {
            return "";
        }

        return query.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
