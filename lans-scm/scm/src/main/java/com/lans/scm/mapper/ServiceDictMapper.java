package com.lans.scm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.bean.ServiceDict;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ServiceDictMapper extends BaseMapper<ServiceDict> {

    /**
     * 锁住企业行,把同一企业的首次字典初始化串行化(不同企业互不影响)。
     */
    @Select("SELECT id FROM enterprise WHERE id = #{enterpriseId} FOR UPDATE")
    Integer lockEnterprise(@Param("enterpriseId") int enterpriseId);
}
