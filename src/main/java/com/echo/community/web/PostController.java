package com.echo.community.web;

import com.echo.community.service.PostService;
import com.echo.community.web.dto.CommentResponse;
import com.echo.community.web.dto.CreateCommentRequest;
import com.echo.community.web.dto.CreatePostRequest;
import com.echo.community.web.dto.PageResponse;
import com.echo.community.web.dto.PostDetailResponse;
import com.echo.community.web.dto.PostSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PostController {
    private final PostService postService;
    private final UserContext userContext;

    public PostController(PostService postService, UserContext userContext) {
        this.postService = postService;
        this.userContext = userContext;
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> createPost(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                        @Valid @RequestBody CreatePostRequest request) {
        return Map.of("postId", postService.createPost(userContext.currentUserId(userId), request));
    }

    @GetMapping("/posts/{postId}")
    public PostDetailResponse getPost(@PathVariable Long postId) {
        return postService.getPost(postId);
    }

    @GetMapping("/posts")
    public PageResponse<PostSummaryResponse> listPosts(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return postService.listPosts(pageNo, pageSize);
    }

    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createComment(@PathVariable Long postId,
                                         @RequestHeader(value = "X-User-Id", required = false) String userId,
                                         @Valid @RequestBody CreateCommentRequest request) {
        return postService.createComment(postId, userContext.currentUserId(userId), request);
    }

    @GetMapping("/posts/{postId}/comments")
    public List<CommentResponse> listComments(@PathVariable Long postId) {
        return postService.listComments(postId);
    }

    @PostMapping("/posts/{postId}/like")
    public Map<String, Boolean> like(@PathVariable Long postId,
                                    @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Map.of("liked", postService.like(postId, userContext.currentUserId(userId)));
    }

    @GetMapping("/rank/hot")
    public List<Long> hotPosts(@RequestParam(defaultValue = "20") int limit) {
        return postService.hotPosts(limit);
    }
}
