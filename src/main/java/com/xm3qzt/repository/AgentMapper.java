package com.xm3qzt.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm3qzt.entity.Agent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AgentMapper extends BaseMapper<Agent> {

    @Select("SELECT * FROM agents WHERE agent_id = #{agentId} LIMIT 1 FOR UPDATE")
    Agent selectByIdForUpdate(@Param("agentId") Long agentId);

    @Select("SELECT a.* FROM agents a "
            + "WHERE a.status = 1 AND a.available = 1 "
            + "AND ((a.agent_type = 'USER_CREATED' AND a.created_by = #{userId}) "
            + "OR (a.agent_type = 'SYSTEM_PRESET' AND EXISTS ("
            + "SELECT 1 FROM user_agent_library l "
            + "WHERE l.user_id = #{userId} AND l.agent_id = a.agent_id))) "
            + "AND (#{keyword} = '' OR a.agent_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "ORDER BY a.agent_name ASC")
    List<Agent> selectVisibleForUser(
            @Param("userId") Long userId,
            @Param("keyword") String keyword);

    @Select("SELECT * FROM agents WHERE status = 1 AND available = 1 "
            + "AND (#{keyword} = '' OR agent_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "ORDER BY agent_name ASC")
    List<Agent> selectAllActive(@Param("keyword") String keyword);

    @Select("SELECT * FROM agents "
            + "WHERE agent_type = 'SYSTEM_PRESET' AND status = 1 AND available = 1 "
            + "AND (#{keyword} = '' OR agent_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "ORDER BY agent_name ASC")
    List<Agent> selectSystemCatalog(@Param("keyword") String keyword);

    @Update("UPDATE agents SET status = 0, available = 0, updated_at = CURRENT_TIMESTAMP "
            + "WHERE agent_id = #{agentId} AND status = 1")
    int markDeleted(@Param("agentId") Long agentId);
}
