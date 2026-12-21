package xyz.kuailemao.aop;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerMapping;
import xyz.kuailemao.annotation.LogAnnotation;
import xyz.kuailemao.domain.DTO.ArticleAddDTO;
import xyz.kuailemao.domain.DTO.ArticleStatusDTO;
import xyz.kuailemao.domain.DTO.ArticleTopDTO;
import xyz.kuailemao.domain.DTO.ArticleUpdateDTO;
import xyz.kuailemao.domain.DTO.CategoryDTO;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.DTO.RolePermissionAssignDTO;
import xyz.kuailemao.domain.DTO.RoleStatusDTO;
import xyz.kuailemao.domain.DTO.TagDTO;
import xyz.kuailemao.domain.DTO.UserRoleAssignDTO;
import xyz.kuailemao.domain.entity.OperationLog;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.enums.RespEnum;
import xyz.kuailemao.mapper.OperationLogMapper;

import java.util.Date;
import java.util.List;
import java.util.StringJoiner;


@Slf4j
@Aspect
@Component
public class LogAspect {

    @Resource
    private OperationLogMapper operationLogMapper;

    @Resource
    private HttpServletRequest request;

    @Around(value = "@annotation(logAnnotation)", argNames = "joinPoint,logAnnotation")
    public Object around(ProceedingJoinPoint joinPoint, LogAnnotation logAnnotation) throws Throwable {

        long startTime = System.nanoTime();

        int state = 2;

        String exceptionType = null;

        try {

            Object result = joinPoint.proceed();

            state = 1;

            if (result instanceof ResponseResult<?> response) {

                if (RespEnum.SUCCESS.getCode().equals(response.getCode())) {
                    state = 0;
                }
            }
            return result;

        } catch (Throwable e) {

            exceptionType = e.getClass().getSimpleName();
            throw e;

        } finally {

            long time = (System.nanoTime() - startTime) / 1_000_000;

            try {
                saveLog(
                        joinPoint,
                        logAnnotation,
                        state,
                        time,
                        exceptionType
                );

            } catch (RuntimeException e) {

                log.warn("操作日志保存失败，异常类型为{}",
                        e.getClass().getSimpleName());
            }
        }
    }

    /** 只记录明确允许的字段。目标状态表示操作意图，实际结果看 state。 */
    private String buildDescription(Object[] args, String idLabel) {
        if (args.length != 1) {
            return null;
        }
        Object arg = args[0];
        if (arg instanceof RoleStatusDTO dto) {
            if (Integer.valueOf(0).equals(dto.getStatus())) {
                return "角色编号 " + dto.getId() + "，目标状态为启用";
            }
            if (Integer.valueOf(1).equals(dto.getStatus())) {
                return "角色编号 " + dto.getId() + "，目标状态为停用";
            }
        }
        if (arg instanceof ArticleAddDTO dto) {
            return "分类编号 " + dto.getCategoryId() + "，目标状态为" + articleStatus(dto.getStatus());
        }
        if (arg instanceof ArticleUpdateDTO dto) {
            return "文章编号 " + dto.getId() + "，目标状态为" + articleStatus(dto.getStatus());
        }
        if (arg instanceof ArticleStatusDTO dto) {
            return "文章编号 " + dto.getId() + "，目标状态为" + articleStatus(dto.getStatus());
        }
        if (arg instanceof ArticleTopDTO dto) {
            String action = Integer.valueOf(1).equals(dto.getIsTop()) ? "置顶" : "取消置顶";
            return "文章编号 " + dto.getId() + "，申请" + action;
        }
        if (arg instanceof CommentAuditDTO dto) {
            String status = Integer.valueOf(1).equals(dto.getIsCheck()) ? "审核通过" : "未审核";
            return "评论编号 " + dto.getId() + "，目标状态为" + status;
        }
        // 只存目标和数量，避免把整份授权清单写入日志。
        if (arg instanceof UserRoleAssignDTO dto && dto.getRoleIds() != null) {
            return "用户编号 " + dto.getUserId() + "，提交角色数 " + dto.getRoleIds().size();
        }
        if (arg instanceof RolePermissionAssignDTO dto && dto.getPermissionIds() != null) {
            return "角色编号 " + dto.getRoleId() + "，提交权限数 " + dto.getPermissionIds().size();
        }

        // 分类和标签的新增、修改共用 DTO。新增时不能把客户端传入的 id 当作新主键。
        if (idLabel.isBlank()) {
            return null;
        }
        if (arg instanceof CategoryDTO dto && dto.getId() != null) {
            return idLabel + "编号 " + dto.getId();
        }
        if (arg instanceof TagDTO dto && dto.getId() != null) {
            return idLabel + "编号 " + dto.getId();
        }
        if (arg instanceof Long id) {
            return idLabel + "编号 " + id;
        }
        if (arg instanceof List<?> ids) {
            return describeDeletion(idLabel, ids);
        }
        return null;
    }

    private String articleStatus(Integer status) {
        if (Integer.valueOf(1).equals(status)) return "公开";
        if (Integer.valueOf(2).equals(status)) return "私密";
        if (Integer.valueOf(3).equals(status)) return "草稿";
        return "未知";
    }

    // description 只有 100 个字符，批量删除最多展示三个数字编号。
    private String describeDeletion(String label, List<?> ids) {
        String summary = "提交删除" + label + "数 " + ids.size();
        if (ids.isEmpty()) return summary;

        StringJoiner numbers = new StringJoiner("、");
        for (int i = 0; i < Math.min(3, ids.size()); i++) {
            if (!(ids.get(i) instanceof Long id) || id <= 0) return summary;
            numbers.add(id.toString());
        }
        return summary + (ids.size() > 3 ? "，前 3 个编号 " : "，编号 ") + numbers;
    }

    private void saveLog(ProceedingJoinPoint joinPoint,
                         LogAnnotation logAnnotation,
                         int state,
                         long time,
                         String exceptionType) {

        // 1. 获取当前操作人员
        String userName = request.getRemoteUser();

        if (userName == null || userName.isBlank()) {
            userName = "未知用户";
        }

        // 2. 获取操作方法
        String method = joinPoint.getSignature().toShortString();

        // 3. 创建日志实体
        OperationLog operationLog = new OperationLog();

        operationLog.setModule(logAnnotation.module());
        operationLog.setOperation(logAnnotation.operation());
        operationLog.setDescription(buildDescription(joinPoint.getArgs(), logAnnotation.idLabel()));

        operationLog.setUserName(userName);
        operationLog.setIp(request.getRemoteAddr());

        operationLog.setState(state);
        operationLog.setMethod(method);

        operationLog.setReqMapping(request.getMethod());
        // 只存 Spring 匹配的路由模板，避免将实际路径参数写入日志。
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        operationLog.setReqAddress(pattern instanceof String path ? path : "未知路径");

        operationLog.setTime(time);
        operationLog.setException(exceptionType);

        Date now = new Date();

        operationLog.setCreateTime(now);
        operationLog.setUpdateTime(now);
        operationLog.setIsDeleted(0);

        // 4. 保存操作日志
        int rows = operationLogMapper.insert(operationLog);

        if (rows != 1) {
            log.warn("操作日志写入失败");
        }
    }
}
