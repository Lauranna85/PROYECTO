package com.club.archery.fata.parser;

import java.util.List;

public record FataParsedDocument(
        String title,
        List<FataParsedGroup> groups
) {
}
