package com.caesar.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.caesar.entity.CaesarTaskTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TaskTemplateMapper extends BaseMapper<CaesarTaskTemplate> {

    @Select("select task_script " +
            "from caesar_task_template " +
            "where engine = #{engine} " +
            "  and owner_id = #{createdUser} " +
            "  and is_default = 1 order by id desc limit 1")
    String getTaskTemplateScriptFromOwnerAndEngine(int createdUser, int engine);
}
