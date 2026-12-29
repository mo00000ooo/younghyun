# AI 에이전트 지침

대학교 수강신청 REST API 서버. 화면은 만들지 않는다.

## 반드시 지킬 규칙

- 어떤 동시 요청에서도 강좌 정원을 초과하지 않는다.
- 학생당 신청 학점은 최대 18학점이다. 같은 학생의 동시 요청에서도 지켜야 한다.
- 한 학생이 시간이 겹치는 강좌를 함께 신청할 수 없다.
- 초기 데이터는 실행 시 코드로 생성한다. SQL, CSV 파일이나 완성된 레코드 목록을 넣지 않는다.
- `GET /health`는 초기 데이터가 준비된 뒤에만 200을 반환한다. 서버 시작 후 1분 이내여야 한다.

## 동시성 코드를 고칠 때

- 신청은 학생 행 잠금, 규칙 검사, 내역과 이력 저장, 현재 인원 증가 순서로 처리한다. 이유는 `docs/REQUIREMENTS.md` 4장에 있다.
- 현재 인원은 `CourseRepository`의 `takeSeat`, `releaseSeat`로만 바꾼다. 엔티티에서 읽고 고치면 정원을 초과한다.
- 신청 규칙은 `EnrollmentRule` 구현체로 추가한다.
- `CourseCatalog`에는 바뀌지 않는 강좌 정보만 둔다. 현재 인원은 넣지 않는다. 강좌를 바꾸는 기능을 만들면 `refresh()`를 호출한다.
- 고친 뒤 `EnrollmentConcurrencyTest`를 통과시키고, 잠금을 뺐을 때 실패하는지도 확인한다.

## 작업 방식

- 우선순위: 실행 가능한 상태 > 핵심 기능 > 추가 고려사항(문서로 기록)
- 요구사항에 없는 정책을 정하면 `docs/REQUIREMENTS.md`에 근거와 함께 기록한다.
- API를 바꾸면 `docs/API.md`도 같은 커밋에서 고친다.
- 커밋은 의미 있는 단위로 나눈다.
- `prompts/prompt-log.md`는 훅이 자동으로 기록한다. 원문을 고치거나 지우지 않는다.
- 단계가 끝나면 `prompts/README.md`에 요약을 추가하되, "내 판단"은 사용자가 직접 쓰도록 비워 둔다.
- 공개 레포이므로 비밀번호, API 키, 개인정보를 커밋하지 않는다.

## 명령어

- 빌드와 전체 테스트: `./gradlew build`
- 실행: `./gradlew bootRun` (포트 8080)
- 테스트만: `./gradlew test`

## 기술 스택

- Java 21, Spring Boot 4.2.1, Gradle Wrapper, H2 인메모리, Spring Data JPA
- 기본 패키지: `com.university.enrollment`, 하위는 기능별로 나눈다 (예: `health`)
- 초기 데이터 생성은 `ApplicationRunner`에서 동기로 실행한다. `/health`는 모든 Runner가 끝나야 200이 되므로, 비동기로 바꾸면 이 보장이 깨진다.
