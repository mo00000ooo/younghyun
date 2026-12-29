package com.university.enrollment.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러의 {@link RequestUser} 파라미터에 붙여 호출할 수 있는 역할을 정한다.
 * 권한을 다른 입력값보다 먼저 검사하도록 첫 번째 파라미터로 둔다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface AllowedRoles {

    Role[] value();
}
