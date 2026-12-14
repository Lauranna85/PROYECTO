package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.Member;
import java.util.List;

public record MemberDirectoryPage(
        List<Member> members,
        boolean hasMore
) {
}
