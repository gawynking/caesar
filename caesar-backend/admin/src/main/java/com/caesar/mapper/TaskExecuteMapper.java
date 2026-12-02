package com.caesar.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.caesar.entity.CaesarTaskExecuteRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;


@Mapper
public interface TaskExecuteMapper extends BaseMapper<CaesarTaskExecuteRecord> {

    @Select("select id from caesar_task_execute_record where task_id = #{taskId} and environment = #{environment} and is_success = 0 order by begin_time desc limit 1")
    int findIdFromNow(CaesarTaskExecuteRecord taskExecuteRecord);

    @Select("select max(id) as id from caesar_task_execute_record where task_id = #{taskId} and environment = 'test' and is_success = 1")
    Integer checkTaskExecuteTested(CaesarTaskExecuteRecord taskExecuteRecord);

    @Update("update caesar_task_execute_record set is_success=#{isSuccess},end_time=#{endTime},task_log=#{taskLog} where id=#{id}")
    boolean updateExecuteState(int isSuccess, LocalDateTime endTime, String taskLog, int id);

    @Select("select id from caesar_task_execute_record where task_id = #{taskId} and environment = #{environment} and uuid = #{uuid}")
    int findIdFromUUID(CaesarTaskExecuteRecord taskExecuteRecord);

    @Select("select * from caesar_task_execute_record where uuid = #{uuid} order by id desc limit 1")
    CaesarTaskExecuteRecord findByUUID(String uuid);

    @Select("select max(1)\n" +
            "from caesar_task_test_case\n" +
            "where test_result = 1 \n" +
            "  and task_id = #{taskId}")
    Boolean validateTaskIsPassedTest(int taskId);

    @Select("select * from caesar_task_execute_record where plan_uuid = #{planUuid} and is_success = 1")
    List<CaesarTaskExecuteRecord> findRecordByPlan(String planUuid);
}
