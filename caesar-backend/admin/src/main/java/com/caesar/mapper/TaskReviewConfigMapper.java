package com.caesar.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.caesar.entity.CaesarTaskReviewConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

import java.util.List;


@Mapper
public interface TaskReviewConfigMapper extends BaseMapper<CaesarTaskReviewConfig> {

    @Select("select distinct review_user from caesar_task_review_config " +
            "where group_id = #{groupId} and task_type = #{taskType} order by review_user")
    List<Integer> getReviewerIds(@Param("groupId") int groupId, @Param("taskType") int taskType);

    @Delete("delete from caesar_task_review_config where group_id = #{groupId}")
    boolean deleteByGroupId(@Param("groupId") int groupId);
}
