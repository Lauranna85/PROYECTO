package com.club.archery.fata.parser;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

@Component
public class RausFataParser implements FataParser {

    @Override
    public boolean supports(String sourceUrl) {
        return sourceUrl != null && sourceUrl.endsWith("/raus.php");
    }

    @Override
    public FataParsedDocument parseOverview(String html, URI pageUri) {
        Document document = Jsoup.parse(html, pageUri.toString());
        List<FataParsedGroup> groups = document.select("div.card-custom").stream()
                .map(card -> toOverviewGroup(card, pageUri))
                .filter(Objects::nonNull)
                .toList();

        if (groups.isEmpty()) {
            throw invalidDocument("No se encontraron grupos en el resumen de raus.php.");
        }

        String title = document.selectFirst("div.fondo1 h2") != null
                ? normalizeText(document.selectFirst("div.fondo1 h2").text())
                : "Liga Andaluza de Sala";

        return new FataParsedDocument(title, groups);
    }

    @Override
    public FataParsedGroup parseRankingGroup(String html, URI pageUri) {
        Document document = Jsoup.parse(html, pageUri.toString());
        Element heading = document.selectFirst("main h3");
        Element table = document.selectFirst("table.table tbody");
        if (heading == null || table == null) {
            throw invalidDocument("No se encontró la tabla de clasificación en la página de la categoría de raus.php.");
        }

        String category = normalizeText(heading.text());
        DerivedCategory derivedCategory = deriveCategory(category);
        List<FataParsedEntry> entries = new ArrayList<>();

        for (Element row : table.select("tr")) {
            List<Element> cells = row.select("td");
            if (cells.size() < 4) {
                continue;
            }

            String detailUrl = null;
            Element detailLink = row.selectFirst("a[href*='detalles=']");
            if (detailLink != null) {
                detailUrl = buildUrl(pageUri, "detalles", extractQueryValue(detailLink.attr("href"), "detalles"));
            }

            entries.add(new FataParsedEntry(
                    parseInteger(cells.get(0).text()),
                    normalizeText(cells.get(1).text()),
                    normalizeText(cells.get(2).text()),
                    parseDecimal(cells.get(3).text()),
                    detailUrl
            ));
        }

        if (entries.isEmpty()) {
            throw invalidDocument("No se encontraron resultados en la página de la categoría de raus.php.");
        }

        return new FataParsedGroup(
                category,
                derivedCategory.bowType(),
                derivedCategory.competitionCategory(),
                pageUri.toString(),
                entries
        );
    }

    @Override
    public FataParsedEntry parseAthleteDetail(String html, URI pageUri) {
        Document document = Jsoup.parse(html, pageUri.toString());
        Element athleteHeading = document.selectFirst("main h4");
        Element clubElement = document.selectFirst("main h4 + span");
        if (athleteHeading == null || clubElement == null) {
            throw invalidDocument("No se encontraron los datos del deportista en la página de detalles de raus.php.");
        }

        return new FataParsedEntry(
                null,
                normalizeText(athleteHeading.text()),
                normalizeText(clubElement.text()),
                null,
                pageUri.toString()
        );
    }

    private FataParsedGroup toOverviewGroup(Element card, URI pageUri) {
        Element header = card.selectFirst("div.card-header-custom");
        Element action = card.selectFirst("li.btn-ver");
        if (header == null || action == null) {
            return null;
        }

        String category = normalizeText(header.text());
        DerivedCategory derivedCategory = deriveCategory(category);
        String rankingUrl = buildUrl(pageUri, "categoria", extractOnclickValue(action.attr("onclick"), "categoria"));
        List<FataParsedEntry> entries = card.select("li.list-group-item")
                .stream()
                .filter(item -> !item.hasClass("btn-ver"))
                .map(this::toOverviewEntry)
                .filter(Objects::nonNull)
                .toList();

        return new FataParsedGroup(category, derivedCategory.bowType(), derivedCategory.competitionCategory(), rankingUrl, entries);
    }

    private FataParsedEntry toOverviewEntry(Element item) {
        List<Element> columns = item.select("div.row > div");
        if (columns.size() < 2) {
            return null;
        }

        return new FataParsedEntry(
                parseInteger(columns.get(0).text()),
                normalizeText(columns.get(1).text()),
                null,
                null,
                null
        );
    }

    private String buildUrl(URI pageUri, String queryName, String queryValue) {
        if (queryValue == null || queryValue.isBlank()) {
            return null;
        }

        return UriComponentsBuilder.fromUri(pageUri)
                .replaceQuery(null)
                .replaceQueryParam(queryName, queryValue)
                .build()
                .encode()
                .toUriString();
    }

    private String extractOnclickValue(String onclick, String queryName) {
        return extractQueryValue(onclick, queryName);
    }

    private String extractQueryValue(String rawValue, String queryName) {
        if (rawValue == null) {
            return null;
        }

        String marker = queryName + "=";
        int start = rawValue.indexOf(marker);
        if (start < 0) {
            return null;
        }

        String value = rawValue.substring(start + marker.length());
        int end = value.indexOf('\'');
        if (end >= 0) {
            value = value.substring(0, end);
        }
        end = value.indexOf('"');
        if (end >= 0) {
            value = value.substring(0, end);
        }
        end = value.indexOf('&');
        if (end >= 0) {
            value = value.substring(0, end);
        }
        return normalizeText(value);
    }

    private DerivedCategory deriveCategory(String category) {
        String normalizedCategory = normalizeText(category).toUpperCase(Locale.ROOT);
        if (normalizedCategory.contains(" ABSOLUTO ")) {
            int absoluteIndex = normalizedCategory.indexOf(" ABSOLUTO ");
            return new DerivedCategory(
                    normalizedCategory.substring(0, absoluteIndex),
                    normalizedCategory.substring(absoluteIndex + 1)
            );
        }

        String bowType = null;
        if (normalizedCategory.startsWith("C")) {
            bowType = "COMPUESTO";
        } else if (normalizedCategory.startsWith("R")) {
            bowType = "RECURVO";
        } else if (normalizedCategory.startsWith("B")) {
            bowType = "DESNUDO";
        } else if (normalizedCategory.startsWith("L")) {
            bowType = "LONGBOW";
        } else if (normalizedCategory.startsWith("T")) {
            bowType = "TRADICIONAL";
        } else if (normalizedCategory.startsWith("E")) {
            bowType = "ESTANDAR";
        }

        return new DerivedCategory(bowType, normalizedCategory);
    }

    private Integer parseInteger(String value) {
        String digits = value == null ? "" : value.replaceAll("[^0-9]", "");
        return digits.isBlank() ? null : Integer.valueOf(digits);
    }

    private BigDecimal parseDecimal(String value) {
        String normalized = normalizeText(value).replace(',', '.');
        return normalized.isBlank() ? null : new BigDecimal(normalized);
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.replace('\u00A0', ' ').trim().replaceAll("\\s+", " ");
    }

    private ResponseStatusException invalidDocument(String message) {
        return new ResponseStatusException(BAD_GATEWAY, message);
    }

    private record DerivedCategory(String bowType, String competitionCategory) {
    }
}
