package com.club.archery.fata.domain;

import com.club.archery.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "fata_sources")
public class FataSource extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "season_label", nullable = false, length = 64)
    private String seasonLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "competition_type", nullable = false, length = 32)
    private FataCompetitionType competitionType;

    @Column(name = "source_url", nullable = false, length = 512)
    private String sourceUrl;

    @Column(nullable = false)
    private boolean active = true;
}
