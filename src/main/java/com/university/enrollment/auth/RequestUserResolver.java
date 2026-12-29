package com.university.enrollment.auth;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import java.util.Arrays;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 사용자 정보를 읽는 유일한 곳이다.
 * 포털과의 실제 연결 방식(예: 서명된 토큰)이 정해지면 이 클래스만 바꾼다.
 */
@Component
class RequestUserResolver implements HandlerMethodArgumentResolver {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_ROLE_HEADER = "X-User-Role";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AllowedRoles.class)
                && parameter.getParameterType() == RequestUser.class;
    }

    @Override
    public RequestUser resolveArgument(
            MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest request, WebDataBinderFactory binderFactory) {
        RequestUser user = readUser(request);
        Role[] allowed = parameter.getParameterAnnotation(AllowedRoles.class).value();
        if (!Arrays.asList(allowed).contains(user.role())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        return user;
    }

    private RequestUser readUser(NativeWebRequest request) {
        String id = request.getHeader(USER_ID_HEADER);
        String roleName = request.getHeader(USER_ROLE_HEADER);
        if (id == null || id.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        Role role = Arrays.stream(Role.values())
                .filter(candidate -> candidate.name().equals(roleName))
                .findFirst()
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED));
        return new RequestUser(id.strip(), role);
    }
}
