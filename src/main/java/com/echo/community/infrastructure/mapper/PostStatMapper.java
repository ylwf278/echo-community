package com.echo.community.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echo.community.domain.PostStat;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;

public interface PostStatMapper extends BaseMapper<PostStat> {
    @Update("UPDATE post_stat SET view_count = view_count + 1 WHERE post_id = #{postId}")
    int incrementViewCount(@Param("postId") Long postId);

    @Update("UPDATE post_stat SET like_count = like_count + 1 WHERE post_id = #{postId}")
    int incrementLikeCount(@Param("postId") Long postId);

    @Update("UPDATE post_stat SET comment_count = comment_count + 1 WHERE post_id = #{postId}")
    int incrementCommentCount(@Param("postId") Long postId);
}
