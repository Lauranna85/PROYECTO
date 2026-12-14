package com.club.archery.fata.parser;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ResultadosFataParser implements FataParser {

    private static final Pattern LOCATION_HREF_PATTERN = Pattern.compile("location\\.href\\s*=\\s*['\"]([^'\"]+)['\"]");

    @Override
    public boolean supports(String sourceUrl) {
        return sourceUrl != null
                && ((sourceUrl.contains("/resultados.php") && sourceUrl.contains("competicion="))
                || sourceUrl.endsWith("/ranking.php"));
    }

    @Override
    public FataParsedDocument parseOverview(String html, URI pageUri) {
        Document document = Jsoup.parse(html, pageUri.toString());
        List<FataParsedGroup> groups = document.select("div.card:has(div.card-header):has(ul.list-group)").stream()
                .map(card -> toOverviewGroup(card, pageUri))
                .filter(Objects::nonNull)
                .toList();

        if (groups.isEmpty()) {
            throw invalidDocument("No se encontraron grupos en el resumen de resultados.php.");
        }

        Element title = document.selectFirst("div.fondo1 h2");
        return new FataParsedDocument(
                title != null ? normalizeText(title.text()) : "Liga Andaluza de Aire Libre",
                groups
        );
    }

    @Override
    public FataParsedGroup parseRankingGroup(String html, URI pageUri) {
        Document document = Jsoup.parse(html, pageUri.toString());
        Element heading = selectPrimaryContentElement(document, "h3");
        Element tableBody = selectPrimaryContentElement(document, "table.table tbody");
        if (heading == null || tableBody == null) {
            throw invalidDocument("No se encontró la tabla de clasificación en la página de la categoría de resultados.php.");
        }

        String category = normalizeText(heading.text());
        DerivedCategory derivedCategory = deriveCategory(category);
        List<FataParsedEntry> entries = new ArrayList<>();

        for (Element row : tableBody.select("tr")) {
            List<Element> cells = row.select("td");
            if (cells.size() < 4) {
                continue;
            }

            Element detailLink = row.selectFirst("a[href*='detalles=']");
            entries.add(new FataParsedEntry(
                    parseInteger(cells.get(0).text()),
                    normalizeText(cells.get(1).text()),
                    normalizeText(cells.get(2).text()),
                    parseDecimal(cells.get(3).text()),
                    detailLink != null ? resolveUrl(pageUri, detailLink.attr("href")) : null
            ));
        }

        if (entries.isEmpty()) {
            throw invalidDocument("No se encontraron resultados en la página de la categoría de resultados.php.");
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
        Element athleteHeading = selectPrimaryContentElement(document, "h4");
        if (athleteHeading == null) {
            throw invalidDocument("No se encontraron los datos del deportista en la página de detalles de resultados.php.");
        }

        String clubName = extractClubName(document, athleteHeading);
        if (clubName.isBlank()) {
            throw invalidDocument("No se encontró el club del deportista en la página de detalles de resultados.php.");
        }

        return new FataParsedEntry(
                null,
                normalizeText(athleteHeading.text()),
                clubName,
                null,
                pageUri.toString()
        );
    }

    private FataParsedGroup toOverviewGroup(Element card, URI pageUri) {
        Element header = card.selectFirst("div.card-header");
        Element action = card.select("li.list-group-item").stream()
                .filter(item -> item.hasAttr("onclick"))
                .findFirst()
                .orElse(null);
        if (header == null || action == null) {
            return null;
        }

        String category = normalizeText(header.text());
        DerivedCategory derivedCategory = deriveCategory(category);
        String rankingUrl = extractLocationHref(action.attr("onclick"), pageUri);
        List<FataParsedEntry> entries = card.select("li.list-group-item").stream()
                .filter(item -> !item.hasAttr("onclick") && !item.hasClass("bg-light"))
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

        Integer rankingPosition = parseInteger(columns.getFirst().text());
        String athleteName = columns.stream()
                .map(column -> {
                    String ownText = normalizeText(column.ownText());
                    return ownText.isBlank() ? normalizeText(column.text()) : ownText;
                })
                .filter(value -> !value.isBlank())
                .reduce((first, second) -> second)
                .orElse("");

        if (rankingPosition == null || athleteName.equalsIgnoreCase("Deportista")) {
            return null;
        }

        return new FataParsedEntry(
                rankingPosition,
                athleteName,
                null,
                null,
                null
        );
    }

    private String extractLocationHref(String onclick, URI pageUri) {
        if (onclick == null) {
            return null;
        }

        Matcher matcher = LOCATION_HREF_PATTERN.matcher(onclick);
        return matcher.find() ? resolveUrl(pageUri, matcher.group(1)) : null;
    }

    private String extractClubName(Document document, Element athleteHeading) {
        Element clubElement = athleteHeading.nextElementSibling();
        if (clubElement != null) {
            String clubName = normalizeText(clubElement.text());
            if (!clubName.isBlank()) {
                return clubName;
            }
        }

        for (Node sibling = athleteHeading.nextSibling(); sibling != null; sibling = sibling.nextSibling()) {
            if (sibling instanceof TextNode textNode) {
                String text = normalizeText(textNode.text());
                if (!text.isBlank()) {
                    return stripParentheses(text);
                }
            }
        }
        return "";
    }

    private Element selectPrimaryContentElement(Document document, String selector) {
        Element primaryContentRoot = selectPrimaryContentRoot(document);
        Element scopedElement = primaryContentRoot.selectFirst(selector);
        return scopedElement != null ? scopedElement : document.selectFirst(selector);
    }

    private Element selectPrimaryContentRoot(Document document) {
        Element mainElement = document.selectFirst("main");
        if (mainElement != null) {
            return mainElement;
        }

        Element containerElement = document.selectFirst("body > div.container, body > div.container-fluid");
        if (containerElement != null) {
            return containerElement;
        }

        Element body = document.body();
        return body != null ? body : document;
    }

    private String resolveUrl(URI pageUri, String relativeOrAbsoluteUrl) {
        return pageUri.resolve(relativeOrAbsoluteUrl).toString();
    }

    private String stripParentheses(String value) {
        String normalized = normalizeText(value);
        if (normalized.startsWith("(") && normalized.endsWith(")") && normalized.length() >= 2) {
            return normalizeText(normalized.substring(1, normalized.length() - 1));
        }
        return normalized;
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
