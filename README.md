# 대학교 수강신청 시스템

정원이 1명 남은 강좌에 100명이 동시에 신청해도 정확히 1명만 성공하는 것을 목표로 하는 수강신청 REST API 서버입니다.

> 현재 상태: 조회, 수강신청, 수강취소, 시간표 기능 구현됨. [부하 테스트](loadtest/README.md)로 병목을 확인하고 강좌 목록 조회를 개선함

## 요구 환경

- JDK 21 이상 (`java -version`으로 확인)
- 처음 빌드할 때 인터넷 연결 (Gradle과 라이브러리를 내려받음)

Gradle과 데이터베이스는 따로 설치하지 않아도 됩니다. Gradle Wrapper와 H2 인메모리 DB를 사용합니다.

| 항목 | 사용 기술 |
|---|---|
| 언어 | Java 21 |
| 프레임워크 | Spring Boot 4.2.1 |
| 빌드 도구 | Gradle (Wrapper 포함) |
| 데이터베이스 | H2 인메모리 (서버를 끄면 데이터가 사라짐) |

## 빌드

```bash
./gradlew build
```

Windows에서는 `./gradlew` 대신 `gradlew.bat`을 사용합니다.

## 실행

```bash
./gradlew bootRun
```

또는 빌드한 뒤 JAR로 실행합니다.

```bash
java -jar build/libs/course-enrollment-0.0.1-SNAPSHOT.jar
```

서버 주소는 `http://localhost:8080`입니다. 다른 포트를 쓰려면 환경 변수를 지정합니다.

```bash
SERVER_PORT=8081 ./gradlew bootRun
```

서버가 준비됐는지 확인합니다.

```bash
curl -i http://localhost:8080/health
```

준비가 끝나면 `200 OK`와 `{"status":"UP"}`을 반환합니다. 이때 학과 15개, 교수 150명, 강좌 540개, 학생 10,200명의 초기 데이터가 준비되어 있습니다.

## 사용해 보기

로그인 대신 요청 헤더로 사용자를 알립니다. 역할은 `STUDENT`, `PROFESSOR`, `STAFF`입니다.

```bash
curl 'http://localhost:8080/courses?size=5'
```

```bash
curl 'http://localhost:8080/students?size=5' -H 'X-User-Id: staff1' -H 'X-User-Role: STAFF'
```

```bash
curl -X POST http://localhost:8080/enrollments -H 'X-User-Id: 20240001' -H 'X-User-Role: STUDENT' -H 'Content-Type: application/json' -d '{"courseId": 1}'
```

강좌 1번은 자리가 1개 남은 상태로 시작하므로 마지막 한 자리 경쟁을 바로 시험할 수 있습니다. 전체 API는 [API 명세](docs/API.md)에 있습니다.

## 테스트

```bash
./gradlew test
```

동시성 테스트만 실행하려면 다음 명령을 씁니다.

```bash
./gradlew test --tests '*EnrollmentConcurrencyTest'
```

## 문서

- [요구사항 분석 및 설계 결정](docs/REQUIREMENTS.md)
- [API 명세](docs/API.md)
- [프롬프트 이력](prompts/README.md)
