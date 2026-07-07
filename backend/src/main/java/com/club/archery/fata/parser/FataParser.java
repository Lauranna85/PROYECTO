package com.club.archery.fata.parser;

import java.net.URI;

public interface FataParser {

    boolean supports(String sourceUrl);

    FataParsedDocument parseOverview(String html, URI pageUri);

    FataParsedGroup parseRankingGroup(String html, URI pageUri);

    FataParsedEntry parseAthleteDetail(String html, URI pageUri);
}
