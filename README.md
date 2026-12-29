# 대학교 수강신청 시스템

정원이 1명 남은 강좌에 100명이 동시에 신청해도 정확히 1명만 성공하는 것을 목표로 하는 수강신청 REST API 서버입니다.

> 현재 상태: 서버 뼈대와 `GET /health`까지 구현됨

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

준비가 끝나면 `200 OK`와 `{"status":"UP"}`을 반환합니다.

## 테스트

```bash
./gradlew test
```

## 문서

- [요구사항 분석 및 설계 결정](docs/REQUIREMENTS.md)
- [API 명세](docs/API.md)
- [프롬프트 이력](prompts/README.md)
