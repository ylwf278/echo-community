package com.echo.community.infrastructure.mapper;

import com.echo.community.domain.PostLike;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface PostLikeMapper {
    @Select("SELECT post_id, user_id, created_at FROM post_like "
            + "WHERE post_id = #{postId} AND user_id = #{userId}")
    PostLike selectByPostAndUser(@Param("postId") Long postId, @Param("userId") Long userId);

    @Insert("INSERT INTO post_like (post_id, user_id, created_at) "
            + "VALUES (#{postId}, #{userId}, #{createdAt})")
    int insert(PostLike like);
}
