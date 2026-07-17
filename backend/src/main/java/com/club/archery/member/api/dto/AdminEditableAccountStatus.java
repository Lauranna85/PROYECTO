package com.club.archery.member.api.dto;

import com.club.archery.member.domain.AccountStatus;

public enum AdminEditableAccountStatus {
    ACTIVE(AccountStatus.ACTIVE),
    DISABLED(AccountStatus.DISABLED);

    private final AccountStatus accountStatus;

    AdminEditableAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public AccountStatus toAccountStatus() {
        return accountStatus;
    }
}
