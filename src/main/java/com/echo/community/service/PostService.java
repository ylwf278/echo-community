package com.echo.community.service;

import com.echo.community.cache.PostCacheService;
import com.echo.community.common.NotFoundException;
import com.echo.community.common.SensitiveWordException;
import com.echo.community.domain.AppUser;
import com.echo.community.domain.Comment;
import com.echo.community.domain.Post;
import com.echo.community.domain.PostLike;
import com.echo.community.domain.PostStat;
import com.echo.community.infrastructure.mapper.AppUserMapper;
import com.echo.community.infrastructure.mapper.CommentMapper;
import com.echo.community.infrastructure.mapper.PostLikeMapper;
import com.echo.community.infrastructure.mapper.PostMapper;
import com.echo.community.infrastructure.mapper.PostStatMapper;
import com.echo.community.moderation.SensitiveWordFilter;
import com.echo.community.rank.HotRankService;
import com.echo.community.web.dto.CommentResponse;
import com.echo.community.web.dto.CreateCommentRequest;
import com.echo.community.web.dto.CreatePostRequest;
import com.echo.community.web.dto.PageResponse;
import com.echo.community.web.dto.PostDetailResponse;
import com.echo.community.web.dto.PostSummaryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PostService {
    private static final String PUBLISHED = "PUBLISHED";

    private final PostMapper postMapper;
    private final PostStatMapper postStatMapper;
    private final AppUserMapper appUserMapper;
    private final CommentMapper commentMapper;
    private final PostLikeMapper postLikeMapper;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final PostCacheService postCacheService;
    private final HotRankService hotRankService;

    public PostService(PostMapper postMapper,
                       PostStatMapper postStatMapper,
                       AppUserMapper appUserMapper,
                       CommentMapper commentMapper,
                       PostLikeMapper postLikeMapper,
                       SensitiveWordFilter sensitiveWordFilter,
                       PostCacheService postCacheService,
                       HotRankService hotRankService) {
        this.postMapper = postMapper;
        this.postStatMapper = postStatMapper;
        this.appUserMapper = appUserMapper;
        this.commentMapper = commentMapper;
        this.postLikeMapper = postLikeMapper;
        this.sensitiveWordFilter = sensitiveWordFilter;
        this.postCacheService = postCacheService;
        this.hotRankService = hotRankService;
    }

    @Transactional
    public Long createPost(Long userId, CreatePostRequest request) {
        requireUser(userId);
        rejectIfSensitive(request.title() + "\n" + request.content());
        LocalDateTime now = LocalDateTime.now();
        Post post = new Post();
        post.setAuthorId(userId);
        post.setTitle(request.title().trim());
        post.setContent(request.content().trim());
        post.setStatus(PUBLISHED);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        postMapper.insert(post);

        PostStat stat = new PostStat();
        stat.setPostId(post.getId());
        stat.setLikeCount(0);
        stat.setCommentCount(0);
        stat.setViewCount(0);
        postStatMapper.insert(stat);
        hotRankService.onPostCreated(post.getId());
        return post.getId();
    }

    public PostDetailResponse getPost(Long postId) {
        PostDetailResponse response = postCacheService.getOrLoad(postId, () -> java.util.Optional.of(loadDetail(postId)))
                .orElseThrow(() -> new NotFoundException("post not found: " + postId));
        postStatMapper.incrementViewCount(postId);
        hotRankService.onViewed(postId);
        return response;
    }

    public PageResponse<PostSummaryResponse> listPosts(int pageNo, int pageSize) {
        int safePageNo = Math.max(1, pageNo);
        int safePageSize = Math.min(Math.max(1, pageSize), 50);
        List<Post> posts = postMapper.selectPublishedPage((safePageNo - 1) * safePageSize, safePageSize + 1);
        boolean hasMore = posts.size() > safePageSize;
        List<PostSummaryResponse> items = posts.stream().limit(safePageSize).map(this::toSummary).toList();
        return new PageResponse<>(items, safePageNo, safePageSize, hasMore);
    }

    @Transactional
    public CommentResponse createComment(Long postId, Long userId, CreateCommentRequest request) {
        requirePost(postId);
        requireUser(userId);
        rejectIfSensitive(request.content());
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(request.content().trim());
        comment.setStatus(PUBLISHED);
        comment.setCreatedAt(LocalDateTime.now());
        commentMapper.insert(comment);
        postStatMapper.incrementCommentCount(postId);
        postCacheService.evict(postId);
        hotRankService.onCommented(postId);
        return new CommentResponse(comment.getId(), comment.getPostId(), comment.getUserId(),
                comment.getContent(), comment.getCreatedAt());
    }

    public List<CommentResponse> listComments(Long postId) {
        requirePost(postId);
        return commentMapper.selectByPostId(postId).stream()
                .map(comment -> new CommentResponse(comment.getId(), comment.getPostId(), comment.getUserId(),
                        comment.getContent(), comment.getCreatedAt()))
                .toList();
    }

    @Transactional
    public boolean like(Long postId, Long userId) {
        requirePost(postId);
        requireUser(userId);
        PostLike existing = postLikeMapper.selectByPostAndUser(postId, userId);
        if (existing != null) {
            return false;
        }
        PostLike like = new PostLike();
        like.setPostId(postId);
        like.setUserId(userId);
        like.setCreatedAt(LocalDateTime.now());
        try {
            postLikeMapper.insert(like);
        } catch (DuplicateKeyException ignored) {
            return false;
        }
        postStatMapper.incrementLikeCount(postId);
        postCacheService.evict(postId);
        hotRankService.onLiked(postId);
        return true;
    }

    public List<Long> hotPosts(int limit) {
        return hotRankService.top(Math.min(Math.max(1, limit), 100));
    }

    private PostDetailResponse loadDetail(Long postId) {
        Post post = requirePost(postId);
        PostStat stat = requireStat(postId);
        AppUser author = requireUser(post.getAuthorId());
        return new PostDetailResponse(post.getId(), post.getAuthorId(), author.getNickname(), post.getTitle(),
                post.getContent(), post.getCreatedAt(), post.getUpdatedAt(), stat.getLikeCount(),
                stat.getCommentCount(), stat.getViewCount());
    }

    private PostSummaryResponse toSummary(Post post) {
        PostStat stat = requireStat(post.getId());
        AppUser author = requireUser(post.getAuthorId());
        double score = stat.getLikeCount() * 3D + stat.getCommentCount() * 5D + stat.getViewCount();
        return new PostSummaryResponse(post.getId(), post.getAuthorId(), author.getNickname(), post.getTitle(),
                post.getCreatedAt(), stat.getLikeCount(), stat.getCommentCount(), stat.getViewCount(), score);
    }

    private Post requirePost(Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || !PUBLISHED.equals(post.getStatus())) {
            throw new NotFoundException("post not found: " + postId);
        }
        return post;
    }

    private PostStat requireStat(Long postId) {
        PostStat stat = postStatMapper.selectById(postId);
        if (stat == null) {
            throw new NotFoundException("post stat not found: " + postId);
        }
        return stat;
    }

    private AppUser requireUser(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new NotFoundException("user not found: " + userId);
        }
        return user;
    }

    private void rejectIfSensitive(String text) {
        if (sensitiveWordFilter.containsSensitiveWord(text)) {
            throw new SensitiveWordException("content contains sensitive words");
        }
    }
}
