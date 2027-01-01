package com.echo.community;

import com.echo.community.domain.Post;
import com.echo.community.infrastructure.mapper.PostMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PostControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PostMapper postMapper;

    @Test
    void createsReadsCommentsAndLikesPost() throws Exception {
        String response = mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Caching\",\"content\":\"Cache aside\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postId").isNumber())
                .andReturn().getResponse().getContentAsString();
        long postId = Long.parseLong(response.replaceAll("\\D+", ""));

        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Caching"))
                .andExpect(jsonPath("$.viewCount").value(0));

        mockMvc.perform(post("/api/posts/{id}/like", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(true));

        mockMvc.perform(post("/api/posts/{id}/like", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(false));

        mockMvc.perform(post("/api/posts/{id}/comments", postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Useful post\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Useful post"));

        mockMvc.perform(get("/api/posts/{id}/comments", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Useful post"));

        Post post = postMapper.selectById(postId);
        assertThat(post.getTitle()).isEqualTo("Caching");
    }

    @Test
    void rejectsSensitivePost() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"bad\",\"content\":\"包含枪支\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CONTENT_REJECTED"));
    }
}
