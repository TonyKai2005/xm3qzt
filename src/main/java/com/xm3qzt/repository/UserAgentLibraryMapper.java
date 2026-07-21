package com.xm3qzt.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm3qzt.entity.UserAgentLibrary;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserAgentLibraryMapper extends BaseMapper<UserAgentLibrary> {

    @Select("SELECT COUNT(*) FROM user_agent_library WHERE user_id = #{userId} AND agent_id = #{agentId}")
    long countLink(@Param("userId") Long userId, @Param("agentId") Long agentId);

    @Insert("INSERT IGNORE INTO user_agent_library(user_id, agent_id, created_at) "
            + "VALUES(#{userId}, #{agentId}, CURRENT_TIMESTAMP)")
    int addLink(@Param("userId") Long userId, @Param("agentId") Long agentId);

    @Delete("DELETE FROM user_agent_library WHERE user_id = #{userId} AND agent_id = #{agentId}")
    int removeForUser(@Param("userId") Long userId, @Param("agentId") Long agentId);

    @Delete("DELETE FROM user_agent_library WHERE agent_id = #{agentId}")
    int removeForAllUsers(@Param("agentId") Long agentId);
}
