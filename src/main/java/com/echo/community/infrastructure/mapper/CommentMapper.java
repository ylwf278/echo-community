package com.echo.community.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echo.community.domain.Comment;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommentMapper extends BaseMapper<Comment> {
    @Select("SELECT * FROM comment WHERE post_id = #{postId} ORDER BY created_at ASC, id ASC")
    List<Comment> selectByPostId(@Param("postId") Long postId);
}
