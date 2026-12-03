package com.caesar.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.caesar.entity.CaesarUser;
import com.caesar.entity.vo.CaesarUserVo;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<CaesarUser> {

    @Select("select t2.group_id as group_id \n" +
            "from caesar_user t1 \n" +
            "join caesar_user_group t2 on t1.id = t2.user_id \n" +
            "where t1.id = #{id}")
    List<Integer> getTeamGroupsFromId(int id);


    @Select("select id as userId from caesar_user where username = #{userName}")
    Integer getUserIdFromUserName(String userName);

    @Select("select team_group from caesar_user where id = #{id}")
    List<Integer> getTeamGroups(int id);

    @Select("select username from caesar_user where id = #{userId}")
    String getUsernameFromId(int userId);

    @Select("select * from caesar_user where username = #{username} and is_activated = 1")
    CaesarUser findByUsername(String username);

    @Insert("insert into caesar_user(\n" +
            "\tusername,\n" +
            "\tpassword,\n" +
            "\temail,\n" +
            "\tphone\n" +
            ")values(\n" +
            "\t#{username},\n" +
            "\t#{password},\n" +
            "\t#{email},\n" +
            "\t#{phone}\n" +
            ");")
    boolean save(CaesarUser user);

    @Update("update caesar_user set is_activated = 1 where id = #{id}")
    Boolean activatedUser(int id);

    @Update("update caesar_user set is_activated = 0 where id = #{id}")
    Boolean deactivatedUser(int id);

    @Delete("delete from caesar_user where id = #{id}")
    boolean deleteUser(int id);

    @Select("select id, username, email, phone, is_activated as isActivated from caesar_user order by id desc")
    List<CaesarUserVo> getUserList();

    @Update("<script>update caesar_user set username = #{username}, email = #{email}, phone = #{phone}" +
            "<if test='password != null and password != \"\"'>, password = #{password}</if> where id = #{id}</script>")
    boolean updateUser(CaesarUser user);

    @Delete("delete from caesar_user_role where user_id = #{userId}")
    boolean deleteUserRoles(@Param("userId") int userId);

    @Select("select " +
            "(select count(1) from caesar_team_group where owner_id = #{userId}) + " +
            "(select count(1) from caesar_task where created_user = #{userId} or updated_user = #{userId}) + " +
            "(select count(1) from caesar_task_review_record where submit_user_id = #{userId}) + " +
            "(select count(1) from caesar_task_review_record_reviewer where user_id = #{userId}) + " +
            "(select count(1) from caesar_task_review_config where review_user = #{userId}) + " +
            "(select count(1) from caesar_task_template where owner_id = #{userId}) + " +
            "(select count(1) from caesar_datasource where owner_id = #{userId}) + " +
            "(select count(1) from caesar_task_test_case where user_id = #{userId}) + " +
            "(select count(1) from caesar_schedule_config where owner_id = #{userId}) + " +
            "(select count(1) from caesar_schedule_dependency where owner_id = #{userId})")
    int countUserReferences(int userId);

    @Select("select count(1) from caesar_user where username = #{username} and id <> #{id}")
    int countUsername(@Param("username") String username, @Param("id") int id);

    @Select("select count(1) from caesar_user where email = #{email} and id <> #{id}")
    int countEmail(@Param("email") String email, @Param("id") int id);

    @Select("select count(1) from caesar_user where phone = #{phone} and id <> #{id}")
    int countPhone(@Param("phone") String phone, @Param("id") int id);

    @Select("select max(1)\n" +
            "from caesar_user t1 \n" +
            "join caesar_user_role t2 on t1.id = t2.user_id \n" +
            "join caesar_role t3 on t2.role_id = t3.id \n" +
            "where t3.id = 1 \n" +
            "  and t1.username = #{userName}")
    Boolean validAdminUser(String userName);

    @Insert("insert into caesar_user_role(user_id, role_id) " +
            "select u.id, 1 from caesar_user u " +
            "where u.id = #{userId} and u.username = 'admin' " +
            "and exists (select 1 from caesar_role where id = 1) " +
            "and not exists (select 1 from caesar_user_role where user_id = u.id and role_id = 1)")
    int ensureAdminRole(@Param("userId") int userId);
}
