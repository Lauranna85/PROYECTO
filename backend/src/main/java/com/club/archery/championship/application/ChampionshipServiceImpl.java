package com.club.archery.championship.application;

import com.club.archery.championship.api.dto.AdminChampionshipResponse;
import com.club.archery.championship.api.dto.ChampionshipDetailResponse;
import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeRequest;
import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeResponse;
import com.club.archery.championship.api.dto.ChampionshipResultResponse;
import com.club.archery.championship.api.dto.ChampionshipSummaryResponse;
import com.club.archery.championship.api.dto.CreateChampionshipRequest;
import com.club.archery.championship.api.dto.UpsertChampionshipResultRequest;
import com.club.archery.championship.domain.Championship;
import com.club.archery.championship.domain.ChampionshipParticipationNotice;
import com.club.archery.championship.domain.ChampionshipSourceType;
import com.club.archery.championship.domain.ChampionshipResult;
import com.club.archery.championship.infrastructure.ChampionshipParticipationNoticeRepository;
import com.club.archery.championship.infrastructure.ChampionshipRepository;
import com.club.archery.championship.infrastructure.ChampionshipResultRepository;
import com.club.archery.member.application.MemberNotFoundException;
import com.club.archery.member.domain.Member;
import com.club.archery.member.infrastructure.MemberRepository;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChampionshipServiceImpl implements ChampionshipService {

    private final ChampionshipRepository championshipRepository;
    private final ChampionshipParticipationNoticeRepository championshipParticipationNoticeRepository;
    private final ChampionshipResultRepository championshipResultRepository;
    private final MemberRepository memberRepository;

    public ChampionshipServiceImpl(
            ChampionshipRepository championshipRepository,
            ChampionshipParticipationNoticeRepository championshipParticipationNoticeRepository,
            ChampionshipResultRepository championshipResultRepository,
            MemberRepository memberRepository
    ) {
        this.championshipRepository = championshipRepository;
        this.championshipParticipationNoticeRepository = championshipParticipationNoticeRepository;
        this.championshipResultRepository = championshipResultRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional
    public AdminChampionshipResponse createChampionship(CreateChampionshipRequest request) {
        validateDateRange(request.startDate(), request.endDate());

        Championship championship = new Championship();
        championship.setName(request.name().trim());
        championship.setModality(request.modality());
        championship.setEnvironmentType(request.environmentType());
        championship.setLocation(request.location().trim());
        championship.setStartDate(request.startDate());
        championship.setEndDate(request.endDate());
        championship.setSourceType(ChampionshipSourceType.MANUAL);
        championship.setExternalUrl(normalizeOptionalText(request.externalUrl()));
        championship.setActive(request.active());

        return toAdminResponse(championshipRepository.save(championship));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChampionshipSummaryResponse> listChampionships(String search, Boolean active) {
        String normalizedSearch = normalizeSearch(search);
        List<Championship> championships = active == null
                ? championshipRepository.findAllByOrderByStartDateDescNameAsc()
                : championshipRepository.findAllByActiveOrderByStartDateDescNameAsc(active);

        return championships.stream()
                .filter(championship -> matchesSearch(championship, normalizedSearch))
                .map(this::toSummaryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ChampionshipDetailResponse getChampionship(Long championshipId, Long currentMemberId) {
        Championship championship = findChampionship(championshipId);
        ChampionshipParticipationNotice memberNotice = championshipParticipationNoticeRepository
                .findByMemberIdAndChampionshipId(currentMemberId, championshipId)
                .orElse(null);

        return new ChampionshipDetailResponse(
                championship.getId(),
                championship.getName(),
                championship.getModality().name(),
                championship.getEnvironmentType().name(),
                championship.getLocation(),
                championship.getStartDate(),
                championship.getEndDate(),
                championship.getSourceType().name(),
                championship.getExternalUrl(),
                championship.isActive(),
                championshipParticipationNoticeRepository.countByChampionshipId(championshipId),
                memberNotice != null,
                memberNotice != null ? memberNotice.getId() : null
        );
    }

    @Override
    @Transactional
    public ChampionshipParticipationNoticeResponse createParticipationNotice(
            Long championshipId,
            Long memberId,
            ChampionshipParticipationNoticeRequest request
    ) {
        Championship championship = findChampionship(championshipId);
        if (!championship.isActive()) {
            throw new ChampionshipConflictException("Los avisos de participacion solo estan permitidos para campeonatos activos.");
        }

        ChampionshipParticipationNotice notice = new ChampionshipParticipationNotice();
        notice.setChampionshipId(championshipId);
        notice.setMemberId(memberId);
        notice.setNotes(normalizeNotes(request.notes()));

        try {
            ChampionshipParticipationNotice saved = championshipParticipationNoticeRepository.saveAndFlush(notice);
            return new ChampionshipParticipationNoticeResponse(
                    saved.getId(),
                    saved.getChampionshipId(),
                    saved.getMemberId(),
                    saved.getNotes(),
                    saved.getCreatedAt(),
                    saved.getUpdatedAt()
            );
        } catch (DataIntegrityViolationException exception) {
            throw new ChampionshipConflictException(
                    "El miembro " + memberId + " ya tiene un aviso de participacion para el campeonato " + championshipId + "."
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChampionshipResultResponse> listResults(Long championshipId, Long memberId) {
        List<ChampionshipResult> results = loadResults(championshipId, memberId);
        if (results.isEmpty()) {
            return List.of();
        }

        Map<Long, Championship> championshipsById = championshipRepository.findAllById(results.stream()
                        .map(ChampionshipResult::getChampionshipId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Championship::getId, Function.identity()));
        Map<Long, Member> membersById = membersById(results.stream()
                .map(ChampionshipResult::getMemberId)
                .collect(Collectors.toSet()));

        return results.stream()
                .map(result -> new ChampionshipResultResponse(
                        result.getId(),
                        result.getChampionshipId(),
                        championshipNameOf(championshipsById.get(result.getChampionshipId())),
                        result.getMemberId(),
                        fullNameOf(membersById.get(result.getMemberId())),
                        result.getRankingPosition(),
                        result.getScore(),
                        result.isWonChampionship(),
                        result.getNotes()
                ))
                .toList();
    }

    @Override
    @Transactional
    public ChampionshipResultResponse upsertResult(Long championshipId, Long memberId, UpsertChampionshipResultRequest request) {
        Championship championship = findChampionship(championshipId);
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));

        ChampionshipResult result = championshipResultRepository.findByChampionshipIdAndMemberId(championshipId, memberId)
                .orElseGet(ChampionshipResult::new);
        result.setChampionshipId(championshipId);
        result.setMemberId(memberId);
        result.setRankingPosition(request.rankingPosition());
        result.setScore(request.score());
        result.setWonChampionship(request.wonChampionship());
        result.setNotes(normalizeNotes(request.notes()));

        ChampionshipResult saved = championshipResultRepository.save(result);
        return toResultResponse(saved, championship, member);
    }

    private List<ChampionshipResult> loadResults(Long championshipId, Long memberId) {
        if (championshipId != null && memberId != null) {
            return championshipResultRepository.findAllByChampionshipIdAndMemberIdOrderByIdAsc(championshipId, memberId);
        }
        if (championshipId != null) {
            return championshipResultRepository.findAllByChampionshipIdOrderByRankingPositionAscIdAsc(championshipId);
        }
        if (memberId != null) {
            return championshipResultRepository.findAllByMemberIdOrderByCreatedAtDescIdDesc(memberId);
        }
        return championshipResultRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    private Championship findChampionship(Long championshipId) {
        return championshipRepository.findById(championshipId)
                .orElseThrow(() -> new ChampionshipNotFoundException(championshipId));
    }

    private void validateDateRange(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new ChampionshipConflictException("La fecha de finalizacion del campeonato debe ser igual o posterior a la fecha de inicio.");
        }
    }

    private AdminChampionshipResponse toAdminResponse(Championship championship) {
        return new AdminChampionshipResponse(
                championship.getId(),
                championship.getName(),
                championship.getModality().name(),
                championship.getEnvironmentType().name(),
                championship.getLocation(),
                championship.getStartDate(),
                championship.getEndDate(),
                championship.getSourceType().name(),
                championship.getExternalUrl(),
                championship.isActive()
        );
    }

    private ChampionshipSummaryResponse toSummaryResponse(Championship championship) {
        return new ChampionshipSummaryResponse(
                championship.getId(),
                championship.getName(),
                championship.getModality().name(),
                championship.getEnvironmentType().name(),
                championship.getLocation(),
                championship.getStartDate(),
                championship.getEndDate(),
                championship.isActive()
        );
    }

    private boolean matchesSearch(Championship championship, String normalizedSearch) {
        if (normalizedSearch == null) {
            return true;
        }

        return championship.getName().toLowerCase(Locale.ROOT).contains(normalizedSearch)
                || championship.getLocation().toLowerCase(Locale.ROOT).contains(normalizedSearch)
                || championship.getModality().name().toLowerCase(Locale.ROOT).contains(normalizedSearch)
                || championship.getEnvironmentType().name().toLowerCase(Locale.ROOT).contains(normalizedSearch);
    }

    private String normalizeSearch(String search) {
        if (search == null) {
            return null;
        }
        String trimmed = search.trim().toLowerCase(Locale.ROOT);
        return trimmed.isBlank() ? null : trimmed;
    }

    private String normalizeNotes(String notes) {
        return normalizeOptionalText(notes);
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    private Map<Long, Member> membersById(Collection<Long> memberIds) {
        return memberRepository.findAllById(memberIds).stream()
                .collect(Collectors.toMap(Member::getId, Function.identity()));
    }

    private ChampionshipResultResponse toResultResponse(ChampionshipResult result, Championship championship, Member member) {
        return new ChampionshipResultResponse(
                result.getId(),
                result.getChampionshipId(),
                championshipNameOf(championship),
                result.getMemberId(),
                fullNameOf(member),
                result.getRankingPosition(),
                result.getScore(),
                result.isWonChampionship(),
                result.getNotes()
        );
    }

    private String championshipNameOf(Championship championship) {
        return championship == null ? "Campeonato desconocido" : championship.getName();
    }

    private String fullNameOf(Member member) {
        return member == null ? "Miembro desconocido" : member.getFirstName() + " " + member.getLastName();
    }
}
