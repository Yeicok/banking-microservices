package com.bank.account.infrastructure.web;

import com.bank.account.application.ReportService;
import com.bank.account.infrastructure.web.DateRangeParser.DateRange;
import com.bank.account.infrastructure.web.dto.ReportResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public ReportResponse get(@RequestParam String fecha, @RequestParam String cliente) {
        DateRange range = DateRangeParser.parse(fecha);
        return ReportResponse.from(reportService.generate(cliente, range.from(), range.to()));
    }
}
