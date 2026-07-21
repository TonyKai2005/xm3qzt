package com.xm3qzt.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm3qzt.dto.agent.ReferencedConversation;
import com.xm3qzt.entity.ConversationMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ConversationMessageMapper extends BaseMapper<ConversationMessage> {

    @Select("SELECT DISTINCT c.id AS conversation_id, "
            + "CASE WHEN TRIM(COALESCE(c.title, '')) = '' THEN '未命名对话' ELSE c.title END AS title "
            + "FROM conversation_message m JOIN conversation c ON c.id = m.conversation_id "
            + "WHERE m.agent_id = #{agentId} AND m.deleted = 0 AND c.deleted = 0 ORDER BY c.id ASC")
    List<ReferencedConversation> selectReferences(@Param("agentId") Long agentId);

    @Select("SELECT DISTINCT c.id AS conversation_id, "
            + "CASE WHEN TRIM(COALESCE(c.title, '')) = '' THEN '未命名对话' ELSE c.title END AS title "
            + "FROM conversation_message m JOIN conversation c ON c.id = m.conversation_id "
            + "WHERE m.agent_id = #{agentId} AND c.user_id = #{userId} "
            + "AND m.deleted = 0 AND c.deleted = 0 ORDER BY c.id ASC")
    List<ReferencedConversation> selectReferencesForUser(
            @Param("agentId") Long agentId,
            @Param("userId") Long userId);

    @Select("SELECT * FROM (SELECT * FROM conversation_message "
            + "WHERE conversation_id = #{conversationId} AND deleted = 0 "
            + "ORDER BY id DESC LIMIT #{limit}) recent ORDER BY id ASC")
    List<ConversationMessage> selectRecentMessages(
            @Param("conversationId") Long conversationId,
            @Param("limit") int limit);
}
