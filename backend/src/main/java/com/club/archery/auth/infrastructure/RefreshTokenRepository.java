package com.club.archery.auth.infrastructure;

import com.club.archery.auth.domain.RefreshToken;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenAndRevokedAtIsNull(String token);

    List<RefreshToken> findAllByMember_IdAndRevokedAtIsNull(Long memberId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update RefreshToken refreshToken
               set refreshToken.revokedAt = :revokedAt
             where refreshToken.token = :token
               and refreshToken.revokedAt is null
            """)
    int revokeIfActive(@Param("token") String token, @Param("revokedAt") LocalDateTime revokedAt);
}
