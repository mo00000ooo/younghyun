package com.university.enrollment.enrollment;

import com.university.enrollment.auth.AllowedRoles;
import com.university.enrollment.auth.RequestUser;
import com.university.enrollment.auth.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 주소와 본문에 학번을 받지 않는다. 항상 요청한 학생 본인의 신청만 다룬다. */
@RestController
class EnrollmentController {

    private final EnrollmentService enrollmentService;

    EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    EnrollmentResponse enroll(@AllowedRoles(Role.STUDENT) RequestUser user, @Valid @RequestBody EnrollRequest request) {
        return enrollmentService.enroll(user.id(), request.courseId());
    }

    @DeleteMapping("/enrollments/{courseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AllowedRoles(Role.STUDENT) RequestUser user, @PathVariable Long courseId) {
        enrollmentService.cancel(user.id(), courseId);
    }

    record EnrollRequest(@NotNull Long courseId) {
    }
}
