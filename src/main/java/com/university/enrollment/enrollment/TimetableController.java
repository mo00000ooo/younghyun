package com.university.enrollment.enrollment;

import com.university.enrollment.auth.AllowedRoles;
import com.university.enrollment.auth.RequestUser;
import com.university.enrollment.auth.Role;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TimetableController {

    private final TimetableService timetableService;

    TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @GetMapping("/timetable")
    TimetableResponse mine(@AllowedRoles(Role.STUDENT) RequestUser user) {
        return timetableService.find(user.id());
    }

    @GetMapping("/students/{studentId}/timetable")
    TimetableResponse ofStudent(@AllowedRoles(Role.STAFF) RequestUser user, @PathVariable String studentId) {
        return timetableService.find(studentId);
    }
}
