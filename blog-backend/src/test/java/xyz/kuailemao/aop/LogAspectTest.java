package xyz.kuailemao.aop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.HandlerMapping;
import xyz.kuailemao.controller.RoleController;
import xyz.kuailemao.domain.DTO.RoleStatusDTO;
import xyz.kuailemao.domain.entity.OperationLog;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.handler.GlobalExceptionControllerHandler;
import xyz.kuailemao.mapper.OperationLogMapper;
import xyz.kuailemao.service.RoleService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class LogAspectTest {
    private final RoleService roles = mock(RoleService.class);
    private final OperationLogMapper logs = mock(OperationLogMapper.class);
    private final RoleStatusDTO dto = new RoleStatusDTO();
    private RoleController controller;

    @BeforeEach
    void setup() {
        var request = new MockHttpServletRequest("POST", "/role/update/status;sid=private-marker");
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/role/update/status");
        request.setRemoteUser("operator");
        request.addHeader("Authorization", "Bearer private-marker");

        LogAspect aspect = new LogAspect();
        ReflectionTestUtils.setField(aspect, "operationLogMapper", logs);
        ReflectionTestUtils.setField(aspect, "request", request);
        RoleController target = new RoleController();
        ReflectionTestUtils.setField(target, "roleService", roles);
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        controller = factory.getProxy();
        dto.setId(2L);
        dto.setStatus(1);
    }

    private OperationLog savedLog() {
        ArgumentCaptor<OperationLog> record = ArgumentCaptor.forClass(OperationLog.class);
        verify(logs).insert(record.capture());
        return record.getValue();
    }

    @Test
    void enabledRoleUsesOnlyAllowedFields() {
        dto.setStatus(0);
        when(logs.insert(any(OperationLog.class))).thenReturn(1);
        ResponseResult<Void> result = ResponseResult.success();
        when(roles.updateRoleStatus(dto)).thenReturn(result);
        assertSame(result, controller.updateRoleStatus(dto));
        OperationLog entry = savedLog();
        assertEquals("角色编号 2，目标状态为启用", entry.getDescription());
        assertEquals(0, entry.getState());
        assertEquals("operator", entry.getUserName());
        assertEquals("/role/update/status", entry.getReqAddress());
        assertNull(entry.getReqParameter());
        assertNull(entry.getReturnParameter());
        assertFalse(entry.toString().contains("private-marker"));
    }

    @Test
    void rejectedDisableIsAnAttemptAndDoesNotStoreResponseText() {
        when(logs.insert(any(OperationLog.class))).thenReturn(1);
        ResponseResult<Void> result = ResponseResult.failure("private-marker");
        when(roles.updateRoleStatus(dto)).thenReturn(result);
        assertSame(result, controller.updateRoleStatus(dto));
        OperationLog entry = savedLog();
        assertEquals("角色编号 2，目标状态为停用", entry.getDescription());
        assertEquals(1, entry.getState());
        assertFalse(entry.toString().contains("private-marker"));
    }

    @Test
    void exceptionsDoNotExposeMessagesOrMaskTheOriginalFailure(CapturedOutput output) {
        var failure = new BusinessException(1901, "private-marker");
        when(roles.updateRoleStatus(dto)).thenThrow(failure);
        when(logs.insert(any(OperationLog.class))).thenThrow(new IllegalStateException("private-marker"));
        assertSame(failure, assertThrows(BusinessException.class, () -> controller.updateRoleStatus(dto)));
        OperationLog entry = savedLog();
        assertEquals(2, entry.getState());
        assertEquals("BusinessException", entry.getException());
        assertFalse(entry.toString().contains("private-marker"));

        var handler = new GlobalExceptionControllerHandler();
        assertEquals(1901, handler.handleBusinessException(failure).getCode());
        handler.handleException(new IllegalArgumentException("private-marker", failure));
        assertTrue(output.getAll().contains("IllegalArgumentException"));
        assertFalse(output.getAll().contains("private-marker"));
    }
}
