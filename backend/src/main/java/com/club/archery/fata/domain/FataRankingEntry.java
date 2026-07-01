package com.club.archery.fata.domain;

import com.club.archery.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "fata_ranking_entries")
public class FataRankingEntry extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private FataRankingSnapshot snapshot;

    @Column(name = "ranking_position")
    private Integer rankingPosition;

    @Column(name = "athlete_name", nullable = false, length = 150)
    private String athleteName;

    @Column(name = "club_name", length = 150)
    private String clubName;

    @Column(length = 100)
    private String category;

    @Column(name = "bow_type", length = 100)
    private String bowType;

    @Column(name = "competition_category", length = 100)
    private String competitionCategory;

    @Column(precision = 10, scale = 2)
    private BigDecimal points;
}
