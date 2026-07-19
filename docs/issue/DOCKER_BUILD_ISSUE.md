# Docker 빌드 실패 이슈

## 피드백 원문

> [서비스 컨테이너화] ❌ : 각 서비스별 Dockerfile은 작성되어 있지만, 제출본 기준 gradle-wrapper.jar가 없고 gradlew가 CRLF 형식이라 Linux 기반 Docker 빌드에서 실행 실패 가능성이 큽니다.

---

## 이슈 1: gradle-wrapper.jar 미포함

### 원인

`.gitignore`의 규칙 순서 문제로 `gradle-wrapper.jar`가 Git에 추적되지 않음.

```gitignore
# 11번줄: gradle-wrapper.jar 예외 허용
!gradle/wrapper/gradle-wrapper.jar

# 18번줄: 모든 .jar 파일 무시 (이 규칙이 위 예외를 덮어씀)
*.jar
```

`.gitignore`는 **나중에 선언된 규칙이 우선**하므로, `*.jar`가 `!gradle/wrapper/gradle-wrapper.jar`를 무효화한다.

### 영향

- `git clone` 후 `gradle/wrapper/gradle-wrapper.jar`가 존재하지 않음
- Dockerfile에서 `./gradlew build` 실행 시 Gradle Wrapper를 찾을 수 없어 빌드 실패

### 해결

`.gitignore`에서 `*.jar` 전체 무시를 제거하고, `!gradle/wrapper/gradle-wrapper.jar` 예외를 `*.jar` **아래에** 재선언.

```gitignore
*.jar
!gradle/wrapper/gradle-wrapper.jar
```

이후 `gradle-wrapper.jar`를 Git에 명시적으로 추가:

```bash
git add -f gradle/wrapper/gradle-wrapper.jar
```

---

## 이슈 2: gradlew CRLF 줄바꿈

### 원인

Windows 환경에서 작업하거나 Git의 `core.autocrlf` 설정에 따라, `gradlew` 파일이 CRLF(`\r\n`) 줄바꿈으로 변환될 수 있음.

### 영향

Linux 기반 Docker 컨테이너에서 `gradlew`를 실행하면:

```
/bin/sh\r: No such file or directory
```

셸이 shebang(`#!/bin/sh`)을 `#!/bin/sh\r`로 해석하여 실행 불가.

### 해결

프로젝트 루트에 `.gitattributes` 파일을 추가하여 `gradlew`를 항상 LF로 유지:

```gitattributes
gradlew text eol=lf
*.bat text eol=crlf
```