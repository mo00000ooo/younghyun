import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import javax.management.MBeanServerConnection;
import javax.management.ObjectName;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;

/**
 * 동시 사용자 수를 늘려 가며 서버가 어디서 막히는지 찾는다. 실행 방법은 loadtest/README.md에 있다.
 * 가상 사용자는 응답을 받으면 쉬지 않고 바로 다음 요청을 보낸다.
 */
public class LoadTest {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10)).build();
    private static final int HOT_COURSE = 1;

    private static String baseUrl;
    private static MBeanServerConnection jmx;
    private static List<String> students;

    public static void main(String[] args) throws Exception {
        baseUrl = args.length > 0 ? args[0] : "http://localhost:8080";
        int jmxPort = args.length > 1 ? Integer.parseInt(args[1]) : 9010;
        int seconds = args.length > 2 ? Integer.parseInt(args[2]) : 5;
        jmx = JMXConnectorFactory.connect(new JMXServiceURL(
                "service:jmx:rmi:///jndi/rmi://127.0.0.1:" + jmxPort + "/jmxrmi")).getMBeanServerConnection();
        students = loadStudents();
        if (args.length > 3 && args[3].startsWith("open:")) {
            openRegistration(Integer.parseInt(args[3].substring(5)));
            System.exit(0);
        }

        int[] users = args.length > 3
                ? Arrays.stream(args[3].split(",")).mapToInt(Integer::parseInt).toArray() : new int[] {50, 200, 1000};

        Map<String, Supplier<HttpRequest>> scenarios = new LinkedHashMap<>();
        scenarios.put("조회만", LoadTest::listCourses);
        scenarios.put("신청(흩어짐)", () -> enroll(1 + random(540)));
        scenarios.put("신청(한 강좌)", () -> enroll(HOT_COURSE));
        scenarios.put("혼합(조회80:신청20)", () -> random(100) < 80 ? listCourses() : enroll(1 + random(540)));

        for (Supplier<HttpRequest> scenario : scenarios.values()) {
            run(scenario, 50, 2);
        }
        System.out.println("| 시나리오 | 동시 사용자 | 초당 처리 | p50 ms | p95 ms | p99 ms | 최대 ms | 상태 코드 | 연결 사용 | 연결 대기(최대) | 서버 CPU |");
        System.out.println("|---|---|---|---|---|---|---|---|---|---|---|");
        for (var scenario : scenarios.entrySet()) {
            for (int count : users) {
                System.out.printf("| %s | %d | %s |%n", scenario.getKey(), count, run(scenario.getValue(), count, seconds));
            }
        }
        System.exit(0);
    }

    private static String run(Supplier<HttpRequest> scenario, int users, int seconds) throws Exception {
        ConcurrentLinkedQueue<Long> latencies = new ConcurrentLinkedQueue<>();
        ConcurrentHashMap<String, LongAdder> results = new ConcurrentHashMap<>();
        long startedAt = System.nanoTime();
        long endsAt = startedAt + seconds * 1_000_000_000L;
        Thread[] sampler = new Thread[1];
        List<double[]> samples = new ArrayList<>();
        sampler[0] = Thread.ofPlatform().daemon().start(() -> sample(samples, new long[] {endsAt}));
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < users; i++) {
                executor.submit(() -> {
                    while (System.nanoTime() < endsAt) {
                        long sentAt = System.nanoTime();
                        String result;
                        try {
                            result = String.valueOf(CLIENT.send(scenario.get(), BodyHandlers.discarding()).statusCode());
                        } catch (Exception e) {
                            result = e.getClass().getSimpleName();
                        }
                        latencies.add(System.nanoTime() - sentAt);
                        results.computeIfAbsent(result, key -> new LongAdder()).increment();
                    }
                });
            }
        }
        double elapsed = (System.nanoTime() - startedAt) / 1e9;
        sampler[0].join();
        long[] sorted = latencies.stream().mapToLong(Long::longValue).sorted().toArray();
        return "%.0f | %.1f | %.1f | %.1f | %.1f | %s | %.1f | %.0f | %.0f%%".formatted(
                sorted.length / elapsed, at(sorted, 0.5), at(sorted, 0.95), at(sorted, 0.99), at(sorted, 1),
                new TreeMap<>(results),
                samples.stream().mapToDouble(s -> s[0]).average().orElse(-1),
                samples.stream().mapToDouble(s -> s[1]).max().orElse(-1),
                samples.stream().mapToDouble(s -> s[2]).average().orElse(-1) * 100);
    }

    /**
     * 신청이 열리는 순간을 재현한다. 서로 다른 학생이 한꺼번에 들어와 각자 강좌 목록 8번과 신청 2번을 보낸다.
     * 자리가 남아 있어야 하므로 서버를 새로 켠 뒤 한 번만 실행한다.
     */
    private static void openRegistration(int users) throws Exception {
        run(LoadTest::listCourses, 50, 3);
        Collections.shuffle(students);
        Map<String, ConcurrentLinkedQueue<Long>> latencies = new ConcurrentHashMap<>();
        ConcurrentHashMap<String, LongAdder> results = new ConcurrentHashMap<>();
        List<double[]> samples = new ArrayList<>();
        long[] endsAt = {Long.MAX_VALUE};
        long startedAt = System.nanoTime();
        Thread sampler = Thread.ofPlatform().daemon().start(() -> sample(samples, endsAt));
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < users; i++) {
                String student = students.get(i);
                executor.submit(() -> {
                    for (int step = 0; step < 10; step++) {
                        boolean enrolling = step % 5 == 4;
                        String type = enrolling ? "신청" : "조회";
                        long sentAt = System.nanoTime();
                        String result;
                        try {
                            HttpRequest request = enrolling ? enroll(student, 1 + random(540)) : listCourses();
                            result = String.valueOf(CLIENT.send(request, BodyHandlers.discarding()).statusCode());
                        } catch (Exception e) {
                            result = e.getClass().getSimpleName();
                        }
                        latencies.computeIfAbsent(type, key -> new ConcurrentLinkedQueue<>()).add(System.nanoTime() - sentAt);
                        results.computeIfAbsent(type + " " + result, key -> new LongAdder()).increment();
                    }
                });
            }
        }
        double elapsed = (System.nanoTime() - startedAt) / 1e9;
        endsAt[0] = 0;
        sampler.join();
        System.out.printf("동시 %d명, 요청 %d개를 %.1f초에 처리. 초당 %.0f개%n", users, users * 10, elapsed, users * 10 / elapsed);
        latencies.forEach((type, values) -> {
            long[] sorted = values.stream().mapToLong(Long::longValue).sorted().toArray();
            System.out.printf("%s: p50 %.0fms, p95 %.0fms, 최대 %.0fms%n", type, at(sorted, 0.5), at(sorted, 0.95), at(sorted, 1));
        });
        System.out.printf("결과 %s%n연결 사용 평균 %.1f, 연결 대기 최대 %.0f, 서버 CPU 평균 %.0f%%%n", new TreeMap<>(results),
                samples.stream().mapToDouble(s -> s[0]).average().orElse(-1),
                samples.stream().mapToDouble(s -> s[1]).max().orElse(-1),
                samples.stream().mapToDouble(s -> s[2]).average().orElse(-1) * 100);
    }

    private static double at(long[] sorted, double ratio) {
        return sorted[(int) Math.min(sorted.length - 1, sorted.length * ratio)] / 1e6;
    }

    /** DB 연결을 몇 개 쓰는지, 몇 개의 요청이 연결을 기다리는지, CPU를 얼마나 쓰는지 읽는다. */
    private static void sample(List<double[]> samples, long[] endsAt) {
        try {
            ObjectName pool = jmx.queryNames(new ObjectName("com.zaxxer.hikari:type=Pool (*)"), null).iterator().next();
            ObjectName os = new ObjectName(ManagementFactory.OPERATING_SYSTEM_MXBEAN_NAME);
            while (System.nanoTime() < endsAt[0]) {
                Thread.sleep(100);
                samples.add(new double[] {
                        ((Number) jmx.getAttribute(pool, "ActiveConnections")).doubleValue(),
                        ((Number) jmx.getAttribute(pool, "ThreadsAwaitingConnection")).doubleValue(),
                        ((Number) jmx.getAttribute(os, "ProcessCpuLoad")).doubleValue()});
            }
        } catch (Exception e) {
            throw new IllegalStateException("서버 상태를 읽지 못했습니다", e);
        }
    }

    private static HttpRequest listCourses() {
        String query = random(2) == 0 ? "?page=" + random(27) : "?departmentId=" + (1 + random(15));
        return request("/courses" + query).build();
    }

    private static HttpRequest enroll(int courseId) {
        return enroll(students.get(random(students.size())), courseId);
    }

    private static HttpRequest enroll(String student, int courseId) {
        return request("/enrollments")
                .header("X-User-Id", student).header("X-User-Role", "STUDENT")
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString("{\"courseId\":" + courseId + "}")).build();
    }

    private static List<String> loadStudents() throws Exception {
        List<String> ids = new ArrayList<>();
        Pattern id = Pattern.compile("\"id\":\"(\\d+)\"");
        for (int page = 0; ; page++) {
            String body = CLIENT.send(request("/students?size=100&page=" + page)
                    .header("X-User-Id", "staff1").header("X-User-Role", "STAFF").build(), BodyHandlers.ofString()).body();
            List<String> found = id.matcher(body).results().map(match -> match.group(1)).toList();
            if (found.isEmpty()) {
                return ids;
            }
            ids.addAll(found);
        }
    }

    private static HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(60));
    }

    private static int random(int bound) {
        return ThreadLocalRandom.current().nextInt(bound);
    }
}
