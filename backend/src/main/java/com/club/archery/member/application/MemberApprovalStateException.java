package com.club.archery.member.application;

import com.club.archery.common.application.UserVisibleEnumFormatter;
import com.club.archery.member.domain.AccountStatus;

public class MemberApprovalStateException extends RuntimeException {

    public MemberApprovalStateException(Long memberId, AccountStatus accountStatus) {
        super("El miembro '" + memberId + "' no puede cambiar el estado de aprobacion desde '"
                + UserVisibleEnumFormatter.formatAccountStatus(accountStatus) + "'.");
    }
}
