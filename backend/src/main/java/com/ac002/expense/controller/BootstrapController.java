package com.ac002.expense.controller;

import com.ac002.expense.dto.BootstrapClaimResponse;
import com.ac002.expense.service.BootstrapService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dev/bootstrap")
public class BootstrapController {
    private final BootstrapService bootstrapService;

    public BootstrapController(BootstrapService bootstrapService) {
        this.bootstrapService = bootstrapService;
    }

    @GetMapping("/demo-claim")
    public BootstrapClaimResponse demoClaim() {
        return bootstrapService.ensureDemoClaim();
    }
}
