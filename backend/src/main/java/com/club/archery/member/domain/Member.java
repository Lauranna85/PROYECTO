package com.club.archery.member.domain;

import com.club.archery.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "members")
public class Member extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 32)
    private String phone;

    @Column(nullable = false, unique = true, length = 32)
    private String dni;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_type", nullable = false, length = 32)
    private MemberType memberType;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 32)
    private AccountStatus accountStatus;

    @Column(name = "license_number", nullable = false, length = 64)
    private String licenseNumber;

    @Column(name = "license_expiry_date", nullable = false)
    private LocalDate licenseExpiryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "bow_type", length = 32)
    private BowType bowType;

    @Enumerated(EnumType.STRING)
    @Column(name = "bow_category", length = 32)
    private BowCategory bowCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "competition_category", length = 32)
    private CompetitionCategory competitionCategory;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "member_roles",
            joinColumns = @JoinColumn(name = "member_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new LinkedHashSet<>();

    public void addRole(Role role) {
        this.roles.add(Objects.requireNonNull(role));
    }

    public void replaceFunctionalRole(Role role) {
        Objects.requireNonNull(role);
        this.roles.removeIf(existingRole -> existingRole.getCode() == RoleCode.ROLE_STUDENT || existingRole.getCode() == RoleCode.ROLE_MONITOR);
        this.roles.add(role);
    }

    public void approve() {
        this.accountStatus = AccountStatus.ACTIVE;
        this.approvedAt = LocalDateTime.now();
    }

    public void reject() {
        this.accountStatus = AccountStatus.REJECTED;
        this.approvedAt = null;
    }

    public void disable() {
        this.accountStatus = AccountStatus.DISABLED;
        this.approvedAt = null;
    }
}
