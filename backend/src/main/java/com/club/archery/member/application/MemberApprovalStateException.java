package com.club.archery.member.application;

public class MemberApprovalStateException extends RuntimeException {

    public MemberApprovalStateException(Long memberId, String accountStatus) {
        super("Member '" + memberId + "' cannot change approval state from '" + accountStatus + "'.");
    }
}
