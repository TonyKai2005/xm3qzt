package com.xm3qzt.repository;

import com.xm3qzt.dto.agent.ReferencedConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ConversationMessageMapper {

    @Select("SELECT DISTINCT c.conversation_id, "
            + "CASE WHEN TRIM(COALESCE(c.title, '')) = '' THEN '未命名对话' ELSE c.title END AS title "
            + "FROM conversation_messages m JOIN conversations c ON c.conversation_id = m.conversation_id "
            + "WHERE m.agent_id = #{agentId} ORDER BY c.conversation_id ASC")
    List<ReferencedConversation> selectReferences(@Param("agentId") Long agentId);

    @Select("SELECT DISTINCT c.conversation_id, "
            + "CASE WHEN TRIM(COALESCE(c.title, '')) = '' THEN '未命名对话' ELSE c.title END AS title "
            + "FROM conversation_messages m JOIN conversations c ON c.conversation_id = m.conversation_id "
            + "WHERE m.agent_id = #{agentId} AND c.user_id = #{userId} "
            + "ORDER BY c.conversation_id ASC")
    List<ReferencedConversation> selectReferencesForUser(
            @Param("agentId") Long agentId,
            @Param("userId") Long userId);
}
