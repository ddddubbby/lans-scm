package com.lans.scm.service;

import com.lans.scm.bean.ServiceDict;
import com.lans.scm.servicedesk.ServiceDictType;
import com.lans.scm.servicedesk.dto.DictForm;

import java.util.List;

public interface ServiceDictService {
    /**企业第一次读取且一条记录都没有时,先写入默认对策和标签*/
    List<ServiceDict> list(ServiceDictType type);

    ServiceDict save(DictForm form);
}
