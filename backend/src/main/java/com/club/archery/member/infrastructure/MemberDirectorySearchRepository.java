package com.club.archery.member.infrastructure;

import com.club.archery.member.domain.Member;
import java.util.List;

public interface MemberDirectorySearchRepository {

    List<Member> searchDirectoryByQuery(String query);

    MemberDirectoryPage searchDirectory(String query, int page, int pageSize);
}
