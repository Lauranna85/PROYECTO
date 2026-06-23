package com.club.archery.championship.domain;

import com.club.archery.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "championship_results")
public class ChampionshipResult extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "championship_id", nullable = false)
    private Long championshipId;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "ranking_position")
    private Integer rankingPosition;

    @Column
    private Integer score;

    @Column(name = "won_championship", nullable = false)
    private boolean wonChampionship;

    @Column(columnDefinition = "TEXT")
    private String notes;
}
