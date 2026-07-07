package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.AdminContactChangeVerification;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminContactChangeVerificationRepository extends JpaRepository<AdminContactChangeVerification, Long> {

    List<AdminContactChangeVerification> findAllByMember_IdAndConsumedAtIsNull(Long memberId);

    Optional<AdminContactChangeVerification> findFirstByMember_IdAndConsumedAtIsNullOrderByCreatedAtDesc(Long memberId);
}
