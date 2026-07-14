package com.club.archery.fata.api;

import com.club.archery.fata.api.dto.AdminFataSourceResponse;
import com.club.archery.fata.api.dto.CreateFataSourceRequest;
import com.club.archery.fata.api.dto.FataSyncResponse;
import com.club.archery.fata.api.dto.UpdateFataSourceActivationRequest;
import com.club.archery.fata.application.FataAdminService;
import com.club.archery.fata.application.FataSyncService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/fata")
public class AdminFataController {

    private final FataAdminService fataAdminService;
    private final FataSyncService fataSyncService;

    public AdminFataController(FataAdminService fataAdminService, FataSyncService fataSyncService) {
        this.fataAdminService = fataAdminService;
        this.fataSyncService = fataSyncService;
    }

    @GetMapping("/sources")
    public List<AdminFataSourceResponse> listSources() {
        return fataAdminService.listSources();
    }

    @PostMapping("/sources")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminFataSourceResponse createSource(@Valid @RequestBody CreateFataSourceRequest request) {
        return fataAdminService.createSource(request);
    }

    @PatchMapping("/sources/{sourceCode}/activation")
    public AdminFataSourceResponse updateSourceActivation(
            @PathVariable String sourceCode,
            @Valid @RequestBody UpdateFataSourceActivationRequest request
    ) {
        return fataAdminService.updateSourceActivation(sourceCode, request.active());
    }

    @PostMapping("/sync/{sourceCode}")
    public FataSyncResponse syncSource(@PathVariable String sourceCode) {
        return fataSyncService.syncSource(sourceCode);
    }
}
