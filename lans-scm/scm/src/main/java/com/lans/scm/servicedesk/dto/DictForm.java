package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceDictType;

/**
 * id 为空是新建。修改时省略的字段不改,type 建后不可改
 */
public record DictForm(Long id, ServiceDictType type, Long parentId, String name, Boolean needShip,
                       Boolean needReturn, Boolean enabled, Integer sort) {
}
