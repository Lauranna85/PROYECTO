package com.club.archery.member.api.dto;

import com.club.archery.member.domain.AccountStatus;

public enum AdminEditableAccountStatus {
    ACTIVE(AccountStatus.ACTIVE),
    PENDING_APPROVAL(AccountStatus.PENDING_APPROVAL),
    REJECTED(AccountStatus.REJECTED);

    private final AccountStatus accountStatus;

    AdminEditableAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public AccountStatus toAccountStatus() {
        return accountStatus;
    }
}
