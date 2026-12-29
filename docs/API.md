# API 명세

- 주소: `http://localhost:8080`
- 요청과 응답 본문은 JSON(UTF-8)이다.
- 서버를 켠 뒤 `GET /health`가 200을 반환하면 모든 API를 호출할 수 있다.

## 한눈에 보기

| 메서드와 주소 | 기능 | 호출할 수 있는 역할 |
|---|---|---|
| [`GET /health`](#get-health) | 준비 상태 확인 | 누구나 |
| [`GET /departments`](#get-departments) | 학과 목록 | 누구나 |
| [`GET /professors`](#get-professors) | 교수 목록 | 누구나 |
| [`GET /courses`](#get-courses) | 강좌 목록 | 누구나 |
| [`GET /students`](#get-students) | 학생 목록 | 직원, 교수(담당 강좌만) |
| [`POST /enrollments`](#post-enrollments) | 수강신청 | 학생 |
| [`DELETE /enrollments/{courseId}`](#delete-enrollmentscourseid) | 수강취소 | 학생 |
| [`GET /timetable`](#get-timetable) | 내 시간표 | 학생 |
| [`GET /students/{studentId}/timetable`](#get-studentsstudentidtimetable) | 특정 학생의 시간표 | 직원 |

## 빠르게 시험하기

```bash
# 1. 학생의 학번을 찾는다
curl 'http://localhost:8080/students?size=5' -H 'X-User-Id: staff1' -H 'X-User-Role: STAFF'

# 2. 강좌의 ID를 찾는다
curl 'http://localhost:8080/courses?size=5'

# 3. 1번의 학번으로 2번의 강좌를 신청한다
curl -X POST 'http://localhost:8080/enrollments' \
  -H 'X-User-Id: 20240001' -H 'X-User-Role: STUDENT' \
  -H 'Content-Type: application/json' -d '{"courseId": 1}'

# 4. 시간표를 확인한다
curl 'http://localhost:8080/timetable' -H 'X-User-Id: 20240001' -H 'X-User-Role: STUDENT'
```

## 공통

### 사용자 정보

"누구나"가 아닌 API에는 두 헤더가 모두 필요하다.

| 헤더 | 값 |
|---|---|
| `X-User-Id` | 학생은 학번, 교수는 교번, 직원은 직원 번호. 직원 번호는 등록 여부를 확인하지 않으므로 아무 값이나 쓸 수 있다 |
| `X-User-Role` | `STUDENT`, `PROFESSOR`, `STAFF` 중 하나 (대문자) |

- 헤더가 없거나 비어 있거나 역할이 위의 값이 아니면 `401 UNAUTHENTICATED`
- 역할에 권한이 없으면 `403 FORBIDDEN`
- "누구나"인 API는 헤더를 확인하지 않는다.

### 페이지

학생, 강좌, 교수 목록은 페이지로 나눈다.

| 쿼리 파라미터 | 기본값 | 범위 |
|---|---|---|
| `page` | 0 | 0부터 1,000,000까지. 0이 첫 페이지 |
| `size` | 20 | 1부터 100까지 |

범위를 벗어나면 `400 INVALID_REQUEST`를 반환한다. 마지막 페이지를 넘으면 `content`가 빈 배열이다.

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 540,
  "totalPages": 27
}
```

아래에서 "목록 항목"은 `content` 배열의 항목을 뜻한다.

### 검색과 필터

- `keyword`는 일부만 일치해도 찾고 영문 대소문자를 구분하지 않는다. 앞뒤 공백은 무시하며, 비어 있으면 검색하지 않은 것과 같다.
- 여러 조건을 함께 쓰면 모두 만족하는 결과만 반환한다.
- 필터에 없는 ID를 넣으면 404, 조건에 맞는 결과가 없으면 200과 빈 목록을 반환한다.

### 에러 응답

모든 에러는 같은 형식이다. 단, `Accept` 헤더로 JSON이 아닌 형식을 요구하면 본문 없이 406을 반환한다. 프로그램에서는 `message`가 아니라 `code`로 구분한다.

```json
{
  "code": "COURSE_FULL",
  "message": "정원이 모두 찼습니다."
}
```

| 상태 코드 | code | message |
|---|---|---|
| 400 | `INVALID_REQUEST` | 요청 값이 올바르지 않습니다. |
| 401 | `UNAUTHENTICATED` | 사용자 정보가 없거나 올바르지 않습니다. |
| 403 | `FORBIDDEN` | 이 기능을 사용할 권한이 없습니다. |
| 404 | `STUDENT_NOT_FOUND` | 등록되지 않은 학번입니다. |
| 404 | `COURSE_NOT_FOUND` | 존재하지 않는 강좌입니다. |
| 404 | `PROFESSOR_NOT_FOUND` | 존재하지 않는 교수입니다. |
| 404 | `DEPARTMENT_NOT_FOUND` | 존재하지 않는 학과입니다. |
| 404 | `ENROLLMENT_NOT_FOUND` | 신청하지 않은 강좌입니다. |
| 404 | `ENDPOINT_NOT_FOUND` | 존재하지 않는 주소입니다. |
| 405 | `METHOD_NOT_ALLOWED` | 지원하지 않는 메서드입니다. |
| 409 | `ALREADY_ENROLLED` | 이미 신청한 강좌입니다. |
| 409 | `CREDIT_LIMIT_EXCEEDED` | 최대 18학점까지 신청할 수 있습니다. |
| 409 | `TIME_CONFLICT` | 이미 신청한 강좌와 시간이 겹칩니다. |
| 409 | `COURSE_FULL` | 정원이 모두 찼습니다. |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Content-Type은 application/json이어야 합니다. |
| 500 | `INTERNAL_ERROR` | 서버에서 오류가 발생했습니다. |

400, 401, 403, 404, 405, 415는 같은 요청을 다시 보내도 결과가 같다.

## 엔드포인트

### GET /health

서버가 요청을 받을 준비가 됐는지 확인한다. 요청 파라미터는 없다.

| 상태 코드 | 상황 | 응답 본문 |
|---|---|---|
| `200 OK` | 초기 데이터까지 준비되어 API를 호출할 수 있음 | `{"status":"UP"}` |
| `503 Service Unavailable` | 서버는 떴지만 초기 데이터를 만드는 중 | `{"status":"STARTING"}` |

웹 서버가 열리기 전에는 연결 자체가 거부될 수 있다.

### GET /departments

모든 학과를 ID 순으로 반환한다. 페이지로 나누지 않으며 응답은 배열이다.

`200 OK`

```json
[
  { "id": 1, "name": "컴퓨터공학과" }
]
```

### GET /professors

교수를 교번 순으로 반환한다.

| 쿼리 파라미터 | 필수 | 설명 |
|---|---|---|
| `keyword` | 아니요 | 이름 |
| `departmentId` | 아니요 | 학과 ID |
| `page`, `size` | 아니요 | [페이지](#페이지) |

`200 OK` 목록 항목

```json
{
  "id": "101001",
  "name": "이서연",
  "departmentId": 1,
  "departmentName": "컴퓨터공학과"
}
```

`id`는 교번이다. 강좌 목록의 `professorId`와 교수의 `X-User-Id`에 쓴다.

| 에러 | 상황 |
|---|---|
| 400 `INVALID_REQUEST` | `departmentId`가 숫자가 아님, 페이지 범위를 벗어남 |
| 404 `DEPARTMENT_NOT_FOUND` | 없는 학과 |

### GET /courses

이번 학기 강좌를 ID 순으로 반환한다.

| 쿼리 파라미터 | 필수 | 설명 |
|---|---|---|
| `keyword` | 아니요 | 강좌명, 강좌 코드, 교수명 중 하나라도 일치 |
| `departmentId` | 아니요 | 학과 ID |
| `professorId` | 아니요 | 교번 |
| `page`, `size` | 아니요 | [페이지](#페이지) |

`200 OK` 목록 항목

```json
{
  "id": 1,
  "code": "CSE101",
  "section": "01",
  "name": "자료구조",
  "credits": 3,
  "capacity": 30,
  "enrolled": 29,
  "schedule": "월 09:00-10:30, 수 09:00-10:30",
  "departmentId": 1,
  "departmentName": "컴퓨터공학과",
  "professorId": "101001",
  "professorName": "이서연"
}
```

| 필드 | 설명 |
|---|---|
| `section` | 분반. 같은 과목은 `code`와 `name`이 같고 분반이 다르다 |
| `credits` | 1~3 |
| `enrolled` | 조회한 순간의 신청 인원. **신청할 때 자리가 있는지 다시 확인하므로, 남은 자리가 보여도 신청이 거절될 수 있다** |
| `schedule` | `요일 시작-종료`. 여러 번이면 `, `로 잇는다. 요일은 월, 화, 수, 목, 금이고 시각은 24시간제다 |

| 에러 | 상황 |
|---|---|
| 400 `INVALID_REQUEST` | `departmentId`가 숫자가 아님, 페이지 범위를 벗어남 |
| 404 `DEPARTMENT_NOT_FOUND` | 없는 학과 |
| 404 `PROFESSOR_NOT_FOUND` | 없는 교수 |

### GET /students

학생을 학번 순으로 반환한다. 직원은 모든 학생을, 교수는 담당 강좌의 수강생만 조회할 수 있다.

| 쿼리 파라미터 | 필수 | 설명 |
|---|---|---|
| `keyword` | 아니요 | 학번 또는 이름 |
| `courseId` | 교수는 필수 | 이 강좌를 신청한 학생만 |
| `page`, `size` | 아니요 | [페이지](#페이지) |

`200 OK` 목록 항목

```json
{
  "id": "20240001",
  "name": "김민준",
  "departmentId": 1,
  "departmentName": "컴퓨터공학과",
  "grade": 4,
  "enrolledCredits": 15
}
```

`id`는 학번이다. `enrolledCredits`는 현재 신청한 학점의 합이며 **직원에게만 반환한다.** 교수의 응답에는 이 필드가 없다.

| 에러 | 상황 |
|---|---|
| 400 `INVALID_REQUEST` | `courseId`가 숫자가 아님, 페이지 범위를 벗어남 |
| 401 `UNAUTHENTICATED` | 사용자 정보 없음 |
| 403 `FORBIDDEN` | 학생이 호출함. 교수가 `courseId` 없이 호출하거나 담당이 아닌 강좌를 지정함 |
| 404 `COURSE_NOT_FOUND` | 없는 강좌 |

### POST /enrollments

요청한 학생이 강좌를 신청한다. 신청할 학생은 `X-User-Id`로 정해지며 본문에 넣지 않는다.

```json
{ "courseId": 1 }
```

| 필드 | 형식 | 필수 |
|---|---|---|
| `courseId` | 숫자 | 예 |

`201 Created`

```json
{
  "studentId": "20240001",
  "courseId": 1,
  "courseName": "자료구조",
  "credits": 3,
  "schedule": "월 09:00-10:30, 수 09:00-10:30",
  "totalCredits": 18,
  "remainingCredits": 0
}
```

`totalCredits`는 이번 신청을 포함한 총 학점, `remainingCredits`는 18학점까지 남은 학점이다.

| 에러 | 상황 |
|---|---|
| 400 `INVALID_REQUEST` | 본문이 없거나 JSON이 아님, `courseId`가 없거나 숫자가 아님 |
| 401 `UNAUTHENTICATED` | 사용자 정보 없음 |
| 403 `FORBIDDEN` | 교수나 직원이 호출함 |
| 404 `STUDENT_NOT_FOUND` | 등록되지 않은 학번 |
| 404 `COURSE_NOT_FOUND` | 없는 강좌 |
| 409 `ALREADY_ENROLLED` | 이미 신청한 강좌 |
| 409 `CREDIT_LIMIT_EXCEEDED` | 신청하면 18학점을 넘음. 정확히 18학점은 가능 |
| 409 `TIME_CONFLICT` | 이미 신청한 강좌와 시간이 겹침. 앞 강의가 끝나는 시각에 시작하는 것은 가능 |
| 409 `COURSE_FULL` | 남은 자리가 없음 |

- 여러 이유에 해당하면 **401, 403, 400 다음에 표의 404와 409 순서대로** 가장 먼저 걸린 하나를 반환한다.
- 거절되면 신청 내역과 현재 인원은 바뀌지 않는다.
- 정원이 1명 남은 강좌에 100명이 동시에 신청하면 1명은 201, 99명은 409 `COURSE_FULL`을 받는다.
- 응답을 받지 못했다면 다시 신청해도 된다. 이미 신청됐다면 409 `ALREADY_ENROLLED`를 받으며 두 번 신청되지 않는다.

### DELETE /enrollments/{courseId}

요청한 학생이 신청한 강좌를 취소한다. 주소의 ID는 강좌 ID다.

`204 No Content`, 본문 없음

| 에러 | 상황 |
|---|---|
| 400 `INVALID_REQUEST` | `courseId`가 숫자가 아님 |
| 401 `UNAUTHENTICATED` | 사용자 정보 없음 |
| 403 `FORBIDDEN` | 교수나 직원이 호출함 |
| 404 `STUDENT_NOT_FOUND` | 등록되지 않은 학번 |
| 404 `COURSE_NOT_FOUND` | 없는 강좌 |
| 404 `ENROLLMENT_NOT_FOUND` | 신청하지 않았거나 이미 취소한 강좌 |

- 같은 취소를 여러 번 보내면 한 번만 204이고 나머지는 404 `ENROLLMENT_NOT_FOUND`다. 현재 인원은 1만 줄어든다.
- 취소한 강좌는 자리가 있으면 다시 신청할 수 있다.
- 강좌를 바꾸려면 취소 응답을 받은 뒤 새 강좌를 신청한다. 두 요청을 동시에 보내면 신청이 거절될 수 있다.

### GET /timetable

요청한 학생의 이번 학기 시간표를 반환한다. 요청 파라미터는 없다.

`200 OK`

```json
{
  "semester": "2027-1",
  "studentId": "20240001",
  "studentName": "김민준",
  "totalCredits": 3,
  "remainingCredits": 15,
  "courses": [
    {
      "id": 1,
      "code": "CSE101",
      "section": "01",
      "name": "자료구조",
      "credits": 3,
      "schedule": "월 09:00-10:30, 수 09:00-10:30",
      "professorId": "101001",
      "professorName": "이서연"
    }
  ]
}
```

- `courses`는 강좌 ID 순이다. 일주일에 두 번 있는 강좌도 한 번만 나온다.
- 신청한 강좌가 없으면 `courses`는 빈 배열, `totalCredits`는 0, `remainingCredits`는 18이다.

| 에러 | 상황 |
|---|---|
| 401 `UNAUTHENTICATED` | 사용자 정보 없음 |
| 403 `FORBIDDEN` | 교수나 직원이 호출함 |
| 404 `STUDENT_NOT_FOUND` | 등록되지 않은 학번 |

### GET /students/{studentId}/timetable

직원이 학번으로 지정한 학생의 시간표를 조회한다. 응답은 [`GET /timetable`](#get-timetable)과 같다.

| 에러 | 상황 |
|---|---|
| 401 `UNAUTHENTICATED` | 사용자 정보 없음 |
| 403 `FORBIDDEN` | 학생이나 교수가 호출함. 학생은 본인의 학번이어도 `GET /timetable`을 써야 한다 |
| 404 `STUDENT_NOT_FOUND` | 등록되지 않은 학번 |
