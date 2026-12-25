package com.lans.scm.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.lans.scm.bean.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【user】的数据库操作Mapper
* @createDate 2024-01-25 16:04:12
* @Entity com.lans.scm.bean.User
*/
public interface UserMapper extends BaseMapper<User> {

    //此处应当将user下的所有关联类,都查找出来
    @Select("select * from user where username = #{username}")
//    @Select("SELECT * FROM USER u LEFT JOIN user_role ur ON u.`id` = ur.`userId` LEFT JOIN ROLE r ON r.`id` = ur.`roleId` WHERE u.`username` = #{username}")
    User queryByUserName(String username);

    /**
     * 本企业里真实拥有某菜单权限的在职用户(角色未删除且绑定了该菜单)
     */
    @Select("<script>"
            + "SELECT DISTINCT u.id, u.nickname, u.username "
            + "FROM `user` u "
            + "INNER JOIN user_role ur ON ur.userId = u.id "
            + "INNER JOIN role r ON r.id = ur.roleId AND (r.deleteStatus IS NULL OR r.deleteStatus = 0) "
            + "INNER JOIN menu_role mr ON mr.role_id = r.id "
            + "INNER JOIN menu m ON m.id = mr.menu_id AND m.name = #{menuName} AND m.deleteStatus = 0 "
            + "WHERE u.enterpriseId = #{enterpriseId} AND u.deleteStatus = 0 AND u.enabled = 1 "
            + "AND (ur.enterpriseId = #{enterpriseId} OR ur.enterpriseId IS NULL) "
            + "<if test='keyword != null and keyword != \"\"'>"
            + "AND (u.nickname LIKE CONCAT('%', #{keyword}, '%') OR u.username LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "ORDER BY u.id LIMIT #{limit}"
            + "</script>")
    List<User> selectAssignableUsers(@Param("enterpriseId") int enterpriseId,
                                     @Param("menuName") String menuName,
                                     @Param("keyword") String keyword,
                                     @Param("limit") int limit);

    IPage<User> listPage(IPage<User> page, @Param(Constants.WRAPPER)Wrapper<User> queryWrapper);

    @Select("SELECT u.* FROM user u" +
            "JOIN user_role ur ON u.uid = ur.userId" +
            "JOIN role r ON ur.roleId = r.id" +
            "WHERE u.dept_id = #{deptId} AND r.tag = #{roleTag}")
    List<User> listByDeptIdAndRole(@Param("deptId") long deptId, String roleTag);


}




