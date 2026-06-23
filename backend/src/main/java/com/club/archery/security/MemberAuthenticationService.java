package com.club.archery.security;

import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.infrastructure.MemberRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberAuthenticationService {

    private final MemberRepository memberRepository;

    public MemberAuthenticationService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public Optional<AuthenticatedMemberPrincipal> loadActivePrincipal(Long memberId) {
        return memberRepository.findById(memberId)
                .filter(member -> member.getAccountStatus() == AccountStatus.ACTIVE)
                .map(AuthenticatedMemberPrincipal::from);
    }

    @Transactional(readOnly = true)
    public Optional<Member> findByEmailIgnoreCase(String email) {
        return memberRepository.findByEmailIgnoreCase(email);
    }
}
