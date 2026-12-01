package com.chbcraft.auth.controller;

import com.chbcraft.authCommon.exceptions.AuthError;
import com.chbcraft.authCommon.exceptions.UnauthorizedException;
import com.chbcraft.auth.service.UserService;
import com.chcbcraft.dto.User;
import com.chcbcraft.dto.vo.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UserController#token/validate（Bearer 化改版，009-flutter-double-token 配套）单元测试
 * <p>
 * 覆盖：凭证头缺失/非 Bearer 前缀的兜底拒绝；Bearer 头透传 service 校验；
 * service 抛 UnauthorizedException 时原样上抛（由 GlobalExceptionHandler 统一转 401）。
 */
class UserControllerValidateTest {

    private UserController controller;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = Mockito.mock(UserService.class);
        controller = new UserController();
        ReflectionTestUtils.setField(controller, "userService", userService);
    }

    @Test
    void missingAuthHeaderReturnsUnauthorized() {
        Result<User> result = controller.getInfoByToken(null);

        assertEquals(401, result.getCode());
        assertEquals(AuthError.UNAUTHORIZED.name(), result.getErr());
        verify(userService, never()).validAccTokenAndExtract(Mockito.anyString());
    }

    @Test
    void nonBearerHeaderReturnsUnauthorized() {
        Result<User> result = controller.getInfoByToken("Basic dXNlcjpwYXNz");

        assertEquals(401, result.getCode());
        assertEquals(AuthError.UNAUTHORIZED.name(), result.getErr());
        verify(userService, never()).validAccTokenAndExtract(Mockito.anyString());
    }

    @Test
    void validBearerHeaderDelegatesToService() {
        User user = new User();
        user.setId(7);
        user.setAccount("tester");
        when(userService.validAccTokenAndExtract("Bearer valid-token")).thenReturn(user);

        Result<User> result = controller.getInfoByToken("Bearer valid-token");

        assertEquals(200, result.getCode());
        assertEquals("tester", result.getData().getAccount());
    }

    @Test
    void expiredTokenExceptionPropagates() {
        when(userService.validAccTokenAndExtract("Bearer expired"))
                .thenThrow(new UnauthorizedException(AuthError.EXPIRED_NEED_REFRESH));

        assertThrows(UnauthorizedException.class,
                () -> controller.getInfoByToken("Bearer expired"));
    }
}
