package com.club.archery.fata.application;

import com.club.archery.fata.api.dto.AdminFataSourceResponse;
import com.club.archery.fata.api.dto.CreateFataSourceRequest;
import com.club.archery.fata.domain.FataSource;
import com.club.archery.fata.infrastructure.FataSourceRepository;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FataAdminService {

    private final FataSourceRepository fataSourceRepository;
    private final FataQueryService fataQueryService;

    public FataAdminService(FataSourceRepository fataSourceRepository, FataQueryService fataQueryService) {
        this.fataSourceRepository = fataSourceRepository;
        this.fataQueryService = fataQueryService;
    }

    @Transactional(readOnly = true)
    public List<AdminFataSourceResponse> listSources() {
        return fataQueryService.listAdminSources();
    }

    @Transactional
    public AdminFataSourceResponse createSource(CreateFataSourceRequest request) {
        String normalizedName = normalizeRequiredValue(request.name(), "El nombre de la fuente FATA es obligatorio.");
        String normalizedSeason = normalizeRequiredValue(request.seasonLabel(), "La temporada de la fuente FATA es obligatoria.");
        String normalizedUrl = normalizeHttpsUrl(request.sourceUrl());
        String generatedCode = generateCode(request.competitionType().name(), normalizedSeason, normalizedName);

        if (fataSourceRepository.existsByCode(generatedCode)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una fuente FATA para esa combinación de nombre, temporada y tipo."
            );
        }

        FataSource source = new FataSource();
        source.setCode(generatedCode);
        source.setName(normalizedName);
        source.setSeasonLabel(normalizedSeason);
        source.setCompetitionType(request.competitionType());
        source.setSourceUrl(normalizedUrl);
        source.setActive(request.active());
        fataSourceRepository.save(source);

        return fataQueryService.getAdminSource(generatedCode);
    }

    @Transactional
    public AdminFataSourceResponse updateSourceActivation(String sourceCode, boolean active) {
        FataSource source = fataSourceRepository.findByCode(sourceCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La fuente FATA indicada no existe."));
        source.setActive(active);
        fataSourceRepository.save(source);
        return fataQueryService.getAdminSource(sourceCode);
    }

    private String normalizeRequiredValue(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private String normalizeHttpsUrl(String sourceUrl) {
        String normalizedUrl = normalizeRequiredValue(sourceUrl, "La URL de la fuente FATA es obligatoria.");

        try {
            URI uri = new URI(normalizedUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La URL de la fuente FATA debe usar HTTPS.");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La URL de la fuente FATA no es válida.");
            }
            return normalizedUrl;
        } catch (URISyntaxException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La URL de la fuente FATA no es válida.");
        }
    }

    private String generateCode(String competitionType, String seasonLabel, String name) {
        String rawCode = "FATA_" + competitionType + "_" + seasonLabel + "_" + name;
        String normalized = Normalizer.normalize(rawCode, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");

        if (normalized.length() <= 64) {
            return normalized;
        }

        return normalized.substring(0, 64).replaceAll("_+$", "");
    }
}
