package com.lans.scm.controller.servicedesk;

import com.lans.scm.service.ServiceReportService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/serviceReport")
public class ServiceReportController {
    @Autowired
    ServiceReportService reportService;

    @GetMapping("/monthly")
    public Result monthly(String month) {
        return Result.success(reportService.monthly(month));
    }
}
