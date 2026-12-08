package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.CommentListVO;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.CommentService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 评论服务实现（Day 12 实现）。
 *
 * 异步邮件思路：
 * 1. 评论入库
 * 2. 用 RabbitTemplate.convertAndSend() 把"评论信息"投递到邮件队列
 * 3. 消费者（EmailQueueListener）收到消息后发邮件通知作者
 * 这样发邮件（慢操作）不阻塞评论接口（快操作），实现解耦。
 */
@Service
public class CommentServiceImpl implements CommentService {

    @Resource
    private SecurityUtils securityUtils;
    @Resource
    private ArticleMapper articleMapper;
    @Resource
    private CommentMapper commentMapper;
    @Resource
    private RabbitTemplate rabbitTemplate;
    @Resource
    private UserMapper userMapper;

    @Override
    public ResponseResult<Void> addComment(CommentAddDTO commentAddDTO) {
       //检查用户是否登录
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            return ResponseResult.failure("用户未登录");
        }

        Long articleId = commentAddDTO.getArticleId();
        if (articleId == null) {
            return ResponseResult.failure("文章编号参数错误");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null
                || article.getStatus() == null
                || article.getStatus() != 1) {
            return ResponseResult.failure("文章不存在或不是公开状态");
        }
        Comment comment = Comment.builder()
                .type(1)
                .typeId(articleId)
                .commentContent(commentAddDTO.getContent())
                .commentUserId(userId)
                .isCheck(1)
                .isDeleted(0)
                .updateTime(new Date())
                .createTime(new Date())
                .build();

       int count =  commentMapper.insert(comment);
       if (count == 0) {
           return ResponseResult.failure("评论失败");
       }
        Long commentId = comment.getId();
        String message = String.valueOf(commentId);

        rabbitTemplate.convertAndSend(
                RabbitConfig.COMMENT_QUEUE,
                message
        );
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<?> listComment(Long articleId, Integer page, Integer pageSize) {
      //分页查询
        if (articleId == null || articleId <= 0) {
            return ResponseResult.failure("文章编号参数错误");
        }
        if (page == null || page < 1) {
            return ResponseResult.failure("页码参数错误");
        }

        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            return ResponseResult.failure("每页数量必须在1到100之间");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null
                || article.getStatus() == null
                || article.getStatus() != 1) {
            return ResponseResult.failure("文章不存在或不是公开状态");
        }
        Page<Comment> commentPage = new Page<>(page, pageSize);
        QueryWrapper<Comment> condition = new QueryWrapper<>();
        condition.eq("type", 1)
                .eq("type_id", articleId)
                .eq("is_deleted", 0)
                .eq("is_check", 1)
                .isNull("parent_id")
                .orderByDesc("create_time")
                .orderByDesc("id");

        commentPage = commentMapper.selectPage(commentPage, condition);
        Page<CommentListVO> resultPage = new Page<>(
                commentPage.getCurrent(),
                commentPage.getSize(),
                commentPage.getTotal()
        );
        List<CommentListVO> voList = new ArrayList<>();
        for(Comment comment : commentPage.getRecords())
        {
            CommentListVO vo = CommentListVO.builder()
                    .id(comment.getId())
                    .articleId(comment.getTypeId())
                    .commentContent(comment.getCommentContent())
                    .createTime(comment.getCreateTime())
                    .build();
            vo.setNickname("用户已注销");
            vo.setAvatar("");
            User user = userMapper.selectById(comment.getCommentUserId());
            if (user != null &&Integer.valueOf(0).equals(user.getIsDeleted())) {

                String nickname = user.getNickname();
                if (nickname == null || nickname.isBlank()) {
                    nickname = "用户";
                }
                vo.setNickname(nickname);
                if(user.getAvatar() != null) {
                    vo.setAvatar(user.getAvatar());
                }
            }
            voList.add(vo);
        }
        resultPage.setRecords(voList);
        return ResponseResult.success(resultPage);
    }
}
