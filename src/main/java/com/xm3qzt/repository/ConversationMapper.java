package com.xm3qzt.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm3qzt.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {

    @Select("SELECT * FROM conversation WHERE user_id = #{userId} AND deleted = 0 "
            + "ORDER BY update_time DESC, id DESC")
    List<Conversation> selectForUser(@Param("userId") Long userId);
}
