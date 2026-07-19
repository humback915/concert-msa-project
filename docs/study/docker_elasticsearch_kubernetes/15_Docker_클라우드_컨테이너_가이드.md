# 15. Docker, 클라우드, 컨테이너 가이드

---

## 1일차. 클라우드 및 Docker 개념 학습

### 1.1 클라우드 컴퓨팅 개요

- 인터넷을 통해 가상화된 서버에 서비스를 제공하고, 사용한만큼 비용을 지불하는 방식
- 정보분석, 처리, 저장, 관리 등의 작업은 클라우드(제3의 공간)에서 수행

### 1.2 클라우드 컴퓨팅이 필요한 이유

| 이유 | 설명 |
|------|------|
| **비용절감** | 하드웨어/소프트웨어 구입, 데이터 센터 운영 비용 절감 |
| **속도향상** | 주문형 셀프서비스로 몇 번의 클릭으로 리소스 설정 가능 |
| **확장성** | 필요할 때 스토리지, 네트워크 대역폭 등 IT 자원 확장 가능 |
| **생산성** | 하드웨어 설치, 소프트웨어 패치 등 불필요 → 비즈니스에 집중 |

### 1.3 주요 클라우드 서비스 모델

| 모델 | 설명 | 예시 |
|------|------|------|
| **IaaS** (Infrastructure as a Service) | 인프라 제공 | AWS EC2, GCP Compute Engine, Azure VM |
| **PaaS** (Platform as a Service) | 플랫폼 제공 | AWS Elastic Beanstalk, Google App Engine |
| **SaaS** (Software as a Service) | 소프트웨어 제공 | Gmail, Dropbox, Slack |

### 1.4 클라우드 컴퓨팅 형태

#### Private Cloud

- 단일 조직 전용 클라우드 환경, 방화벽으로 보호
- 컴퓨팅 리소스를 다른 조직과 공유하지 않음
- 장점: 독점 환경, 맞춤형 보안, 높은 확장성, 유연성
- 사용처: 규제가 심한 산업, 정부 기관, 민감한 데이터 서비스

#### Public Cloud

- IT 서비스가 인터넷을 통해 전달되는 모델
- 대표 제공업체: AWS, Azure, GCP, Alibaba Cloud, IBM Cloud
- 무료/프리미엄/구독 기반, 소비한 리소스에 따라 요금 부과

#### Hybrid Cloud

- Private Cloud + Public Cloud를 결합한 형태
- 중요 데이터는 Private Cloud, 확장 필요 시 Public Cloud 활용
- VPN, Express Connect 등으로 연결
- 대부분의 기업이 하이브리드 형태 사용

### 1.5 클라우드 도입 사례

- **Netflix**: 7년에 걸쳐 AWS로 이전, 마이크로서비스 아키텍처 활용
- **Coupang**: 2017년 IT 인프라 전체를 AWS로 이전
- **배틀그라운드**: AWS + MS Azure 멀티 클라우드 전략 (동시접속자 200만명 대응)

### 1.6 업체별 퍼블릭 클라우드 시장

| 업체 | 특징 |
|------|------|
| **AWS** | 시장 1위, 1994년 아마존에서 시작, 가장 넓은 서비스 범위 |
| **Azure** | 2위, 하이브리드 클라우드 선도, MS 고객 할인 혜택 |
| **GCP** | 3위, 합리적 가격, 광대한 고속 네트워크, VM 실시간 마이그레이션 |

### 1.7 애플리케이션 배포 역사

```
물리 서버 시대 → 가상화(VM) 시대 → 컨테이너 시대
```

- **물리 서버**: 리소스 할당 한계, 확장 어려움
- **가상 머신(VM)**: 단일 물리 서버에서 여러 VM 실행 가능
- **컨테이너**: VM보다 가볍고, OS를 공유하여 효율적

### 1.8 Docker 개념

#### Docker란?

- 컨테이너 기술을 활용하여 애플리케이션을 실행하는 플랫폼
- 가상 머신 대비 가볍고 빠른 환경 제공

#### Docker 핵심 개념

| 개념 | 설명 |
|------|------|
| **이미지 (Image)** | 실행 가능한 애플리케이션 패키지 |
| **컨테이너 (Container)** | 실행 중인 독립된 환경 |
| **Dockerfile** | 컨테이너를 정의하는 설정 파일 |
| **Docker Hub** | 공개된 Docker 이미지를 저장하는 레지스트리 |

#### Docker Architecture

| 구성요소 | 역할 |
|----------|------|
| **Docker Client** | 사용자가 Docker와 상호작용하는 인터페이스 (CLI, REST API) |
| **Docker Daemon (dockerd)** | 컨테이너와 이미지를 관리하는 핵심 엔진 |
| **Docker Images** | 컨테이너 실행에 필요한 파일 시스템과 코드가 포함된 템플릿 (Layer 기반) |
| **Containers** | 독립적으로 실행되는 애플리케이션 인스턴스 |
| **Docker Registry** | Docker 이미지를 저장/배포하는 서비스 (Docker Hub, ECR, GCR) |
| **Storage** | Volumes, Bind Mounts, Tmpfs를 통한 데이터 지속 저장 |
| **Networking** | Bridge, Host, Overlay 등 네트워크 드라이버 |

### 1.9 실습: Docker 기본 사용

```bash
# 설치 확인
docker --version

# 첫 번째 컨테이너 실행
docker run hello-world

# Nginx 웹 서버 실행
docker run -d -p 8080:80 nginx
# 브라우저에서 http://localhost:8080 접속
```

#### Dockerfile을 이용한 커스텀 이미지 빌드

```dockerfile
FROM nginx:alpine
COPY index.html /usr/share/nginx/html/index.html
```

```bash
# 이미지 빌드 및 실행
docker build -t my-nginx .
docker run -d -p 8080:80 my-nginx

# 컨테이너 종료
docker stop my-nginx

# 이미지 삭제
docker rmi -f my-nginx:latest

# 이미지 조회
docker images
```

### 1.10 Docker Compose 개념

- 여러 개의 컨테이너를 하나의 서비스로 관리하는 도구
- YAML 파일로 컨테이너 정의 및 실행

#### Docker Compose vs Kubernetes

| 특징 | Docker Compose | Kubernetes |
|------|---------------|------------|
| 주요 목적 | 로컬/개발 단계 오케스트레이션 | 대규모 클러스터 관리 |
| 설정 방식 | docker-compose.yml | deployment.yaml, service.yaml 등 |
| 확장성 | 자동 스케일링 없음 | 자동 스케일링 지원 |
| 로드 밸런싱 | 미지원 (수동 설정) | 내장 로드 밸런서 |
| 스토리지 | 로컬 볼륨 마운트 | PV, PVC 지원 |
| 배포 방식 | 단순 컨테이너 실행 | 롤링/카나리/블루-그린 배포 |

### 1.11 실습: Docker Compose

#### 기본 예제

```yaml
# docker-compose.yml
services:
  web:
    image: nginx:alpine
    ports:
      - "8080:80"
  redis:
    image: redis:alpine
```

```bash
# 설치 확인
docker-compose --version

# 실행
docker-compose up -d

# 확인
docker ps

# 중지 및 삭제
docker-compose down
```

#### 리소스 강제 정리

```bash
# 모든 컨테이너 강제 중지 및 삭제
docker rm -f $(docker ps -aq)

# 사용하지 않는 모든 리소스 청소
docker system prune -a --volumes
```

#### Spring Boot + MySQL 실전 예제

`Dockerfile`:

```dockerfile
FROM amazoncorretto:21-alpine-jdk
WORKDIR /app
COPY build/libs/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

`docker-compose.yml`:

```yaml
version: '3.8'
services:
  app:
    build: ../..
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:mysql://db:3306/mydb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: password
    depends_on:
      - db
  db:
    image: mysql:8.0
    ports:
      - "3306:3306"
    environment:
      MYSQL_ROOT_PASSWORD: password
      MYSQL_DATABASE: mydb
    volumes:
      - mysql_data:/var/lib/mysql

volumes:
  mysql_data:
```

```bash
# 스프링 빌드
./gradlew clean build -x test

# 빌드 및 실행
docker-compose up --build -d

# 테스트
curl http://localhost:8080

# 중지 및 정리
docker-compose down -v
```

---

## 2일차. Docker 이미지 생성 및 Docker Hub 실습

### 2.1 Docker 이미지란?

- 실행 가능한 애플리케이션을 포함한 패키지
- 컨테이너는 이미지를 기반으로 실행
- 애플리케이션 코드, 라이브러리, 의존성 포함
- **Layer 기반 구조**: 동일한 레이어를 공유하여 효율적 스토리지 사용

### 2.2 Docker 이미지 주요 명령어

```bash
# 이미지 목록 확인
docker images

# 이미지 다운로드
docker pull <이미지 이름>

# 이미지 정보 확인
docker inspect <이미지 이름>

# 이미지 삭제
docker rmi <이미지 이름>
```

### 2.3 .dockerignore 활용

- Docker 빌드 시 제외할 파일/디렉토리 지정
- 필요한 이유:
  1. **빌드 속도 향상**: 불필요한 파일 제외로 Docker 컨텍스트 크기 축소
  2. **보안 강화**: `.env`, `.git`, `node_modules` 등이 이미지에 포함되지 않도록 방지
  3. **이미지 크기 최소화**: 배포 용량 절감

### 2.4 Dockerfile 작성

#### Dockerfile 주요 명령어

| 명령어 | 설명 |
|--------|------|
| `FROM` | 기본 이미지(Base Image) 지정 |
| `WORKDIR` | 작업 디렉토리 설정 |
| `COPY` | 호스트 파일을 컨테이너로 복사 |
| `RUN` | 컨테이너 내부에서 명령어 실행 |
| `CMD` | 컨테이너 시작 시 기본 실행 명령어 |
| `ENTRYPOINT` | 컨테이너 시작 시 실행할 명령어 (고정) |
| `EXPOSE` | 포트 노출 명시 |
| `ENV` | 환경변수 설정 |
| `ARG` | 빌드 시 전달할 수 있는 변수 선언 |

### 2.5 실습: Python Flask 이미지 빌드

`app.py`:

```python
from flask import Flask
app = Flask(__name__)

@app.route('/')
def hello():
    return 'Hello, Docker! This is a Python Flask application.'

@app.route('/health')
def health():
    return {'status': 'healthy'}

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
```

`Dockerfile`:

```dockerfile
# 1. 기본 이미지 선택
FROM python:3.9
# 2. 작업 디렉토리 설정
WORKDIR /app
# 3. 필요 패키지 복사 (캐싱 최적화)
COPY requirements.txt .
# 4. 패키지 설치
RUN pip install -r requirements.txt
# 5. 소스 코드 복사
COPY . .
# 6. 컨테이너 시작 시 실행 명령어
CMD ["python", "app.py"]
```

```bash
# 이미지 빌드
docker build -t my-python-app .

# 이미지 확인
docker images

# 컨테이너 실행
docker run -d -p 5001:5000 my-python-app
```

### 2.6 Docker 이미지 최적화

#### 불필요한 레이어 최소화

이미지는 `RUN`, `COPY`, `ADD` 명령어마다 새로운 레이어가 추가된다.

나쁜 예시 (3개 레이어 생성, apt 캐시 중간 레이어에 남음):

```dockerfile
FROM ubuntu:22.04
RUN apt-get update
RUN apt-get install -y curl
RUN rm -rf /var/lib/apt/lists/*
```

좋은 예시 (1개 레이어만 생성):

```dockerfile
FROM ubuntu:22.04
RUN apt-get update && \
    apt-get install -y curl && \
    rm -rf /var/lib/apt/lists/*
```

#### 레이어 캐싱 (Layer Caching)

- 명령어 내용이 이전 빌드와 동일하면 기존 레이어 재사용
- 자주 변경되지 않는 내용은 **앞부분**, 자주 변경되는 내용은 **뒷부분**에 배치
- `COPY . .`은 소스 코드가 자주 바뀌므로 보통 뒷부분에 위치

### 2.7 실습: Spring Boot Multi-Stage Build

Multi-Stage Build: 빌드 단계와 실행 단계를 분리하여 최종 이미지 크기 최소화.

```dockerfile
# 1단계: 빌드 환경
FROM gradle:8.5-jdk21 AS builder
WORKDIR /app

# 캐시 최적화: Gradle 관련 파일 먼저 복사
COPY build.gradle settings.gradle gradlew ./
COPY gradle ./gradle
RUN chmod +x gradlew

# 의존성 캐시 다운로드 (소스코드 없이 의존성만 미리)
RUN ./gradlew dependencies --no-daemon

# 전체 소스 복사 후 빌드
COPY . .
RUN chmod +x gradlew
RUN ./gradlew clean bootJar -x test --no-daemon

# 2단계: 실행 환경 (초경량 이미지)
FROM amazoncorretto:21-alpine
WORKDIR /app

ARG PROFILE=dev
ENV SPRING_PROFILES_ACTIVE=${PROFILE}

# 빌드 결과물만 복사
COPY --from=builder /app/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -jar -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE} app.jar"]
```

```bash
# dev 프로필로 빌드 및 실행
docker build --build-arg PROFILE=dev -t spring-docker:dev .
docker run --name spring-docker-dev -e SPRING_PROFILES_ACTIVE=dev -p 8000:8080 -d spring-docker:dev

# prod 프로필로 빌드 및 실행
docker build --build-arg PROFILE=prod -t spring-docker:prod .
docker run --name spring-docker-prod -e SPRING_PROFILES_ACTIVE=prod -p 8000:8080 -d spring-docker:prod

# 테스트
curl http://localhost:8000
```

### 2.8 Docker 이미지 Versioning

#### 시멘틱 버저닝 (Semantic Versioning)

형식: `MAJOR.MINOR.PATCH`

| 버전 요소 | 의미 | 예시 |
|-----------|------|------|
| **MAJOR** (주 버전) | 호환성이 깨지는 큰 변경 | 1.5.2 → 2.0.0 |
| **MINOR** (부 버전) | 하위 호환 유지하면서 새 기능 추가 | 1.9.2 → 1.10.0 |
| **PATCH** (패치 버전) | 하위 호환되는 버그 수정 | 1.5.2 → 1.5.3 |

```bash
# 시멘틱 버저닝 적용
docker build --build-arg PROFILE=dev -t spring-docker:1.0.0 .
docker build --build-arg PROFILE=dev -t spring-docker:1.0.1 .
```

- `latest` 태그만 사용하지 말고 명확한 버전을 지정하는 것이 좋다
- 배포 관리가 쉬워지고, 특정 버전으로 롤백이 용이

---

## 3일차. Docker 네트워크 및 데이터 관리

### 3.1 Docker 네트워크란?

- Docker 컨테이너 간 통신을 관리하는 기능
- 컨테이너는 기본적으로 격리된 환경에서 실행되며, 네트워크를 통해 통신

### 3.2 Docker 네트워크 종류

| 드라이버 | 설명 | 주요 특징 | 사용 예시 |
|----------|------|----------|----------|
| **bridge** | 기본 네트워크 | 컨테이너 간 통신, DNS 지원 | 단일 호스트 내 통신 |
| **host** | 호스트 네트워크 사용 | 포트 매핑 불필요, 성능 최적화 | 성능 중요 앱 |
| **none** | 네트워크 없음 | 보안성 높음, 외부 연결 불가 | 보안 중요 컨테이너 |
| **overlay** | 여러 호스트 연결 | Swarm 모드 필요, 자동 DNS | 멀티 호스트 서비스 |
| **macvlan** | 물리 네트워크 인터페이스 | 개별 MAC 주소 할당 | 네트워크 장비 직접 통신 |

### 3.3 실습: 기본 Bridge 네트워크 통신

```bash
# 현재 네트워크 확인
docker network ls

# 기본 bridge 네트워크로 컨테이너 생성
docker run -d --name svc1 --network bridge busybox sleep infinity
docker run -d --name svc2 --network bridge busybox sleep infinity

# 이름으로 ping → 실패
docker exec -it svc1 ping svc2
# 결과: ping: bad address 'svc2'
```

기본 bridge 네트워크에서 컨테이너 이름 기반 DNS 해석이 지원되지 않는다. IP 주소를 직접 사용해야 한다.

```bash
# IP 주소 확인
docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' svc2

# IP로 ping → 성공
docker exec -it svc1 ping 172.17.0.3
```

### 3.4 실습: 커스텀 Bridge 네트워크

커스텀 네트워크에서는 컨테이너 이름으로 직접 통신 가능.

```bash
# 커스텀 네트워크 생성
docker network create my-network

# 커스텀 네트워크에 컨테이너 연결
docker run -d --name svc3 --network=my-network busybox sleep infinity
docker run -d --name svc4 --network=my-network busybox sleep infinity

# 이름으로 ping → 성공
docker exec -it svc3 ping svc4
# PING svc4 (172.21.0.3): 56 data bytes
# 64 bytes from 172.21.0.3: seq=0 ttl=64 time=0.300 ms
```

### 3.5 Host 네트워크

```bash
docker run -d --network host nginx
```

- 컨테이너가 호스트의 네트워크 인터페이스를 그대로 사용
- 포트 매핑(`-p`) 불필요
- **Linux에서만 정상 동작** (macOS/Windows에서는 Docker가 VM 안에서 실행되므로 접근 불가)

| 장점 | 단점 |
|------|------|
| NAT 없이 성능 향상 | 컨테이너 간 격리 부족 (보안 위험) |
| 포트 매핑 불필요 | 포트 충돌 발생 가능 |
| 통신 속도 향상 | 멀티 호스트 환경에서 사용 불가 |

### 3.6 None 네트워크

```bash
# 외부 네트워크 완전 차단
docker run -it --network none --name no-net-container alpine:latest sh

# 컨테이너 내부에서 네트워크 확인 → 실패
ping google.com
```

### 3.7 Overlay 네트워크

- Docker Swarm 클러스터 내 여러 노드 간 컨테이너 통신
- 내부적으로 VXLAN 기술 사용
- 분산 애플리케이션 네트워킹 단순화

### 3.8 Macvlan 네트워크

- 각 컨테이너에 고유한 MAC 주소 할당
- 물리 네트워크에 직접 연결된 것처럼 동작
- 레거시 애플리케이션 컨테이너화에 유용

### 3.9 Docker 데이터 관리

컨테이너 내부 데이터는 컨테이너 삭제 시 사라진다. 데이터 지속성을 위한 방법:

| 스토리지 유형 | 설명 | 데이터 지속성 | 성능 | 사용 사례 |
|-------------|------|-------------|------|----------|
| **Container Storage** | 컨테이너 내부 저장 | 컨테이너와 동일 | 디스크 속도 | 테스트, 임시 데이터 |
| **Bind Mounts** | 호스트 디렉토리 마운트 | 호스트에 의존 | 호스트 파일시스템 속도 | 개발 환경, 설정 파일 |
| **Volumes** | Docker 관리 저장소 | 컨테이너와 독립 | 높은 I/O 성능 | 프로덕션 DB, 데이터 |
| **Tmpfs Mount** | 메모리 기반 스토리지 | 컨테이너 종료 시 유실 | 매우 높음 (RAM) | 민감 정보, 임시 캐시 |

- **프로덕션 환경에서는 Volumes 사용이 일반적** (데이터 지속성, 안정성, 오케스트레이션 도구 통합)

### 3.10 실습: Docker Volume

```bash
# 볼륨 생성
docker volume create my_volume
docker volume ls | grep my_volume

# 볼륨을 마운트한 컨테이너 실행
docker run -d --name vol_test -v my_volume:/data busybox tail -f /dev/null

# 볼륨 상세 정보
docker inspect my_volume

# 데이터 작성
docker exec -it vol_test sh -c "echo 'Hello Volume' > /data/test.txt"

# 컨테이너 삭제 후 재실행 → 데이터 유지 확인
docker rm -f vol_test
docker run -d --name vol_test -v my_volume:/data busybox tail -f /dev/null
docker exec -it vol_test cat /data/test.txt
# 출력: Hello Volume
```

### 3.11 실습: Bind Mount

```bash
mkdir -p docker_data
echo "Hello Bind Mount" > docker_data/hello.txt

docker run --rm -v ./docker_data:/data busybox cat /data/hello.txt
# 출력: Hello Bind Mount
```

### 3.12 Volume vs Bind Mount 비교

| 특징 | Docker Volume | Bind Mount |
|------|--------------|------------|
| 저장 위치 | `/var/lib/docker/volumes/` (Docker 관리) | 지정된 호스트 디렉토리 |
| 컨테이너 독립성 | 삭제 후에도 데이터 유지 (Production 적합) | 컨테이너와 직접 연결 (개발 적합) |
| 권한 관리 | Docker가 관리하여 안전 | 호스트 파일 시스템 권한 필요 |
| 사용 예시 | 데이터베이스, 로그 저장 | 로컬 개발, 설정 파일 공유 |

### 3.13 실습: Tmpfs Mount

```bash
# tmpfs 컨테이너 실행
docker run -d --name tmpfs-test \
  --mount type=tmpfs,destination=/app,tmpfs-size=10000000 \
  ubuntu-tmpfs

# 컨테이너 내부에서 파일 생성 및 속도 측정
cd /app
dd if=/dev/zero of=tempfile bs=1M count=10
time cat tempfile > /dev/null

# 재시작 후 데이터 유실 확인
docker restart tmpfs-test
docker exec -it tmpfs-test bash
ls /app  # 파일이 사라진 것을 확인
```

### 3.14 실습: 볼륨을 활용한 데이터 마이그레이션

```bash
# 1. 볼륨을 사용하는 컨테이너 실행
docker run -d --name old-container -v myvolume:/data busybox \
  sh -c 'echo "Hello, Docker!" > /data/test.txt'

# 2. 볼륨 데이터 백업
docker run --rm --volumes-from old-container \
  -v ${PWD}:/backup busybox tar cvf /backup/myvolume.tar /data

# 3. 새 컨테이너에서 복원
docker run --rm -v newvolume:/data -v ${PWD}:/backup \
  busybox tar xvf /backup/myvolume.tar -C /

# 4. 복원 확인
docker run --rm -v newvolume:/data busybox cat /data/test.txt
# 출력: Hello, Docker!
```

볼륨을 직접 다른 컨테이너에서 마운트:

```bash
docker run -d --name new-container --volumes-from old-container busybox tail -f /dev/null
docker exec -it new-container ls /data
```

---

## 4일차. Docker를 활용한 Log 관리

### 4.1 표준 로그 스트림

#### 실습: stdout과 stderr 로그

```bash
# 컨테이너 실행 (stdout, stderr 로그 생성)
docker run --name log-test -d alpine sh -c '
for i in $(seq 1 10);
do
  echo "$i: stdout log";
  echo "$i: stderr log" >&2;
done'

# 모든 로그 확인
docker logs log-test

# 최근 5개 로그
docker logs --tail 5 log-test

# 실시간 로그 스트림
docker logs -f log-test

# 타임스탬프 포함 로그
docker logs --timestamps log-test

# 정리
docker stop log-test && docker rm log-test
```

### 4.2 컨테이너 로그 수집 및 관리

#### syslog 드라이버로 로그 전송

```bash
docker run --log-driver=syslog \
  --log-opt syslog-address=udp://localhost:514 \
  -d ubuntu echo "Logging to syslog"
```

#### 로그 로테이션 설정

- 기본 로그 드라이버: `json-file`
- `max-size`와 `max-file` 옵션으로 로그 파일 크기/수 제어

```bash
docker run -d \
  --name=log-rotation-test \
  --log-opt max-size=10m \
  --log-opt max-file=3 \
  ubuntu bash -c 'while true; do echo "$(date) - Writing logs..."; sleep 1; done'

# 로그 확인
docker logs -f log-rotation-test

# 정리
docker stop log-rotation-test && docker rm log-rotation-test
```

### 4.3 실습: 로그 모니터링

#### 모니터링 스크립트 생성

`monitor-logs.sh`:

```bash
#!/bin/bash
CONTAINER_NAME=$1
THRESHOLD=1000

while true; do
    LOG_SIZE=$(docker logs $CONTAINER_NAME 2>&1 | wc -l)
    CURRENT_TIME=$(date "+%Y-%m-%d %H:%M:%S")

    if [ $LOG_SIZE -gt $THRESHOLD ]; then
        echo "[$CURRENT_TIME] Warning: Log size ($LOG_SIZE lines) exceeds threshold ($THRESHOLD) for $CONTAINER_NAME"
    else
        echo "[$CURRENT_TIME] Log size ($LOG_SIZE lines) is normal for $CONTAINER_NAME"
    fi

    sleep 1
done
```

```bash
chmod +x monitor-logs.sh
```

#### 테스트용 로그 생성 컨테이너

```dockerfile
FROM ubuntu:20.04
RUN apt-get update && apt-get install -y stress
CMD while true; do date; echo "Test log message"; sleep 1; done
```

```bash
# 이미지 빌드 및 실행
docker build -t log-generator .
docker run -d --name log-test1 log-generator

# 모니터링 실행
./monitor-logs.sh log-test1
```

### 4.4 실습: 확장 로그 모니터링

`advanced-monitor-logs.sh`:

```bash
#!/bin/bash
CONTAINER_NAME=$1
THRESHOLD=1000
LOG_FILE="container_logs.txt"

monitor_logs() {
    LOG_SIZE=$(docker logs $CONTAINER_NAME 2>&1 | wc -l)
    CURRENT_TIME=$(date "+%Y-%m-%d %H:%M:%S")
    DISK_USAGE=$(docker inspect $CONTAINER_NAME --format='{{.LogPath}}' | xargs du -h 2>/dev/null | cut -f1)

    echo "[$CURRENT_TIME] Container: $CONTAINER_NAME" >> $LOG_FILE
    echo "Log lines: $LOG_SIZE" >> $LOG_FILE
    echo "Disk usage: $DISK_USAGE" >> $LOG_FILE

    if [ $LOG_SIZE -gt $THRESHOLD ]; then
        MESSAGE="Warning: Container $CONTAINER_NAME has exceeded log threshold
Current size: $LOG_SIZE lines
Disk usage: $DISK_USAGE
Time: $CURRENT_TIME"
        echo "$MESSAGE" >> $LOG_FILE

        # 로그 백업 및 클리어
        docker logs $CONTAINER_NAME > "${CONTAINER_NAME}_logs_${CURRENT_TIME}.txt"
        docker container restart $CONTAINER_NAME
    fi
}

while true; do
    if docker ps | grep -q $CONTAINER_NAME; then
        monitor_logs
    else
        echo "[$CURRENT_TIME] Container $CONTAINER_NAME is not running!" >> $LOG_FILE
    fi
    sleep 60
done
```

로그 생성 스크립트 (`generate-logs.sh`):

```bash
#!/bin/bash
while true; do
    date
    echo "Application log: Process running"
    echo "System status: OK"
    echo "Memory usage: $(free -m | grep Mem | awk '{print $3}') MB"
    sleep 1
done
```

```bash
# 이미지 빌드 및 실행
docker build -t log-generator .
docker run -d --name test-container log-generator

# 터미널 1: 모니터링
sh advanced-monitor-logs.sh test-container

# 터미널 2: 대량 로그 생성
docker exec -it test-container bash -c 'for i in {1..1500}; do echo "Test log entry $i"; done'

# 로그 확인
cat container_logs.txt
docker logs test-container
```

### 4.5 Docker 디스크 사용량 모니터링

#### 기본 디스크 사용량 확인

```bash
# 전체 디스크 사용량
docker system df

# 상세 디스크 사용량
docker system df -v
```

#### 실시간 디스크 모니터링 스크립트

`monitor-disk-usage.sh`:

```bash
#!/bin/bash
while true; do
    echo "=== Docker 디스크 사용량 모니터링 === ($(date))"
    echo "1. 컨테이너 디스크 사용량:"
    docker ps --size --format "table {{.Names}}\t{{.Size}}\t{{.State}}"

    echo -e "\n2. 이미지 디스크 사용량:"
    docker system df -v | grep "Images space"

    echo -e "\n3. 볼륨 디스크 사용량:"
    docker system df -v | grep "Volumes space"

    echo -e "\n4. 빌드 캐시 사용량:"
    docker system df -v | grep "Build cache"

    echo "======================================="
    sleep 60
done
```

### 4.6 실습: 디스크 모니터링 시나리오

```bash
# 테스트용 컨테이너 생성
docker run -d --name disk-test-1 ubuntu:20.04 tail -f /dev/null
docker run -d --name disk-test-2 nginx

# 대용량 파일 생성
docker run -d --name big-data-test ubuntu:20.04 tail -f /dev/null
docker exec big-data-test dd if=/dev/zero of=/bigfile bs=1G count=2
```

#### 디스크 정리

```bash
# 사용하지 않는 리소스 정리
docker system prune -f

# 사용하지 않는 볼륨 정리
docker volume prune -f

# 사용하지 않는 이미지 정리
docker image prune -a -f

# 정리 후 사용량 확인
docker system df -v
```

#### 컨테이너별 상세 모니터링

`container-disk-monitor.sh`:

```bash
#!/bin/bash
echo "=== Container Disk Usage Details ==="
docker ps --format "{{.Names}}" | while read container; do
    echo "Container: $container"
    echo "Size details:"
    docker ps -s --filter "name=$container" --format "Virtual Size: {{.Size}}"

    echo "Top 5 largest directories:"
    docker exec $container du -h / 2>/dev/null | sort -hr | head -n 5
    echo "------------------------"
done
```

```bash
chmod +x container-disk-monitor.sh
./container-disk-monitor.sh
```

---

## 부록: Docker 주요 명령어 정리

### 컨테이너 관리

```bash
docker run [옵션] <이미지>       # 컨테이너 실행
docker ps                        # 실행 중인 컨테이너 목록
docker ps -a                     # 모든 컨테이너 목록
docker stop <컨테이너>           # 컨테이너 중지
docker rm <컨테이너>             # 컨테이너 삭제
docker logs <컨테이너>           # 로그 확인
docker exec -it <컨테이너> bash  # 컨테이너 내부 접속
docker inspect <컨테이너>        # 상세 정보 확인
```

### 이미지 관리

```bash
docker images                    # 이미지 목록
docker build -t <이름> .         # 이미지 빌드
docker pull <이미지>             # 이미지 다운로드
docker push <이미지>             # 이미지 업로드
docker rmi <이미지>              # 이미지 삭제
```

### 네트워크 관리

```bash
docker network ls                # 네트워크 목록
docker network create <이름>     # 네트워크 생성
docker network inspect <이름>    # 네트워크 상세 정보
docker network rm <이름>         # 네트워크 삭제
```

### 볼륨 관리

```bash
docker volume ls                 # 볼륨 목록
docker volume create <이름>      # 볼륨 생성
docker volume inspect <이름>     # 볼륨 상세 정보
docker volume rm <이름>          # 볼륨 삭제
docker volume prune              # 미사용 볼륨 정리
```

### 시스템 관리

```bash
docker system df                 # 디스크 사용량 확인
docker system prune              # 미사용 리소스 정리
docker-compose up -d             # Compose 실행
docker-compose down              # Compose 중지/삭제
```
