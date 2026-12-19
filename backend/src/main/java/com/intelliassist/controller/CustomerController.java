package com.intelliassist.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.intelliassist.dto.CustomerDashboardResponse;
import com.intelliassist.security.UserPrincipal;
import com.intelliassist.service.DashboardService;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {

    private final DashboardService dashboardService;

    public CustomerController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public CustomerDashboardResponse dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return dashboardService.customerDashboard(principal.id());
    }
}
