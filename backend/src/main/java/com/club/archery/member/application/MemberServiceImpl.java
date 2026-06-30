package com.club.archery.member.application;

import com.club.archery.member.api.dto.MemberRequestDecisionResponse;
import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.PendingMemberRequestResponse;
import com.club.archery.member.api.dto.UpdateCurrentMemberProfileRequest;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.mapper.MemberMapper;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;
    private final MemberMapper memberMapper;

    public MemberServiceImpl(MemberRepository memberRepository, MemberMapper memberMapper) {
        this.memberRepository = memberRepository;
        this.memberMapper = memberMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public MemberProfileResponse getCurrentMember(Long memberId) {
        return memberMapper.toProfileResponse(findMember(memberId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberProfileResponse> listMembers(String query) {
        String normalizedQuery = query == null ? "" : query.trim();

        List<Member> members = normalizedQuery.isEmpty()
                ? memberRepository.findAllByOrderByLastNameAscFirstNameAscIdAsc()
                : memberRepository.searchDirectoryByQuery(normalizedQuery.toLowerCase(java.util.Locale.ROOT));

        return members.stream()
                .map(memberMapper::toProfileResponse)
                .toList();
    }

    @Override
    @Transactional
    public MemberProfileResponse updateCurrentMember(Long memberId, UpdateCurrentMemberProfileRequest request) {
        Member member = findMember(memberId);
        memberMapper.applyCurrentMemberProfileUpdate(member, request);

        try {
            return memberMapper.toProfileResponse(memberRepository.saveAndFlush(member));
        } catch (DataIntegrityViolationException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La actualizacion del perfil entro en conflicto con los datos almacenados."
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public MemberProfileResponse getMemberById(Long memberId) {
        return memberMapper.toProfileResponse(findMember(memberId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PendingMemberRequestResponse> getPendingMemberRequests() {
        return memberRepository.findAllByAccountStatusOrderByCreatedAtAsc(AccountStatus.PENDING_APPROVAL)
                .stream()
                .map(memberMapper::toPendingRequestResponse)
                .toList();
    }

    @Override
    @Transactional
    public MemberRequestDecisionResponse approveMemberRequest(Long memberId) {
        Member member = findPendingMember(memberId);
        member.approve();
        return memberMapper.toDecisionResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberRequestDecisionResponse rejectMemberRequest(Long memberId) {
        Member member = findPendingMember(memberId);
        member.reject();
        return memberMapper.toDecisionResponse(memberRepository.save(member));
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));
    }

    private Member findPendingMember(Long memberId) {
        Member member = findMember(memberId);
        if (member.getAccountStatus() != AccountStatus.PENDING_APPROVAL) {
            throw new MemberApprovalStateException(memberId, member.getAccountStatus());
        }
        return member;
    }
}
