package com.university.enrollment.support;

import com.jayway.jsonpath.JsonPath;
import com.university.enrollment.course.ClassTime;
import com.university.enrollment.course.CourseRepository;
import com.university.enrollment.enrollment.EnrollmentRepository;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/** 실제 서버를 띄우고 HTTP로 호출하는 테스트의 공통 기능. 초기 데이터가 있는 DB를 함께 쓴다. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestData.class)
public abstract class ApiTest {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    protected TestData data;

    @Autowired
    protected CourseRepository courseRepository;

    @Autowired
    protected EnrollmentRepository enrollmentRepository;

    protected record Response(int status, String body) {

        public <T> T get(String path) {
            return JsonPath.read(body, path);
        }

        public String code() {
            return get("$.code");
        }
    }

    protected Response get(String path, String... headers) {
        return send("GET", path, null, headers);
    }

    protected Response enroll(String studentId, Long courseId) {
        return send("POST", "/enrollments", "{\"courseId\": %d}".formatted(courseId), student(studentId));
    }

    protected Response cancel(String studentId, Long courseId) {
        return send("DELETE", "/enrollments/" + courseId, null, student(studentId));
    }

    protected Response send(String method, String path, String jsonBody, String... headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, jsonBody == null ? BodyPublishers.noBody() : BodyPublishers.ofString(jsonBody));
        if (jsonBody != null && !List.of(headers).contains("Content-Type")) {
            request.header("Content-Type", "application/json");
        }
        if (headers.length > 0) {
            request.headers(headers);
        }
        try {
            HttpResponse<String> response = CLIENT.send(request.build(), BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    protected static String[] student(String id) {
        return user(id, "STUDENT");
    }

    protected static String[] professor(String id) {
        return user(id, "PROFESSOR");
    }

    protected static String[] staff() {
        return user("staff1", "STAFF");
    }

    protected static String[] user(String id, String role) {
        return new String[] {"X-User-Id", id, "X-User-Role", role};
    }

    protected static ClassTime time(DayOfWeek day, String start, String end) {
        return new ClassTime(day, LocalTime.parse(start), LocalTime.parse(end));
    }

    /** 모든 요청이 준비된 뒤 한꺼번에 보낸다. */
    protected static List<Response> sendTogether(List<Callable<Response>> requests) throws Exception {
        CountDownLatch ready = new CountDownLatch(requests.size());
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(requests.size())) {
            List<Future<Response>> futures = new ArrayList<>();
            for (Callable<Response> request : requests) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return request.call();
                }));
            }
            ready.await();
            start.countDown();
            List<Response> responses = new ArrayList<>();
            for (Future<Response> future : futures) {
                responses.add(future.get(60, TimeUnit.SECONDS));
            }
            return responses;
        }
    }
}
