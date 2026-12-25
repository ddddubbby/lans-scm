package com.lans.scm.controller.servicedesk;

import com.lans.scm.service.ServiceDictService;
import com.lans.scm.servicedesk.ServiceDictType;
import com.lans.scm.servicedesk.dto.DictForm;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/serviceDict")
public class ServiceDictController {
    @Autowired
    ServiceDictService dictService;

    @GetMapping("/list")
    public Result list(ServiceDictType type) {
        return Result.success(dictService.list(type));
    }

    @PostMapping("/save")
    public Result save(@RequestBody DictForm form) {
        return Result.success(dictService.save(form));
    }
}
