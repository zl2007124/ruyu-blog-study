package xyz.kuailemao.service.impl;

import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.CommentService;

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

    @Override
    public ResponseResult<Void> addComment(Comment comment) {
        // TODO: Day 12 实现 —— 入库 + 投递 MQ 消息
        throw new UnsupportedOperationException("TODO: Day 12 实现 addComment");
    }

    @Override
    public ResponseResult<?> listComment(Long articleId, Integer page, Integer pageSize) {
        // TODO: Day 12 实现
        throw new UnsupportedOperationException("TODO: Day 12 实现 listComment");
    }
}
