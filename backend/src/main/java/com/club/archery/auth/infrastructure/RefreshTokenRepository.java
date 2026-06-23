package com.club.archery.auth.infrastructure;

import com.club.archery.auth.domain.RefreshToken;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenAndRevokedAtIsNull(String token);

    List<RefreshToken> findAllByMember_IdAndRevokedAtIsNull(Long memberId);
}
