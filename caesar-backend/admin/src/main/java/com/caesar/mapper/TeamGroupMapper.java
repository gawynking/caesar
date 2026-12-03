package com.caesar.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.caesar.entity.CaesarTeamGroup;
import com.caesar.entity.vo.CaesarTeamGroupVo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface TeamGroupMapper extends BaseMapper<CaesarTeamGroup> {

    @Insert("insert into caesar_team_group(group_name, group_desc, owner_id) values (#{groupName}, #{groupDesc}, #{ownerId})")
    Boolean addTeamGroup(CaesarTeamGroup teamGroup);

    @Update("update caesar_team_group set group_name = #{groupName}, group_desc = #{groupDesc}, owner_id = #{ownerId} where id = #{id}")
    boolean updateTeamGroup(CaesarTeamGroup teamGroup);

    @Delete("delete from caesar_team_group where id = #{id}")
    boolean deleteTeamGroup(int id);

    @Select("select count(1) from caesar_team_group where group_name = #{groupName} and id <> #{id}")
    int countGroupName(@org.apache.ibatis.annotations.Param("groupName") String groupName, @org.apache.ibatis.annotations.Param("id") int id);

    @Select("select count(1) from caesar_task where group_id = #{groupId}")
    int countActiveTasks(int groupId);

    @Select("select group_name from caesar_team_group where id = #{id}")
    String getGroupNameFromId(int id);

    @Select("select \n" +
            "\tt1.id as id,\n" +
            "\tt2.id as ownerId,\n" +
            "\tt2.username as ownerName,\n" +
            "\tt1.group_name as groupName,\n" +
            "\tt1.group_desc as groupDesc,\n" +
            "\t(select count(1) from caesar_user_group ug where ug.group_id = t1.id) as memberCount\n" +
            "from caesar_team_group t1 \n" +
            "left join caesar_user t2 on t1.owner_id = t2.id ")
    List<CaesarTeamGroupVo> getTeamList();
}
