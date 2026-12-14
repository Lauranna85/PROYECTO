package com.club.archery.member.api.dto;

import java.util.List;

public record MemberDirectoryPageResponse(
        List<MemberProfileResponse> items,
        boolean hasMore
) {
}
