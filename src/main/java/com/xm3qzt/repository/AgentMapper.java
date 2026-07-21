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

    @Select("SELECT * FROM agent WHERE id = #{agentId} LIMIT 1 FOR UPDATE")
    Agent selectByIdForUpdate(@Param("agentId") Long agentId);

    @Select("SELECT a.* FROM agent a "
            + "WHERE a.deleted = 0 "
            + "AND (a.created_by = #{userId} OR (a.created_by IS NULL AND EXISTS ("
            + "SELECT 1 FROM user_agent_library l "
            + "WHERE l.user_id = #{userId} AND l.agent_id = a.id))) "
            + "AND (#{keyword} = '' OR a.name LIKE CONCAT('%', #{keyword}, '%')) "
            + "ORDER BY a.name ASC")
    List<Agent> selectVisibleForUser(
            @Param("userId") Long userId,
            @Param("keyword") String keyword);

    @Select("SELECT * FROM agent WHERE deleted = 0 "
            + "AND (#{keyword} = '' OR name LIKE CONCAT('%', #{keyword}, '%')) "
            + "ORDER BY name ASC")
    List<Agent> selectAllActive(@Param("keyword") String keyword);

    @Select("SELECT * FROM agent WHERE created_by IS NULL AND deleted = 0 "
            + "AND (#{keyword} = '' OR name LIKE CONCAT('%', #{keyword}, '%')) "
            + "ORDER BY name ASC")
    List<Agent> selectSystemCatalog(@Param("keyword") String keyword);

    @Update("UPDATE agent SET deleted = 1, update_time = CURRENT_TIMESTAMP "
            + "WHERE id = #{agentId} AND deleted = 0")
    int markDeleted(@Param("agentId") Long agentId);
}
