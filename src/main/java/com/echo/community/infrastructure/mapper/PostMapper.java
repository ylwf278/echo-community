package com.echo.community.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echo.community.domain.Post;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PostMapper extends BaseMapper<Post> {
    @Select("SELECT * FROM post WHERE status = 'PUBLISHED' ORDER BY created_at DESC, id DESC LIMIT #{offset}, #{limit}")
    List<Post> selectPublishedPage(@Param("offset") int offset, @Param("limit") int limit);
}
