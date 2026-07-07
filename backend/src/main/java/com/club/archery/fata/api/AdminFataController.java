package com.club.archery.fata.api;

import com.club.archery.fata.api.dto.FataSyncResponse;
import com.club.archery.fata.application.FataSyncService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/fata")
public class AdminFataController {

    private final FataSyncService fataSyncService;

    public AdminFataController(FataSyncService fataSyncService) {
        this.fataSyncService = fataSyncService;
    }

    @PostMapping("/sync/{sourceCode}")
    public FataSyncResponse syncSource(@PathVariable String sourceCode) {
        return fataSyncService.syncSource(sourceCode);
    }
}
