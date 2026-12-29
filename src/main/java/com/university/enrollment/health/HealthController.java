package com.university.enrollment.health;

import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 웹 서버는 ApplicationRunner보다 먼저 요청을 받기 시작한다.
 * Spring은 모든 Runner가 끝난 뒤에 readiness를 ACCEPTING_TRAFFIC으로 바꾸므로,
 * 이 값을 확인하면 초기 데이터가 준비되기 전에 200을 반환하지 않는다.
 */
@RestController
class HealthController {

    private final ApplicationAvailability availability;

    HealthController(ApplicationAvailability availability) {
        this.availability = availability;
    }

    @GetMapping("/health")
    ResponseEntity<HealthResponse> health() {
        if (availability.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC) {
            return ResponseEntity.ok(new HealthResponse("UP"));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new HealthResponse("STARTING"));
    }

    record HealthResponse(String status) {
    }
}
