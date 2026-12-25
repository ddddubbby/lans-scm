package com.lans.scm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.bean.ServiceRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ServiceRecordMapper extends BaseMapper<ServiceRecord> {

    @Select("SELECT images FROM service_record WHERE id = #{id} AND enterpriseId = #{enterpriseId}")
    String selectImagesByIdAndEnterprise(@Param("id") long id, @Param("enterpriseId") int enterpriseId);
}
