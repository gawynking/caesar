package com.caesar.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.caesar.entity.CaesarTaskReviewRecord;
import com.caesar.entity.dto.CaesarReviewTaskDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Insert;

import java.util.List;


@Mapper
public interface TaskReviewRecordMapper extends BaseMapper<CaesarTaskReviewRecord> {

    @Select("select max(1) as is_submit \n" +
            "from caesar_task_review_record t1 \n" +
            "join (\n" +
            "\tselect max(id) as id \n" +
            "\tfrom caesar_task_review_record \n" +
            "\twhere task_id = #{taskId} \n" +
            ") t2 on t1.id = t2.id \n" +
            "where t1.task_id = #{taskId} \n" +
            "  and t1.review_status = 1 \n" +
            "  and t1.review_result = 0")
    Boolean taskAlreadySubmitted(int taskId);




    @Select({
            "<script>",
            "SELECT r.id, r.task_id AS taskId, r.task_name AS taskName, r.task_version AS version, r.pre_version AS preVersion, ",
            "u.username AS submitUsername, r.code_desc AS codeDesc, ",
            "r.review_status AS reviewStatus, r.review_result AS reviewResult, r.create_time AS createTime, ",
            "current_task.task_script AS currentCode, previous_task.task_script AS lastCode ",
            "FROM caesar_task_review_record r ",
            "JOIN caesar_user u ON u.id = r.submit_user_id ",
            "JOIN caesar_task current_task ON current_task.task_name = r.task_name AND current_task.version = r.task_version ",
            "LEFT JOIN caesar_task previous_task ON previous_task.task_name = r.task_name AND previous_task.version = r.pre_version ",
            "WHERE r.review_status = 1 AND r.review_result = 0 ",
            "AND current_task.is_deleted = 0 ",
            "AND (#{superAdmin} = 1 OR (EXISTS (SELECT 1 FROM caesar_task_review_record_reviewer assigned ",
            "WHERE assigned.record_id = r.id AND assigned.user_id = #{reviewerId}) AND EXISTS (",
            "SELECT 1 FROM caesar_task_review_config c ",
            "JOIN caesar_user_group ug ON ug.group_id = c.group_id AND ug.user_id = #{reviewerId} ",
            "WHERE c.group_id = current_task.group_id AND c.task_type = current_task.task_type ",
            "AND c.review_user = #{reviewerId}))) ",
            "<if test='taskKeyword != null and taskKeyword.trim() != \"\"'>",
            "AND r.task_name LIKE CONCAT('%', #{taskKeyword}, '%') ",
            "</if>",
            "ORDER BY r.create_time DESC",
            "</script>"
    })
    List<CaesarReviewTaskDto> getPendingReviewTasks(@Param("reviewerId") int reviewerId,
                                                   @Param("superAdmin") boolean superAdmin,
                                                   @Param("taskKeyword") String taskKeyword);

    @Select({
            "<script>",
            "SELECT r.id, r.task_id AS taskId, r.task_name AS taskName, r.task_version AS version, r.pre_version AS preVersion, ",
            "u.username AS submitUsername, r.code_desc AS codeDesc, ",
            "r.review_status AS reviewStatus, r.review_result AS reviewResult, r.create_time AS createTime, r.audit_message AS auditMessage, ",
            "current_task.task_script AS currentCode, previous_task.task_script AS lastCode ",
            "FROM caesar_task_review_record r JOIN caesar_user u ON u.id = r.submit_user_id ",
            "JOIN caesar_task current_task ON current_task.task_name = r.task_name AND current_task.version = r.task_version ",
            "LEFT JOIN caesar_task previous_task ON previous_task.task_name = r.task_name AND previous_task.version = r.pre_version ",
            "WHERE (r.review_status &lt;&gt; 1 OR r.review_result &lt;&gt; 0) AND current_task.is_deleted = 0 ",
            "AND (#{superAdmin} = 1 OR (EXISTS (SELECT 1 FROM caesar_task_review_record_reviewer assigned ",
            "WHERE assigned.record_id = r.id AND assigned.user_id = #{reviewerId}) AND EXISTS (",
            "SELECT 1 FROM caesar_task_review_config c JOIN caesar_user_group ug ON ug.group_id = c.group_id AND ug.user_id = #{reviewerId} ",
            "WHERE c.group_id = current_task.group_id AND c.task_type = current_task.task_type ",
            "AND c.review_user = #{reviewerId}))) ",
            "<if test='taskKeyword != null and taskKeyword.trim() != \"\"'>",
            "AND r.task_name LIKE CONCAT('%', #{taskKeyword}, '%') ",
            "</if>",
            "ORDER BY r.update_time DESC, r.id DESC",
            "</script>"
    })
    List<CaesarReviewTaskDto> getReviewedTasks(@Param("reviewerId") int reviewerId,
                                               @Param("superAdmin") boolean superAdmin,
                                               @Param("taskKeyword") String taskKeyword);

    @Select("select count(1) from caesar_task_review_config c " +
            "join caesar_user_group ug on ug.group_id = c.group_id and ug.user_id = #{userId} " +
            "where c.review_user = #{userId}")
    int countReviewerPermissions(@Param("userId") int userId);

    @Select("select count(1) from caesar_task_review_record r " +
            "join caesar_task t on t.id = r.task_id " +
            "where r.id = #{recordId} and r.task_id = #{taskId} and r.review_status = 1 and r.review_result = 0 " +
            "and t.is_deleted = 0 " +
            "and (#{superAdmin} = 1 or (exists (select 1 from caesar_task_review_record_reviewer assigned " +
            "where assigned.record_id = r.id and assigned.user_id = #{reviewerId}) and exists (" +
            "select 1 from caesar_task_review_config c join caesar_user_group ug " +
            "on ug.group_id = c.group_id and ug.user_id = #{reviewerId} " +
            "where c.group_id = t.group_id and c.task_type = t.task_type " +
            "and c.review_user = #{reviewerId})))")
    int canReview(@Param("recordId") int recordId, @Param("taskId") int taskId,
                  @Param("reviewerId") int reviewerId, @Param("superAdmin") boolean superAdmin);

    @Select("select count(1) from caesar_task_review_record r join caesar_task t on t.id = r.task_id " +
            "where r.id = #{recordId} and r.task_id = #{taskId} and t.is_deleted = 0 " +
            "and (#{superAdmin} = 1 or (exists (select 1 from caesar_task_review_record_reviewer assigned " +
            "where assigned.record_id = r.id and assigned.user_id = #{reviewerId}) and exists (" +
            "select 1 from caesar_task_review_config c join caesar_user_group ug " +
            "on ug.group_id = c.group_id and ug.user_id = #{reviewerId} " +
            "where c.group_id = t.group_id and c.task_type = t.task_type " +
            "and c.review_user = #{reviewerId})))")
    int canViewReview(@Param("recordId") int recordId, @Param("taskId") int taskId,
                      @Param("reviewerId") int reviewerId, @Param("superAdmin") boolean superAdmin);

    @Select("select task_version from caesar_task_review_record where id = #{recordId} and task_id = #{taskId}")
    Integer getReviewTaskVersion(@Param("recordId") int recordId, @Param("taskId") int taskId);

    @Insert({
            "<script>",
            "INSERT IGNORE INTO caesar_task_review_record_reviewer (record_id, user_id) VALUES ",
            "<foreach collection='reviewerIds' item='reviewerId' separator=','>",
            "(#{recordId}, #{reviewerId})",
            "</foreach>",
            "</script>"
    })
    int insertRecordReviewers(@Param("recordId") int recordId, @Param("reviewerIds") List<Integer> reviewerIds);

    @Update("update caesar_task_review_record set review_status = #{reviewStatus},review_result=#{reviewResult},audit_message=#{auditMessage},review_user=#{reviewerId} " +
            "where id=#{id} and task_id=#{taskId} and review_status=1 and review_result=0")
    Boolean review(@Param("id") int id, @Param("taskId") int taskId, @Param("reviewStatus") int reviewStatus,
                   @Param("reviewResult") int reviewResult, @Param("auditMessage") String auditMessage,
                   @Param("reviewerId") int reviewerId);


}

