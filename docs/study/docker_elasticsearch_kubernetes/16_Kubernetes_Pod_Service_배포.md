# 16. Kubernetes, Pod, Service, 배포

> 사전지식: Docker 기본 개념(컨테이너, 이미지)
> 실습환경: Minikube (Local), K3s (서버)

## 목차

- [1일차. Kubernetes 개념 및 Minikube 설치 및 구성](#1일차-kubernetes-개념-및-minikube-설치-및-구성)
  - [1.1 쿠버네티스(k8s)란?](#11-쿠버네티스k8s란)
  - [1.2 컨테이너 오케스트레이션의 필요성](#12-컨테이너-오케스트레이션의-필요성)
  - [1.3 Kubernetes 등장 배경](#13-kubernetes-등장-배경)
  - [1.4 Kubernetes 아키텍처](#14-kubernetes-아키텍처)
  - [1.5 마스터 노드의 HA(고가용성) 구성](#15-마스터-노드의-ha고가용성-구성)
  - [1.6 Minikube 설치 및 설정](#16-minikube-설치-및-설정)
  - [1.7 트러블슈팅: kubectl 연결 거부](#17-트러블슈팅-kubectl-연결-거부-connection-refused)
  - [1.8 kubectl 기본 사용법](#18-kubectl-기본-사용법)
  - [1.9 Kubernetes 대시보드](#19-kubernetes-대시보드)
- [2일차. k8s Pod와 Deployment 관리 실습](#2일차-k8s-pod와-deployment-관리-실습)
  - [2.1 kubectl 소개](#21-kubectl-소개)
  - [2.2 Kubernetes Pod](#22-kubernetes-pod)
  - [2.3 Kubernetes Deployment](#23-kubernetes-deployment)
  - [2.4 실습: kubectl run으로 컨테이너 실행](#24-실습-kubectl-run으로-컨테이너-실행)
  - [2.5 실습: YAML 템플릿으로 컨테이너 실행](#25-실습-yaml-템플릿으로-컨테이너-실행)
  - [2.6 실습: Pod 관리](#26-실습-pod-관리)
  - [2.7 실습: Deployment 생성 및 스케일링](#27-실습-deployment-생성-및-스케일링)
  - [2.8 핵심 정리: k8s 리소스 관계](#28-핵심-정리-k8s-리소스-관계)
- [3일차. k8s Service 및 Ingress 컨트롤러 실습](#3일차-k8s-service-및-ingress-컨트롤러-실습)
  - [3.1 kubelet 프로브(Probe)를 통한 컨테이너 진단](#31-kubelet-프로브probe를-통한-컨테이너-진단)
  - [3.2 k8s Service](#32-k8s-service)
  - [3.3 실습: ClusterIP Service](#33-실습-clusterip-service)
  - [3.4 실습: NodePort Service](#34-실습-nodeport-service)
  - [3.5 Ingress 컨트롤러](#35-ingress-컨트롤러)
  - [3.6 실습: Ingress 설정](#36-실습-ingress-설정)
  - [3.7 실습: 백엔드 Deployment + Ingress 연동](#37-실습-백엔드-deployment--ingress-연동)
  - [3.8 네임스페이스(Namespace)](#38-네임스페이스namespace)
  - [3.9 실습: Hello World 앱 배포](#39-실습-hello-world-앱-배포)
  - [3.10 실습: 무중단 배포 (Rolling Update)](#310-실습-무중단-배포-rolling-update)
- [4일차. k8s 볼륨, Persistent Volumes 의 이해 및 실습](#4일차-k8s-볼륨-persistent-volumes-의-이해-및-실습)
  - [4.1 컨테이너 데이터 저장 문제](#41-컨테이너-데이터-저장-문제)
  - [4.2 볼륨 개념](#42-볼륨-개념)
  - [4.3 볼륨 유형](#43-볼륨-유형)
  - [4.4 볼륨과 Pod의 생명주기](#44-볼륨과-pod의-생명주기)
  - [4.5 Persistent Volumes (PV)](#45-persistent-volumes-pv)
  - [4.6 Persistent Volume Claims (PVC)](#46-persistent-volume-claims-pvc)
  - [4.7 PV/PVC 라이프사이클](#47-pvpvc-라이프사이클)
  - [4.8 실습: PV 생성](#48-실습-pv-생성)
  - [4.9 실습: PVC 생성](#49-실습-pvc-생성)
  - [4.10 실습: PVC를 사용하는 Pod 실행](#410-실습-pvc를-사용하는-pod-실행)
  - [4.11 실습: PVC 삭제 후 PV 상태 확인](#411-실습-pvc-삭제-후-pv-상태-확인)
  - [4.12 트러블슈팅: PV/PVC 삭제 안 됨 (Terminating 상태)](#412-트러블슈팅-pvpvc-삭제-안-됨-terminating-상태)
- [부록: k8s 핵심 용어 정리](#부록-k8s-핵심-용어-정리)
- [부록: Lens (k8s IDE)](#부록-lens-k8s-ide)
- [부록: Kubernetes vs AWS 인프라 용어 대비](#부록-kubernetes-vs-aws-인프라-용어-대비)

---

## 1일차. Kubernetes 개념 및 Minikube 설치 및 구성

### 1.1 쿠버네티스(k8s)란?

- **Kubernetes**를 **k8s**로 줄여 부름 (k + 8글자 + s)
- 같은 축약 방식: i18n(Internationalization), l10n(Localization), g11n(Globalization)

### 1.2 컨테이너 오케스트레이션의 필요성

Docker만으로는 실제 운영 환경에서 한계가 있다.

| 상황 | Docker | Kubernetes |
|------|--------|------------|
| 앱이 갑자기 죽음 | 수동으로 재시작 | 자동 감지 및 재시작 |
| 트래픽 증가 | 서버 1대 한계, 수동 복사 | N개로 자동 확장 |
| 배포 중 다운타임 | 재시작 시 서비스 중단 | 무중단 롤링 업데이트 |
| 서버가 여러 대 | 수동으로 배치 결정 | 자동으로 여유 서버에 배치 |
| 설정값 관리 | 각 서버마다 직접 수정 | 중앙에서 한 번에 배포 |

컨테이너 오케스트레이션이 제공하는 기능:
- **자동화된 배포**: 업데이트/롤백 자동화
- **확장 및 로드 밸런싱**: 트래픽에 따라 자동 스케일링
- **서비스 디스커버리와 네트워킹**: 컨테이너 간 통신 자동 관리
- **상태 관리와 지속성**: 스테이트풀 서비스 지원
- **자원 모니터링과 로깅**: 성능 모니터링 자동화

### 1.3 Kubernetes 등장 배경

- 2014년 Google이 내부 플랫폼 Borg의 경험을 바탕으로 오픈소스 공개
- 배경: 컨테이너 기술 부상, 마이크로서비스 아키텍처, 클라우드 컴퓨팅 보편화

**Kubernetes가 해결하는 문제들:**
- 자동화된 롤아웃/롤백
- 로드 밸런싱과 서비스 디스커버리
- 스토리지 오케스트레이션
- 자동화된 빈 패킹(bin packing)
- 자동 복구(Self-healing)
- 시크릿과 구성 관리

### 1.4 Kubernetes 아키텍처

클러스터는 **마스터 노드(Control Plane)**와 **워커 노드(Worker Node)**로 구성된다.

#### Master Node (Control Plane)

| 구성요소 | 역할 |
|----------|------|
| **API Server (kube-apiserver)** | 모든 통신의 중앙 허브. RESTful API로 접근 |
| **etcd** | 모든 클러스터 데이터를 저장하는 분산형 키-값 저장소 |
| **Controller Manager** | 오브젝트 상태 감시, 원하는 상태 유지 |
| **Scheduler** | 새 파드를 최적의 노드에 할당 |

#### Worker Node

| 구성요소 | 역할 |
|----------|------|
| **kubelet** | 마스터의 지시를 받아 컨테이너 실행/관리 |
| **Container Runtime** | 컨테이너 실행 환경 제공 (Docker, containerd, CRI-O) |
| **kube-proxy** | 네트워크 프록시, 서비스 추상화 제공 |

#### 요청 처리 흐름

```
kubectl 명령 → API Server → etcd 저장
                  ↓
              Scheduler (노드 결정)
                  ↓
              Worker Node의 kubelet → Container Runtime → 컨테이너 실행
```

Controller Manager는 백그라운드에서 "선언된 상태 = 현재 상태" 감시 및 자동 복구 수행.

### 1.5 마스터 노드의 HA(고가용성) 구성

- 마스터 노드는 보통 **3개 이상 홀수 개**로 구성
- **API Server**: Active-Active 방식 (모든 마스터가 요청 처리 가능, 앞에 로드 밸런서)
- **Scheduler & Controller Manager**: Leader Election 방식 (1대만 리더, 나머지 대기)
- **etcd**: 과반수(Quorum) 원리로 데이터 일관성 유지

#### 왜 홀수여야 하는가?

| 마스터 수 | 과반수 | 허용 고장 수 |
|-----------|--------|-------------|
| 3대 | 2대 | 1대 |
| 4대 | 3대 | 1대 (3대와 동일!) |
| 5대 | 3대 | 2대 |

짝수는 비용만 늘고 내결함성은 그대로 → 홀수가 표준.

#### 로드밸런서 구성 (물리 서버)

- **HAProxy**: 여러 API 서버로 트래픽 분산
- **Keepalived**: 가상 IP(VIP)를 마스터 간 공유, 장애 시 자동 Failover

### 1.6 Minikube 설치 및 설정

#### 설치

```bash
# macOS (Homebrew)
brew install minikube

# Windows (Chocolatey, PowerShell 관리자 권한)
choco install minikube
```

#### Minikube 시작

```bash
# Mac
minikube start

# Windows
minikube start --driver=docker
```

> 트러블슈팅:
> - CPU 부족: `--cpus=1` 옵션 추가
> - Docker 미실행: Docker Desktop 먼저 실행
> - 메모리 부족: `--memory=2200` 옵션
> - 예: `minikube start --driver=docker --cpus=2 --memory=3000`

#### 상태 확인

```bash
minikube status
```

### 1.7 트러블슈팅: kubectl 연결 거부 (connection refused)

#### 증상

`kubectl` 명령어 실행 시 아래와 같은 에러가 발생한다:

```
$ kubectl get nodes
The connection to the server 127.0.0.1:49841 was refused - did you specify the right host or port?

$ kubectl get pods
The connection to the server 127.0.0.1:49841 was refused - did you specify the right host or port?

$ kubectl get services
The connection to the server 127.0.0.1:49841 was refused - did you specify the right host or port?

$ kubectl cluster-info
The connection to the server 127.0.0.1:49841 was refused - did you specify the right host or port?

$ kubectl version
Client Version: v1.36.0
Kustomize Version: v5.8.1
The connection to the server 127.0.0.1:49841 was refused - did you specify the right host or port?
```

#### 원인 확인

`minikube status`로 클러스터 상태를 확인하면 원인이 보인다:

```
$ minikube status
minikube
type: Control Plane
host: Running          ← VM/컨테이너 자체는 살아있음
kubelet: Stopped       ← ★ k8s 핵심 에이전트가 꺼져있음
apiserver: Stopped     ← ★ API 서버가 꺼져있음 → kubectl 연결 불가
kubeconfig: Misconfigured  ← ★ kubectl이 바라보는 포트와 실제 포트 불일치

WARNING: Your kubectl is pointing to stale minikube-vm.
To fix the kubectl context, run `minikube update-context`
```

#### 원인 분석

| 항목 | 상태 | 의미 |
|------|------|------|
| **host: Running** | 정상 | Minikube VM/컨테이너는 실행 중 |
| **kubelet: Stopped** | 비정상 | 컨테이너를 관리하는 에이전트가 중지됨 |
| **apiserver: Stopped** | 비정상 | kubectl이 통신할 API 서버가 중지됨 → **connection refused** |
| **kubeconfig: Misconfigured** | 비정상 | kubectl이 바라보는 포트(49841)와 실제 포트(54853)가 다름 |

- host(VM)는 살아있지만, 그 안에서 돌아가는 **k8s 프로세스(kubelet, apiserver)**가 꺼진 상태
- Mac 절전/재부팅, Docker Desktop 재시작 등으로 발생할 수 있음

#### 해결 방법

```
$ minikube start
😄  Darwin 26.3.1 (arm64) 의 minikube v1.38.1
✨  기존 프로필에 기반하여 docker 드라이버를 사용하는 중
👍  "minikube" 클러스터의 "minikube" primary control-plane 노드를 시작하는 중
🚜  기본 이미지 v0.0.50를 가져오는 중 ...
🏃  실행중인 docker "minikube" container 를 업데이트 하는 중 ...
🐳  쿠버네티스 v1.35.1 을 Docker 29.2.1 런타임으로 설치하는 중
🔎  Kubernetes 구성 요소를 확인...
🌟  애드온 활성화 : default-storageclass, storage-provisioner, dashboard
🏄  끝났습니다! kubectl이 "minikube" 클러스터와 "default" 네임스페이스를 기본적으로 사용하도록 구성되었습니다
```

#### 복구 후 정상 상태 확인

```
$ minikube status
minikube
type: Control Plane
host: Running
kubelet: Running        ← ★ Running으로 복구됨
apiserver: Running      ← ★ Running으로 복구됨
kubeconfig: Configured  ← ★ Configured로 복구됨
```

```
$ kubectl cluster-info
Kubernetes control plane is running at https://127.0.0.1:54853
CoreDNS is running at https://127.0.0.1:54853/api/v1/namespaces/kube-system/services/kube-dns:dns/proxy

$ kubectl get nodes
NAME       STATUS   ROLES           AGE     VERSION
minikube   Ready    control-plane   4d13h   v1.35.1

$ kubectl get pods
NAME     READY   STATUS    RESTARTS       AGE
my-pod   1/1     Running   1 (3d9h ago)   4d13h

$ kubectl get pods --all-namespaces
NAMESPACE              NAME                                         READY   STATUS    RESTARTS        AGE
default                my-pod                                       1/1     Running   1 (3d9h ago)    4d13h
kube-system            coredns-7d764666f9-n299v                     1/1     Running   1 (3d9h ago)    4d13h
kube-system            etcd-minikube                                1/1     Running   1 (3d9h ago)    4d13h
kube-system            kube-apiserver-minikube                      1/1     Running   1 (2d13h ago)   4d13h
kube-system            kube-controller-manager-minikube             1/1     Running   1 (3d9h ago)    4d13h
kube-system            kube-proxy-mw97h                             1/1     Running   1 (3d9h ago)    4d13h
kube-system            kube-scheduler-minikube                      1/1     Running   1 (3d9h ago)    4d13h
kube-system            storage-provisioner                          1/1     Running   3 (18s ago)     4d13h
kubernetes-dashboard   dashboard-metrics-scraper-5565989548-k6fhs   1/1     Running   1 (3d9h ago)    4d13h
kubernetes-dashboard   kubernetes-dashboard-b84665fb8-qmllf         1/1     Running   2 (18s ago)     4d13h
```

- **kube-system 네임스페이스**: k8s 핵심 컴포넌트(etcd, apiserver, controller-manager, scheduler, proxy, coredns)가 모두 Running
- **kubernetes-dashboard 네임스페이스**: 대시보드 관련 Pod가 Running
- **default 네임스페이스**: 사용자가 만든 my-pod가 Running (RESTARTS 1 = 클러스터 재시작으로 인한 자동 복구)

> 만약 `minikube start`로도 복구가 안 되면:
> ```bash
> minikube delete
> minikube start
> ```
> 이 경우 기존 클러스터 데이터(Pod, Deployment 등)는 모두 초기화된다.

### 1.8 kubectl 기본 사용법

```bash
# 버전 확인
kubectl version

# 클러스터 연결 확인
kubectl cluster-info

# 노드 목록 확인
kubectl get nodes

# 파드 조회
kubectl get pods

# 서비스 조회
kubectl get services

# 새로운 파드 배포
kubectl run my-pod --image=nginx --port=80

# 전체 시스템 Pod 확인
kubectl get pods --all-namespaces

# 파드 내부 접속
kubectl exec -it my-pod -- /bin/bash
```

### 1.9 Kubernetes 대시보드

```bash
# 대시보드 실행 (브라우저 자동 오픈)
minikube dashboard

# CPU/MEM 사용량 보기 위한 metrics-server 활성화
minikube addons enable metrics-server

# metrics-server 확인
kubectl get deployment metrics-server -n kube-system

# 리소스 사용량 확인
kubectl top nodes
kubectl top pods -A
```

### 1일차 설치 확인 체크포인트

```bash
kubectl version --client      # Client Version 출력 확인
kubectl get nodes              # STATUS가 "Ready" 확인
kubectl cluster-info           # control plane URL 출력 확인
```

---

## 2일차. k8s Pod와 Deployment 관리 실습

### 2.1 kubectl 소개

#### 명령어 구조

```
kubectl [command] [TYPE] [NAME] [flags]
```

- **command**: create, get, delete 등
- **TYPE**: pod, service, ingress 등
- **NAME**: 자원 이름
- **flags**: 부가 옵션

#### kubectl 주요 기능

| 기능 | 주요 명령어 |
|------|------------|
| 리소스 CRUD | `kubectl apply -f`, `kubectl delete` |
| 모니터링 | `kubectl get`, `kubectl describe`, `kubectl top` |
| 디버깅 | `kubectl logs`, `kubectl exec`, `kubectl get events` |
| 네트워크 | `kubectl port-forward`, `kubectl proxy` |
| 배포/롤백 | `kubectl rollout undo` |

### 2.2 Kubernetes Pod

- Pod는 k8s에서 배포할 수 있는 **가장 작은 단위**
- 1개 이상의 컨테이너를 포함, IP/포트/볼륨 공유
- **임시적(Ephemeral)**: 재시작 시 새 IP 할당
- **권장**: 1 Pod = 1 컨테이너 (필요 시 사이드카 추가)

#### Pod 생명주기

| 상태 | 설명 |
|------|------|
| **Pending** | 생성됨, 이미지 다운로드/자원 할당 중 |
| **Running** | 모든 컨테이너 정상 동작 중 |
| **Succeeded** | 모든 컨테이너 성공적 종료 (배치 작업) |
| **Failed** | 하나 이상의 컨테이너 실패 종료 |
| **Unknown** | 노드와 통신 불가 |

```bash
kubectl describe pods {pod-name}
```

### 2.3 Kubernetes Deployment

- 애플리케이션의 **선언적 업데이트**를 제공하는 API 객체
- 롤아웃/롤백, 스케일링, 자동 복구, 버전 관리 지원
- 주로 **Stateless 애플리케이션** 관리에 적합

#### 컨트롤러 체인

```
Deployment → ReplicaSet → Pod
```

- **Deployment**: "원하는 상태" 선언 (replicas, image 등)
- **ReplicaSet**: Pod 개수를 정확히 유지
- **Pod**: 실제 컨테이너 실행

### 2.4 실습: kubectl run으로 컨테이너 실행

```
# deployment로 nginx 실행
$ kubectl create deployment nginx-apop --image nginx --port=80
deployment.apps/nginx-apop created

# NodePort로 서비스 노출
$ kubectl expose deployment nginx-apop --type=NodePort --port=80
service/nginx-apop exposed

# 서비스 조회
$ kubectl get svc nginx-apop
NAME         TYPE       CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
nginx-apop   NodePort   10.104.32.205   <none>        80:32400/TCP   8s

# Minikube에서 서비스 URL 확인
$ minikube service nginx-apop --url
http://127.0.0.1:60872
❗  Because you are using a Docker driver on darwin, the terminal needs to be open to run it.
```

#### 결과 해석

| 항목 | 값 | 의미 |
|------|---|------|
| `CLUSTER-IP` | 10.104.32.205 | 클러스터 내부에서만 접근 가능한 IP |
| `80` (Service 포트) | `PORT(S)`의 왼쪽 | 클러스터 내부에서 접근하는 포트 |
| `32400` (NodePort) | `PORT(S)`의 오른쪽 | 클러스터 외부에서 접근하는 포트 (30000~32767 범위에서 자동 할당) |
| `EXTERNAL-IP` | `<none>` | NodePort는 외부 로드밸런서가 없으므로 none |

- `minikube service --url`로 나온 `http://127.0.0.1:60872`로 브라우저 접속하면 Nginx 기본 페이지 확인 가능

#### NodePort란?

Kubernetes Service 타입 중 하나로, **클러스터 외부에서 Pod에 접근할 수 있게** 해주는 방식이다.

```
외부 브라우저
     │
     │  http://노드IP:32400
     ▼
┌─ Worker Node ──────────────┐
│   포트 32400 열림 (NodePort) │
│        │                    │
│        ▼                    │
│   Service (ClusterIP)       │
│   10.104.32.205:80          │
│        │                    │
│        ▼                    │
│   Pod (nginx)               │
│   containerPort: 80         │
└─────────────────────────────┘
```

#### Service 타입 3개 비교

```
ClusterIP (기본)          NodePort                 LoadBalancer
─────────────           ──────────              ──────────────
클러스터 내부만 접근       노드 포트로 외부 접근      외부 LB IP로 접근

[Pod] ← 내부만           [Pod] ← 노드IP:30000번대  [Pod] ← 공인IP:80
```

| 타입 | 외부 접근 | 사용 시나리오 |
|------|----------|-------------|
| **ClusterIP** | 불가 | DB, 내부 API 등 외부 노출 불필요한 서비스 |
| **NodePort** | 가능 (노드IP:30000~32767) | 개발/테스트 환경 |
| **LoadBalancer** | 가능 (공인IP:80/443) | 프로덕션 환경 |

#### macOS에서 minikube service가 필요한 이유

macOS에서 Docker 드라이버를 쓰면 minikube가 **VM 안에서** 동작하므로 노드IP:32400으로 직접 접근이 안 된다. `minikube service --url`이 **포트 포워딩**을 만들어서 `127.0.0.1:60872 → VM 내부:32400 → Pod:80`으로 연결해 주는 것이다. 그래서 **해당 터미널을 열어둬야** URL이 유지된다 (터미널을 닫으면 포트 포워딩이 끊김).

### 2.5 실습: YAML 템플릿으로 컨테이너 실행

`deployment/nginx-app.yaml`:

```yaml
apiVersion: apps/v1       # 사용할 k8s API 버전. Deployment는 apps/v1 그룹에 속함
kind: Deployment          # 리소스 종류. Deployment = Pod를 관리하는 컨트롤러
metadata:
  name: nginx-app         # 이 Deployment의 이름. kubectl get deployment로 조회 시 표시됨
  labels:
    app: nginx-app        # Deployment 자체에 붙이는 라벨 (분류/검색용)
spec:                     # Deployment의 사양(원하는 상태) 정의
  replicas: 1             # Pod를 몇 개 유지할지. 1개가 죽으면 자동으로 새로 생성
  selector:
    matchLabels:
      app: nginx-app      # 이 Deployment가 관리할 Pod를 찾는 기준. 아래 template의 labels와 반드시 일치해야 함
  template:               # 생성할 Pod의 템플릿 (Pod의 설계도)
    metadata:
      labels:
        app: nginx-app    # Pod에 붙일 라벨. 위 selector.matchLabels와 일치해야 Deployment가 이 Pod을 관리함
    spec:                 # Pod 내부 컨테이너 사양
      containers:
      - name: nginx-app   # 컨테이너 이름 (Pod 안에서 식별용)
        image: nginx       # 사용할 Docker 이미지. Docker Hub의 공식 nginx 이미지 (latest 태그)
        ports:
        - containerPort: 80  # 컨테이너가 리스닝하는 포트. nginx 기본 포트가 80
```

```bash
# YAML 파일을 클러스터에 적용하여 Deployment 생성 (선언적 배포)
kubectl apply -f nginx-app.yaml

# Deployment가 만든 Pod가 정상 실행 중인지 확인 (STATUS가 Running이면 성공)
kubectl get pods

# Deployment 상태 확인 (READY 1/1이면 원하는 수만큼 Pod가 동작 중)
kubectl get deployments

# Deployment를 외부에서 접근 가능하도록 NodePort 타입 Service로 노출
# apply로 Pod만 만들면 클러스터 내부에서도 고정 IP가 없으므로 Service가 필요
kubectl expose deployment nginx-app --type=NodePort --port=80

# 생성된 Service의 ClusterIP와 NodePort 확인
kubectl get svc nginx-app

# macOS Docker 드라이버 환경에서 브라우저 접속 가능한 URL 확인 (포트 포워딩)
minikube service nginx-app --url
```

#### Deployment 조회 결과 읽기

```bash
kubectl get deployment
# NAME     READY   UP-TO-DATE   AVAILABLE   AGE
```

| 필드 | 설명 |
|------|------|
| READY | 실제 동작 Pod / 목표 Pod 수 |
| UP-TO-DATE | 최신 사양으로 동작 중인 Pod 수 |
| AVAILABLE | 서비스 가능한 Pod 수 (헬스 체크 통과) |
| AGE | 생성 후 경과 시간 |

#### Deployment 삭제

```bash
kubectl delete deployment nginx-app
# 또는
kubectl delete -f nginx-app.yaml
```

#### 실습 2.4 ~ 2.5 전체 구조 그림

##### 1) 명령어 실행 → 클러스터 내부에서 일어나는 일

```
사용자 (터미널)
  │
  │ ① kubectl create deployment nginx-apop --image nginx
  │    또는 kubectl apply -f nginx-app.yaml
  ▼
┌─────────────────────────────────────────────────────────────────┐
│  Minikube 클러스터 (Control Plane)                                │
│                                                                  │
│  ┌─ API Server ─┐     "Deployment 만들어줘"                      │
│  │  요청 접수     │──→ etcd에 저장                                 │
│  └──────┬───────┘                                                │
│         │                                                        │
│         ▼                                                        │
│  ┌─ Controller Manager ─┐                                        │
│  │  "Deployment가 생겼네, │                                       │
│  │   ReplicaSet 만들자"   │                                       │
│  └──────┬───────────────┘                                        │
│         │                                                        │
│         ▼                                                        │
│  ┌─ Scheduler ──────────┐                                        │
│  │  "Pod를 minikube      │                                       │
│  │   노드에 배치하자"     │                                       │
│  └──────┬───────────────┘                                        │
│         │                                                        │
│         ▼                                                        │
│  ┌─ Worker Node (minikube) ─────────────────────────────────┐    │
│  │                                                           │    │
│  │  kubelet이 명령을 받아 컨테이너 생성                         │    │
│  │                                                           │    │
│  │  ┌─ Pod (nginx-apop-xxxx) ─┐                              │    │
│  │  │  ┌─ Container ────────┐ │                              │    │
│  │  │  │  nginx:latest       │ │                              │    │
│  │  │  │  port: 80           │ │                              │    │
│  │  │  └────────────────────┘ │                              │    │
│  │  │  IP: 10.244.0.x         │                              │    │
│  │  └─────────────────────────┘                              │    │
│  └───────────────────────────────────────────────────────────┘    │
└──────────────────────────────────────────────────────────────────┘
```

##### 2) kubectl expose → Service 생성 → 외부 접근 경로

```
② kubectl expose deployment nginx-apop --type=NodePort --port=80

  이 명령 하나로 아래 구조가 자동 생성됨:

┌─────────────────────────────────────────────────────────────────┐
│  Minikube 클러스터                                                │
│                                                                  │
│  ┌─ Service (nginx-apop) ──────────────────────────────────┐     │
│  │  Type: NodePort                                          │     │
│  │  ClusterIP: 10.104.32.205:80  (클러스터 내부용)           │     │
│  │  NodePort: 32400              (외부 접근용)               │     │
│  │                                                          │     │
│  │  selector: app=nginx-apop                                │     │
│  │       │                                                  │     │
│  │       │  "이 라벨을 가진 Pod에게 트래픽을 보내라"           │     │
│  │       ▼                                                  │     │
│  │  ┌─ Pod (nginx-apop-xxxx) ─┐                             │     │
│  │  │  labels: app=nginx-apop  │  ← 라벨이 일치하므로 연결    │     │
│  │  │  nginx:latest / port:80  │                             │     │
│  │  └─────────────────────────┘                             │     │
│  └──────────────────────────────────────────────────────────┘     │
└──────────────────────────────────────────────────────────────────┘
```

##### 3) macOS에서 브라우저 접속까지의 전체 흐름

```
③ minikube service nginx-apop --url → http://127.0.0.1:60872

┌─ macOS (호스트) ──────────────────────────────────────────────┐
│                                                                │
│  브라우저                                                       │
│  http://127.0.0.1:60872                                        │
│       │                                                        │
│       ▼                                                        │
│  minikube 포트 포워딩 (터미널이 열려있어야 유지)                   │
│  127.0.0.1:60872 ──→ VM 내부:32400                              │
│                                                                │
│  ┌─ Docker VM (minikube) ─────────────────────────────────┐    │
│  │                                                         │    │
│  │  :32400 (NodePort)                                      │    │
│  │     │                                                   │    │
│  │     ▼                                                   │    │
│  │  Service (ClusterIP 10.104.32.205:80)                   │    │
│  │     │                                                   │    │
│  │     ▼                                                   │    │
│  │  Pod (nginx) :80                                        │    │
│  │     │                                                   │    │
│  │     ▼                                                   │    │
│  │  "Welcome to nginx!" HTML 응답                          │    │
│  │                                                         │    │
│  └─────────────────────────────────────────────────────────┘    │
│                                                                │
│  브라우저에 Nginx 기본 페이지 표시                                │
└────────────────────────────────────────────────────────────────┘
```

##### 4) NodePort(32400)와 minikube --url 포트(60872)가 다른 이유

```
kubectl get svc nginx-apop
PORT(S): 80:32400/TCP        ← NodePort는 32400

minikube service nginx-apop --url
http://127.0.0.1:60872       ← 실제 접속 포트는 60872   왜 다를까?
```

macOS Docker 드라이버 환경에서는 minikube가 **Docker VM 안에서** 동작한다. VM 내부의 32400 포트는 macOS에서 직접 보이지 않는다.

```
macOS에서 localhost:32400 접속 시도
     │
     ✗  macOS의 32400번 포트에는 아무것도 없음
        32400은 Docker VM "안"에서만 열려있음
        macOS → VM 사이에 네트워크 벽이 있음
```

그래서 `minikube service --url`이 **별도의 포트 포워딩 터널**을 만든다:

```
┌─ macOS ──────────────────────────────────────────────┐
│                                                       │
│  minikube가 비어있는 포트(60872)를 랜덤으로 골라서      │
│  포트 포워딩 터널을 생성                                │
│                                                       │
│  브라우저 → 127.0.0.1:60872                            │
│                  │                                    │
│                  │  포트 포워딩 (minikube가 관리)        │
│                  ▼                                    │
│  ┌─ Docker VM ──────────────────────────────────┐     │
│  │  :32400 (NodePort) ← 여기서 실제 NodePort 사용  │     │
│  │       │                                       │     │
│  │       ▼                                       │     │
│  │  Service :80 → Pod :80 → nginx 응답           │     │
│  └───────────────────────────────────────────────┘     │
└───────────────────────────────────────────────────────┘
```

| 포트 | 누가 만들었나 | 역할 |
|------|-------------|------|
| **80** | nginx 컨테이너 | 앱이 리스닝하는 포트 |
| **32400** | k8s가 자동 할당 | NodePort (VM 안에서 열린 포트, 30000~32767 범위) |
| **60872** | minikube가 임의 할당 | macOS → VM으로 연결해주는 포트 포워딩 (매번 바뀜) |

> **리눅스에서는?** Docker가 VM 없이 직접 실행되므로 `localhost:32400`으로 바로 접속 가능. `minikube service --url`이 필요 없다.

##### 5) YAML 파일(2.5)과 kubectl 명령(2.4) 비교

```
방법 1: kubectl 명령어 (2.4)              방법 2: YAML 파일 (2.5)
──────────────────────────              ─────────────────────────

kubectl create deployment               kubectl apply -f nginx-app.yaml
  nginx-apop                             │
  --image nginx                          │  nginx-app.yaml 안에
  --port=80                              │  이미지, 포트, replicas 등
                                         │  모든 설정이 선언되어 있음
         │                               │
         ▼                               ▼
  ┌─ Deployment ─┐                ┌─ Deployment ─┐
  │ nginx-apop    │                │ nginx-app     │
  │ replicas: 1   │                │ replicas: 1   │
  └───┬───────────┘                └───┬───────────┘
      │                                │
      ▼                                ▼
  ┌─ ReplicaSet ─┐                ┌─ ReplicaSet ─┐
  └───┬───────────┘                └───┬───────────┘
      │                                │
      ▼                                ▼
  ┌─ Pod ────────┐                ┌─ Pod ────────┐
  │ nginx:latest  │                │ nginx:latest  │
  │ port:80       │                │ port:80       │
  └───────────────┘                └───────────────┘

차이점:
 • 명령어 방식: 빠르지만 설정이 흩어짐, 재현 어려움
 • YAML 방식:  파일로 관리, Git 버전관리 가능, 팀 공유 용이
 • 실무에서는 YAML 방식을 표준으로 사용
```

### 2.6 실습: Pod 관리

```bash
# 네임스페이스 생성
# → 리소스를 논리적으로 격리하기 위해 별도의 네임스페이스를 만든다
# → 기본 네임스페이스(default)와 분리하여 실습 리소스를 관리할 수 있다
kubectl create namespace k8s-practice
```

`nginx-pod.yaml`:

```yaml
apiVersion: v1          # 사용할 Kubernetes API 버전 (Pod는 핵심 리소스이므로 v1)
kind: Pod               # 리소스 종류: Pod (컨테이너를 실행하는 최소 배포 단위)
metadata:               # Pod의 메타데이터 (이름, 네임스페이스, 라벨 등)
  name: nginx-pod       # Pod의 고유 이름 (같은 네임스페이스 내에서 유일해야 함)
  namespace: k8s-practice  # 이 Pod가 배치될 네임스페이스 (위에서 생성한 실습용 NS)
spec:                   # Pod의 실행 사양 정의
  containers:           # Pod 안에서 실행할 컨테이너 목록 (1개 이상 가능)
  - name: nginx         # 컨테이너 이름 (Pod 내에서 식별용, 로그 조회 시 사용)
    image: nginx:latest # 사용할 Docker 이미지 (Docker Hub의 nginx 최신 버전)
    ports:              # 컨테이너가 노출하는 포트 목록
    - containerPort: 80 # nginx가 리슨하는 포트 (컨테이너 내부 포트)
                        # ※ 이 설정은 문서화 목적이며, 실제 네트워크 접근은 Service가 담당
```

> **Deployment와의 차이점**: 이 YAML은 `kind: Pod`로 Pod를 직접 생성한다.
> Deployment(2.5, 2.7)와 달리 ReplicaSet이 없으므로 **자동 복구(Self-healing)와 스케일링이 불가능**하다.
> Pod가 삭제되거나 노드가 장애를 겪으면 자동으로 다시 생성되지 않는다.

```bash
# Pod 생성 (선언적 방식)
# → YAML 파일에 정의된 상태를 클러스터에 적용한다
# → apply는 멱등성(idempotent)이 있어 여러 번 실행해도 안전하다
kubectl apply -f nginx-pod.yaml

# 상태 확인 - Pod 목록 조회
# → k8s-practice 네임스페이스의 모든 Pod 상태를 확인한다
# → STATUS가 Running이면 정상, Pending/CrashLoopBackOff이면 문제 발생
kubectl get pods -n k8s-practice

# 상태 확인 - Pod 상세 정보
# → Pod의 이벤트, 컨테이너 상태, IP, 노드 배치 정보 등을 상세히 본다
# → 문제 발생 시 Events 섹션에서 원인을 파악할 수 있다
kubectl describe pod nginx-pod -n k8s-practice

# 로그 확인
# → 컨테이너의 stdout/stderr 출력을 확인한다
# → nginx의 경우 접속 로그와 에러 로그를 볼 수 있다
kubectl logs nginx-pod -n k8s-practice

# Pod 내부 접속
# → 컨테이너 내부에 bash 쉘로 접속한다 (디버깅용)
# → -it: 인터랙티브 터미널 모드 (-i: stdin 유지, -t: TTY 할당)
# → --: kubectl 옵션과 컨테이너 명령어를 구분하는 구분자
# → /bin/bash: 컨테이너 안에서 실행할 명령어
kubectl exec -it nginx-pod -n k8s-practice -- /bin/bash

# Pod 삭제
# → 해당 Pod를 완전히 제거한다
# → ⚠️ Pod를 직접 생성했으므로 삭제하면 다시 생성되지 않는다
# → (Deployment로 생성한 Pod는 삭제해도 자동으로 재생성됨)
kubectl delete pod nginx-pod -n k8s-practice
```

#### Pod 관리 실습 구조도

```
┌─────────────────────────────────────────────────────────────────────┐
│                        실습 흐름 전체도                              │
└─────────────────────────────────────────────────────────────────────┘

1) 네임스페이스 생성
   ┌──────────────────────────────────────────────────┐
   │              Kubernetes Cluster                   │
   │                                                   │
   │  ┌─────────────┐    ┌──────────────────────────┐ │
   │  │  default NS  │    │  k8s-practice NS (NEW)   │ │
   │  │  (기본)      │    │  (실습용 격리 공간)       │ │
   │  └─────────────┘    └──────────────────────────┘ │
   └──────────────────────────────────────────────────┘

2) Pod 생성 흐름 (kubectl apply)
   ┌──────────┐    ┌────────────┐    ┌──────────────┐    ┌────────────┐
   │  사용자   │───→│ API Server │───→│  Scheduler   │───→│   kubelet  │
   │ (kubectl) │    │            │    │ (노드 선택)   │    │ (Pod 실행) │
   └──────────┘    └────────────┘    └──────────────┘    └─────┬──────┘
                                                               │
                                                               ▼
                                                    ┌──────────────────┐
                                                    │   Worker Node    │
                                                    │  ┌────────────┐  │
                                                    │  │  nginx-pod │  │
                                                    │  │ ┌────────┐ │  │
                                                    │  │ │ nginx  │ │  │
                                                    │  │ │ :80    │ │  │
                                                    │  │ └────────┘ │  │
                                                    │  └────────────┘  │
                                                    └──────────────────┘

3) Pod vs Deployment 비교
   ┌─────────────────────────┐    ┌─────────────────────────────────────┐
   │  Pod 직접 생성 (2.6)    │    │  Deployment로 생성 (2.5, 2.7)       │
   │                         │    │                                     │
   │  kubectl apply           │    │  kubectl apply                      │
   │       ↓                 │    │       ↓                             │
   │  ┌──────────┐           │    │  ┌─────────────┐                    │
   │  │   Pod    │           │    │  │ Deployment  │                    │
   │  │ nginx-pod│           │    │  │     ↓       │                    │
   │  └──────────┘           │    │  │ ReplicaSet  │                    │
   │                         │    │  │     ↓       │                    │
   │  삭제 → 영구 삭제 ❌     │    │  │ Pod  Pod  Pod│                    │
   │  장애 → 복구 안됨 ❌     │    │  └─────────────┘                    │
   │  스케일링 → 불가 ❌      │    │                                     │
   │                         │    │  삭제 → 자동 재생성 ✅               │
   │                         │    │  장애 → 자동 복구 ✅                 │
   │                         │    │  스케일링 → replicas 변경 ✅         │
   └─────────────────────────┘    └─────────────────────────────────────┘

4) 디버깅 명령어 흐름
   ┌──────────────────────────────────────────────────────────────────┐
   │                                                                  │
   │  kubectl get pods        → Pod 목록 + 상태 (Running/Pending)     │
   │       │                                                          │
   │       ▼ (문제 발견 시)                                            │
   │  kubectl describe pod    → 상세 정보 + Events (원인 파악)         │
   │       │                                                          │
   │       ▼ (로그 확인 필요 시)                                       │
   │  kubectl logs            → 컨테이너 stdout/stderr 출력            │
   │       │                                                          │
   │       ▼ (내부 조사 필요 시)                                       │
   │  kubectl exec -it        → 컨테이너 쉘 접속 (파일, 프로세스 확인) │
   │                                                                  │
   └──────────────────────────────────────────────────────────────────┘
```

### 2.7 실습: Deployment 생성 및 스케일링

`nginx-deployment.yaml`:

```yaml
apiVersion: apps/v1          # Deployment는 apps 그룹에 속하므로 apps/v1 사용
                              # (Pod는 v1이지만, Deployment/ReplicaSet 등은 apps/v1)
kind: Deployment              # 리소스 종류: Deployment
                              # → Pod를 직접 만들지 않고, ReplicaSet을 통해 Pod를 관리한다
                              # → 롤링 업데이트, 롤백, 스케일링 등 운영 기능을 제공한다
metadata:                     # Deployment의 메타데이터
  name: nginx-deployment      # Deployment 이름 (이 이름으로 조회/수정/삭제한다)
  namespace: k8s-practice     # 배치할 네임스페이스 (2.6에서 생성한 실습용 NS)
spec:                         # Deployment의 원하는 상태(Desired State) 정의
  replicas: 2                 # 유지할 Pod 개수 → 항상 2개의 Pod가 실행되도록 보장
                              # → Pod가 죽으면 자동으로 새 Pod를 생성하여 2개를 유지한다
  selector:                   # 이 Deployment가 관리할 Pod를 찾는 기준
    matchLabels:              # 라벨 셀렉터: 아래 라벨과 일치하는 Pod만 관리 대상
      app: nginx              # "app=nginx" 라벨이 붙은 Pod를 이 Deployment가 관리한다
  template:                   # Pod 템플릿: 새 Pod를 만들 때 사용하는 설계도
    metadata:                 # 생성될 Pod에 붙일 메타데이터
      labels:                 # Pod에 부여할 라벨
        app: nginx            # ※ 반드시 selector.matchLabels와 일치해야 한다!
                              # → 불일치 시 Deployment가 자신의 Pod를 찾지 못해 오류 발생
    spec:                     # Pod 내부 사양 (2.6의 Pod spec과 동일한 구조)
      containers:             # 컨테이너 목록
      - name: nginx           # 컨테이너 이름
        image: nginx:latest   # 사용할 이미지
        ports:                # 노출 포트
        - containerPort: 80   # nginx가 리슨하는 포트
```

> **selector와 labels의 관계**: `selector.matchLabels`는 Deployment가 "내 Pod는 어떤 라벨을 가진 것인가?"를 정의하고, `template.metadata.labels`는 실제 Pod에 붙는 라벨이다. 이 둘이 일치해야 Deployment → ReplicaSet → Pod의 관리 체인이 정상 동작한다.

```bash
# ──────────────────────────────────────────────
# 1. 배포
# ──────────────────────────────────────────────
# → YAML에 선언된 Desired State를 클러스터에 적용한다
# → Deployment → ReplicaSet → Pod 2개가 순서대로 생성된다
kubectl apply -f nginx-deployment.yaml

# ──────────────────────────────────────────────
# 2. 상태 확인
# ──────────────────────────────────────────────
# → Deployment의 READY, UP-TO-DATE, AVAILABLE 상태를 확인한다
# → READY: 2/2 이면 원하는 2개 중 2개가 정상 실행 중
kubectl get deployments -n k8s-practice

# → Deployment 상세 정보: ReplicaSet 이름, 이벤트, 조건(Conditions) 확인
# → Conditions에서 Available=True, Progressing=True 확인
kubectl describe deployment nginx-deployment -n k8s-practice

# ──────────────────────────────────────────────
# 3. 스케일링 (replicas 조정)
# ──────────────────────────────────────────────
# → 실행 중인 Pod 개수를 2개 → 4개로 증가시킨다
# → Deployment가 ReplicaSet의 replicas를 4로 변경 → 추가 Pod 2개 자동 생성
# → 스케일 다운도 가능: --replicas=1 로 줄이면 나머지 Pod가 종료된다
kubectl scale deployment nginx-deployment --replicas=4 -n k8s-practice

# ──────────────────────────────────────────────
# 4. 이미지 업데이트 (롤링 업데이트)
# ──────────────────────────────────────────────
# → nginx 이미지를 latest → 1.19.0 으로 변경한다
# → Deployment가 새 ReplicaSet을 생성하고, 기존 Pod를 점진적으로 교체한다
# → "nginx"는 containers[].name과 일치해야 한다 (어떤 컨테이너를 업데이트할지 지정)
# → 서비스 중단 없이 하나씩 교체하는 것이 "롤링 업데이트" 전략이다
kubectl set image deployment/nginx-deployment nginx=nginx:1.19.0 -n k8s-practice

# ──────────────────────────────────────────────
# 5. 업데이트 상태 확인
# ──────────────────────────────────────────────
# → 롤링 업데이트가 완료될 때까지 실시간으로 진행 상황을 표시한다
# → "successfully rolled out" 메시지가 나오면 업데이트 완료
kubectl rollout status deployment/nginx-deployment -n k8s-practice

# ──────────────────────────────────────────────
# 6. 롤백
# ──────────────────────────────────────────────
# → 이전 버전(latest)으로 되돌린다
# → Deployment는 이전 ReplicaSet을 보존하고 있으므로 즉시 롤백 가능
# → 특정 버전으로 롤백: kubectl rollout undo --to-revision=N
kubectl rollout undo deployment nginx-deployment -n k8s-practice

# ──────────────────────────────────────────────
# 7. 삭제
# ──────────────────────────────────────────────
# → Deployment를 삭제하면 하위 ReplicaSet과 모든 Pod도 함께 삭제된다
# → 계층 구조: Deployment 삭제 → ReplicaSet 삭제 → Pod 삭제 (cascade)
kubectl delete deployment nginx-deployment -n k8s-practice
```

#### Deployment 스케일링 및 업데이트 구조도

```
1) Deployment 리소스 계층 구조
   ┌──────────────────────────────────────────────────────────────┐
   │                     nginx-deployment                         │
   │                      (Deployment)                            │
   │                          │                                   │
   │                          ▼                                   │
   │               ┌──────────────────┐                           │
   │               │   ReplicaSet     │                           │
   │               │  (replicas: 2)   │                           │
   │               └────────┬─────────┘                           │
   │                   ┌────┴────┐                                │
   │                   ▼         ▼                                │
   │            ┌──────────┐ ┌──────────┐                         │
   │            │  Pod #1  │ │  Pod #2  │                         │
   │            │  nginx   │ │  nginx   │                         │
   │            │  :80     │ │  :80     │                         │
   │            └──────────┘ └──────────┘                         │
   │                                                              │
   │  ※ selector(app=nginx) ←→ labels(app=nginx) 로 연결         │
   └──────────────────────────────────────────────────────────────┘

2) 스케일링 (replicas: 2 → 4)
   ┌──────────────────────────────────────────────────────────────┐
   │  kubectl scale --replicas=4                                  │
   │       │                                                      │
   │       ▼                                                      │
   │  Deployment (replicas: 2 → 4)                                │
   │       │                                                      │
   │       ▼                                                      │
   │  ReplicaSet (현재 Pod 2개 → 목표 4개 → 2개 추가 생성)          │
   │       │                                                      │
   │       ▼                                                      │
   │  ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐                │
   │  │ Pod #1 │ │ Pod #2 │ │ Pod #3 │ │ Pod #4 │                │
   │  │(기존)  │ │(기존)  │ │(신규)  │ │(신규)  │                │
   │  └────────┘ └────────┘ └────────┘ └────────┘                │
   └──────────────────────────────────────────────────────────────┘

3) 롤링 업데이트 (nginx:latest → nginx:1.19.0)
   ┌──────────────────────────────────────────────────────────────┐
   │  kubectl set image ... nginx=nginx:1.19.0                    │
   │                                                              │
   │  단계 1: 새 ReplicaSet 생성                                   │
   │  ┌─────────────────────┐    ┌─────────────────────┐          │
   │  │ ReplicaSet (OLD)    │    │ ReplicaSet (NEW)    │          │
   │  │ image: nginx:latest │    │ image: nginx:1.19.0 │          │
   │  │ Pod #1  Pod #2      │    │ (비어있음)           │          │
   │  └─────────────────────┘    └─────────────────────┘          │
   │                                                              │
   │  단계 2: 점진적 교체 (하나씩)                                  │
   │  ┌─────────────────────┐    ┌─────────────────────┐          │
   │  │ ReplicaSet (OLD)    │    │ ReplicaSet (NEW)    │          │
   │  │ Pod #1 (종료 중...)  │    │ Pod #3 (시작!)      │          │
   │  │ Pod #2 (실행 중)     │    │                     │          │
   │  └─────────────────────┘    └─────────────────────┘          │
   │                                                              │
   │  단계 3: 교체 완료                                            │
   │  ┌─────────────────────┐    ┌─────────────────────┐          │
   │  │ ReplicaSet (OLD)    │    │ ReplicaSet (NEW)    │          │
   │  │ (Pod 0개, 보존됨)   │    │ Pod #3  Pod #4      │          │
   │  │ ※ 롤백용으로 유지    │    │ nginx:1.19.0        │          │
   │  └─────────────────────┘    └─────────────────────┘          │
   └──────────────────────────────────────────────────────────────┘

4) 롤백 (undo)
   ┌──────────────────────────────────────────────────────────────┐
   │  kubectl rollout undo                                        │
   │       │                                                      │
   │       ▼                                                      │
   │  이전 ReplicaSet(OLD)을 다시 활성화                            │
   │                                                              │
   │  ┌─────────────────────┐    ┌─────────────────────┐          │
   │  │ ReplicaSet (OLD)    │    │ ReplicaSet (NEW)    │          │
   │  │ image: nginx:latest │    │ image: nginx:1.19.0 │          │
   │  │ Pod #5  Pod #6      │    │ (Pod 0개, 보존됨)   │          │
   │  │ ← 다시 활성!        │    │                     │          │
   │  └─────────────────────┘    └─────────────────────┘          │
   │                                                              │
   │  ※ Deployment는 모든 ReplicaSet 히스토리를 보존한다            │
   │  ※ --to-revision=N 으로 특정 버전으로 롤백도 가능              │
   └──────────────────────────────────────────────────────────────┘

5) 삭제 시 Cascade (연쇄 삭제)
   ┌──────────────────────────────────────────────────────────────┐
   │  kubectl delete deployment nginx-deployment                  │
   │       │                                                      │
   │       ▼                                                      │
   │  Deployment 삭제                                              │
   │       │                                                      │
   │       ▼ (자동)                                                │
   │  ReplicaSet 삭제 (OLD + NEW 모두)                             │
   │       │                                                      │
   │       ▼ (자동)                                                │
   │  Pod 전부 삭제                                                │
   │                                                              │
   │  ※ Deployment를 삭제하면 하위 모든 리소스가 자동 정리된다       │
   │  ※ 반대로, Pod만 삭제하면 ReplicaSet이 즉시 새 Pod를 생성한다  │
   └──────────────────────────────────────────────────────────────┘
```

### 2.8 핵심 정리: k8s 리소스 관계

```
Deployment → ReplicaSet → Pod  (컨트롤러 체인)
Service → Endpoints → Pod     (트래픽 진입 경로)
ConfigMap / Secret / Volume → Pod  (외부 데이터 의존성)
```

- **Deployment**: "어떻게 운영할지" 선언
- **ReplicaSet**: "몇 개를 유지할지" 보장
- **Pod**: "실제 실행되는 단위"
- **Service**: "Pod에 접근하는 길" (라벨 기반, Pod IP 변경에 무관)
- **ConfigMap/Secret/Volume**: "Pod이 외부에서 가져오는 데이터"

---

## 3일차. k8s Service 및 Ingress 컨트롤러 실습

### 3.1 kubelet 프로브(Probe)를 통한 컨테이너 진단

kubelet이 컨테이너 상태를 확인하는 진단 도구.

#### Liveness Probe

- 컨테이너가 **실행 중인지** 판단
- 실패 시 kubelet이 컨테이너를 **자동 재시작**
- 방법: HTTP GET, TCP 소켓, 커스텀 명령

#### Readiness Probe

- 컨테이너가 **트래픽을 받을 준비가 됐는지** 확인
- 실패 시 Service의 **Endpoints에서 제외** (트래픽 중단)
- 초기 데이터 로딩, 설정 과정 완료 확인에 유용

#### 두 Probe의 협력

| Probe | Service에 미치는 영향 | 시나리오 |
|-------|----------------------|----------|
| **Readiness** | 실패 → 즉시 트래픽 중단 (Endpoints에서 제외) | 앱 시작 중, 일시적 과부하 |
| **Liveness** | 실패 → 컨테이너 재시작 | 데드락, 메모리 누수 |

둘 다 설정해야 완전한 자동 복구:
- Readiness만: 죽어도 트래픽만 안 받고 영원히 멈춤
- Liveness만: 시작 중인 컨테이너에 트래픽 유입 → 에러
- **둘 다**: 시작 중 트래픽 차단(Readiness) + 죽으면 재시작(Liveness)

#### Probe가 Service에 미치는 영향 흐름

```
요청 → Service → Endpoints (kubelet Probe 결과로 실시간 갱신) → Ready Pod만 트래픽 수신
```

```yaml
# ─── Readiness Probe ─────────────────────────────────────────────
# "이 컨테이너가 트래픽을 받을 준비가 됐는가?"를 주기적으로 확인
# → 실패 시: Service의 Endpoints 목록에서 제거 → 트래픽이 이 Pod로 오지 않음
# → 성공 시: Endpoints에 다시 등록 → 트래픽 수신 재개
readinessProbe:
  httpGet:              # 진단 방식: HTTP GET 요청을 보내서 확인
    path: /             # 요청 경로 (nginx 기본 페이지)
    port: 80            # 요청 포트 (containerPort와 일치)
                        # → HTTP 200~399 응답이면 성공, 그 외는 실패로 판단
  initialDelaySeconds: 5  # 컨테이너 시작 후 5초 뒤에 첫 번째 검사 시작
                          # → 앱이 초기화되기 전에 검사하면 불필요한 실패가 발생하므로 대기
  periodSeconds: 5        # 이후 5초마다 반복 검사
                          # → 짧을수록 빠르게 감지하지만 kubelet 부하 증가

# ─── Liveness Probe ──────────────────────────────────────────────
# "이 컨테이너가 아직 살아있는가?"를 주기적으로 확인
# → 실패 시: kubelet이 컨테이너를 강제 재시작 (Pod는 유지, 컨테이너만 재시작)
# → 데드락, 무한루프, 메모리 누수 등 응답 불능 상태를 자동 복구
livenessProbe:
  httpGet:              # 진단 방식: Readiness와 동일하게 HTTP GET 사용
    path: /             # 동일 경로로 검사 (실제 운영에서는 /healthz 같은 전용 경로 권장)
    port: 80            # 동일 포트
  initialDelaySeconds: 15 # 컨테이너 시작 후 15초 뒤에 첫 검사
                          # ※ Readiness(5초)보다 길게 설정하는 이유:
                          #   → Liveness 실패 = 컨테이너 재시작 (강력한 조치)
                          #   → 앱 시작 중 Liveness가 먼저 실패하면 무한 재시작 루프에 빠짐
                          #   → 따라서 앱이 충분히 뜰 시간을 확보해야 한다
  periodSeconds: 20       # 20초마다 반복 검사
                          # ※ Readiness(5초)보다 길게 설정하는 이유:
                          #   → Liveness는 "죽었는지" 확인이므로 자주 검사할 필요가 적다
                          #   → 너무 자주 검사하면 일시적 부하에도 재시작되는 위험
```

> **initialDelaySeconds 설정 팁**:
> - Readiness: 앱이 최소한으로 요청을 받을 수 있는 시간 (짧게)
> - Liveness: 앱이 완전히 시작되는 최대 시간 (넉넉하게)
> - **Liveness의 initialDelaySeconds < 앱 시작 시간** 이면 무한 재시작 루프에 빠지므로 주의

> **다른 Probe 진단 방식**:
> - `httpGet`: HTTP 상태코드로 판단 (웹 서버, REST API에 적합)
> - `tcpSocket`: TCP 연결 가능 여부로 판단 (DB, Redis 등 HTTP 없는 서비스)
> - `exec.command`: 커스텀 명령어 실행 후 종료코드로 판단 (파일 존재 확인, 프로세스 체크 등)

### 3.2 k8s Service

- 여러 파드에 접근할 수 있는 **하나의 고정 IP** 제공 (로드밸런서 역할)
- 파드 IP는 변경되지만 Service IP는 고정

#### Service가 필요한 이유

```
문제 상황: Pod IP는 불안정하다
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  Pod가 재시작되면 IP가 변경된다:                                  │
│                                                                  │
│  ┌──────────┐ 장애/재시작  ┌──────────┐                          │
│  │  Pod #1  │ ──────────→ │  Pod #1' │                          │
│  │ 10.1.0.5 │   (삭제)     │ 10.1.0.9 │  ← IP가 바뀜!           │
│  └──────────┘              └──────────┘                          │
│                                                                  │
│  → 클라이언트가 IP를 직접 사용하면 연결이 끊어진다                 │
│  → 여러 Pod에 트래픽을 분산할 방법도 없다                         │
│                                                                  │
│                                                                  │
│  해결: Service가 고정 IP + 로드밸런싱을 제공                      │
│                                                                  │
│  ┌──────────────┐         ┌──────────┐                           │
│  │   Service    │ ──────→ │  Pod #1  │  IP 변경돼도              │
│  │  10.96.0.10  │ ──────→ │  Pod #2  │  Service IP는             │
│  │  (고정 IP)   │ ──────→ │  Pod #3  │  변하지 않는다            │
│  └──────────────┘         └──────────┘                           │
│        ↑                                                         │
│   클라이언트는 항상 이 IP로 접근                                  │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

#### Service의 동작 원리: Label Selector

```
Service는 "label"로 Pod를 찾는다
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  Service (selector: app=nginx)                                   │
│       │                                                          │
│       │  "app=nginx 라벨이 붙은 Pod를 찾아서 연결"                │
│       │                                                          │
│       ├──→ Pod A (labels: app=nginx)  ✅ 연결됨                  │
│       ├──→ Pod B (labels: app=nginx)  ✅ 연결됨                  │
│       └──✗ Pod C (labels: app=redis)  ❌ 라벨 불일치 → 무시      │
│                                                                  │
│                                                                  │
│  내부적으로 Endpoints 객체가 자동 생성됨:                         │
│  ┌────────────────────────────────┐                              │
│  │ Endpoints: clusterip-service   │                              │
│  │   - 10.1.0.5:80 (Pod A)       │                              │
│  │   - 10.1.0.6:80 (Pod B)       │  ← Pod가 추가/삭제되면       │
│  │                                │     자동으로 갱신된다         │
│  └────────────────────────────────┘                              │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

#### Service 타입

| 타입 | 접근 범위 | 사용 사례 |
|------|----------|----------|
| **ClusterIP** (기본) | 클러스터 내부만 | 내부 컴포넌트 간 통신, DB 접근, 내부 API |
| **NodePort** | 클러스터 외부 가능 | 개발/테스트 환경, 소규모 운영 |
| **LoadBalancer** | 외부 로드밸런서 연동 | 인터넷 노출 앱, 자동 스케일링, 고가용성 |

#### Service 타입별 접근 구조

```
┌──────────────────────────────────────────────────────────────────┐
│                  3가지 Service 타입 비교                          │
└──────────────────────────────────────────────────────────────────┘

1) ClusterIP (기본) — 클러스터 내부에서만 접근 가능
   ┌─────────────────────────────────────────────┐
   │            Kubernetes Cluster                │
   │                                              │
   │  ┌────────┐    ┌───────────┐    ┌────────┐  │
   │  │ 다른   │───→│ Service   │───→│  Pod   │  │
   │  │ Pod    │    │ ClusterIP │───→│  Pod   │  │
   │  │(내부)  │    │ 10.96.x.x│    │  Pod   │  │
   │  └────────┘    └───────────┘    └────────┘  │
   │                                              │
   └─────────────────────────────────────────────┘
   외부 ✗ 접근 불가

2) NodePort — 노드의 고정 포트(30000-32767)로 외부 접근
   ┌─────────────────────────────────────────────┐
   │            Kubernetes Cluster                │
   │                                              │
   │  ┌──────────┐  ┌───────────┐    ┌────────┐  │
   │  │  Node    │  │ Service   │───→│  Pod   │  │
   │  │ :30080   │─→│ NodePort  │───→│  Pod   │  │
   │  │          │  │           │    │  Pod   │  │
   │  └──────────┘  └───────────┘    └────────┘  │
   │       ↑                                      │
   └───────┼──────────────────────────────────────┘
           │
      외부 사용자 (NodeIP:30080)

3) LoadBalancer — 클라우드 로드밸런서 자동 프로비저닝
   ┌──────────────┐
   │ Cloud LB     │  ← 클라우드 제공자가 자동 생성
   │ (공인 IP)    │     (AWS ELB, GCP GLB 등)
   └──────┬───────┘
          │
   ┌──────┼──────────────────────────────────────┐
   │      ▼         Kubernetes Cluster            │
   │  ┌──────────┐  ┌───────────┐    ┌────────┐  │
   │  │  Node    │  │ Service   │───→│  Pod   │  │
   │  │ :30xxx   │─→│ LoadBal.  │───→│  Pod   │  │
   │  │          │  │           │    │  Pod   │  │
   │  └──────────┘  └───────────┘    └────────┘  │
   └─────────────────────────────────────────────┘
   ※ LoadBalancer = NodePort + ClusterIP + 외부 LB (3개를 모두 포함)
```

#### Service의 3가지 포트 개념

```
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  외부/내부 클라이언트                                             │
│       │                                                          │
│       ▼ port: 80                                                 │
│  ┌──────────────┐                                                │
│  │   Service    │  port: 80        → Service가 받는 포트          │
│  │              │  targetPort: 80  → Pod(컨테이너)로 전달하는 포트 │
│  │              │  nodePort: 30080 → 노드에서 외부로 여는 포트     │
│  └──────┬───────┘                   (NodePort 타입만 해당)        │
│         │                                                        │
│         ▼ targetPort: 80                                         │
│  ┌──────────────┐                                                │
│  │  Pod         │                                                │
│  │  nginx :80   │  ← containerPort: 80                           │
│  └──────────────┘                                                │
│                                                                  │
│  ※ port ≠ targetPort 가능: Service는 8080으로 받고 Pod는 80으로   │
│    전달하는 것도 가능 (포트 변환 역할)                             │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

### 3.3 실습: ClusterIP Service

`service/clusterip.yaml`:

```yaml
apiVersion: v1                  # Service는 핵심 리소스이므로 v1
kind: Service                   # 리소스 종류: Service (Pod에 대한 네트워크 접근점)
metadata:
  name: clusterip-service       # Service 이름 (DNS로도 사용됨: clusterip-service.default.svc)
spec:
  type: ClusterIP               # Service 타입: ClusterIP (기본값)
                                # → 클러스터 내부에서만 접근 가능한 가상 IP를 할당받는다
                                # → type을 생략해도 기본값이 ClusterIP이다
  selector:                     # 이 Service가 트래픽을 전달할 Pod를 찾는 기준
    app: nginx-for-svc          # "app=nginx-for-svc" 라벨이 붙은 Pod로 트래픽을 전달
                                # → Deployment가 만든 Pod의 라벨과 반드시 일치해야 한다
  ports:                        # 포트 매핑 설정
  - protocol: TCP               # 프로토콜 (TCP가 기본값, UDP도 가능)
    port: 80                    # Service가 받는 포트 (클러스터 내부에서 이 포트로 접근)
    targetPort: 80              # Pod(컨테이너)로 전달하는 포트 (nginx의 containerPort)
                                # → port와 targetPort가 같으면 targetPort 생략 가능
```

```bash
# Pod 생성 (테스트용 Deployment)
# → nginx 이미지로 Pod 2개를 생성한다
# → 이 Deployment가 만드는 Pod에 자동으로 "app=nginx-for-svc" 라벨이 붙는다
# → 이 라벨이 위 Service의 selector와 일치해야 트래픽이 전달된다
kubectl create deployment nginx-for-svc --image=nginx --replicas=2 --port=80

# Service 적용
# → ClusterIP 타입의 Service를 생성한다
# → 클러스터가 자동으로 가상 IP(예: 10.96.x.x)를 할당한다
kubectl apply -f clusterip.yaml

# 확인 - Service 목록
# → CLUSTER-IP에 할당된 가상 IP를 확인한다
kubectl get svc

# 확인 - Pod 목록 (IP 포함)
# → -o wide: Pod IP, 배치된 노드 등 추가 정보를 표시한다
# → 이 Pod IP들이 Service의 Endpoints에 등록되어 있다
kubectl get pods -o wide

# 확인 - Service 상세 정보
# → Endpoints 항목에서 트래픽이 전달될 Pod IP:Port 목록을 확인한다
# → Endpoints가 비어있으면 selector와 Pod 라벨이 불일치하는 것
kubectl describe service clusterip-service

# 클러스터 내부에서 접근 테스트
# → nicolaka/netshoot: curl, dig 등 네트워크 도구가 포함된 디버깅용 이미지
# → ClusterIP는 외부에서 접근 불가하므로, 클러스터 내부에 Pod를 띄워서 테스트
# → testnet Pod 내부에서 curl <ClusterIP주소>로 nginx 응답을 확인한다
kubectl run -it --image nicolaka/netshoot testnet -- bash
# testnet 내부에서:
curl <ClusterIP 주소>
```

#### ClusterIP 접근 테스트 흐름도

```
┌──────────────────────────────────────────────────────────────────┐
│                    Kubernetes Cluster                             │
│                                                                  │
│  ┌──────────────┐     ┌─────────────────┐     ┌──────────────┐  │
│  │  testnet Pod │     │ clusterip-svc   │     │ nginx Pod #1 │  │
│  │  (netshoot)  │────→│ 10.96.x.x:80   │────→│ 10.1.0.5:80  │  │
│  │              │     │                 │     └──────────────┘  │
│  │ curl 10.96.. │     │ selector:       │     ┌──────────────┐  │
│  └──────────────┘     │  app=nginx-     │────→│ nginx Pod #2 │  │
│                       │  for-svc        │     │ 10.1.0.6:80  │  │
│                       └─────────────────┘     └──────────────┘  │
│                                                                  │
│  ※ testnet → Service IP로 요청 → Service가 Pod 중 하나로 전달    │
│  ※ 외부에서는 ClusterIP(10.96.x.x)에 접근할 수 없다              │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

### 3.4 실습: NodePort Service

`service/nodeport.yaml`:

```yaml
apiVersion: v1                  # Service는 핵심 리소스이므로 v1
kind: Service                   # 리소스 종류: Service
metadata:
  name: nodeport-service        # Service 이름
spec:
  type: NodePort                # Service 타입: NodePort
                                # → ClusterIP 기능에 추가로, 모든 노드의 고정 포트를 열어
                                #   클러스터 외부에서도 접근 가능하게 한다
  selector:                     # 트래픽을 전달할 Pod 선택 기준
    app: nginx-for-svc          # 3.3에서 생성한 동일한 Deployment의 Pod를 사용
  ports:                        # 포트 매핑 설정
  - protocol: TCP               # 프로토콜
    port: 80                    # Service 내부 포트 (ClusterIP로 접근 시 사용)
    targetPort: 80              # Pod로 전달하는 포트
    nodePort: 30080             # 노드에서 외부로 여는 포트 (30000-32767 범위)
                                # → 생략하면 범위 내에서 랜덤 할당
                                # → 모든 노드에서 이 포트로 접근 가능
                                # → 외부 접근: <NodeIP>:30080
```

> **NodePort의 3중 포트 매핑**: 외부에서 `NodeIP:30080` 으로 접근 → Service가 `port:80`으로 수신 → Pod의 `targetPort:80`으로 전달

```bash
# NodePort Service 적용
# → 클러스터의 모든 노드에 30080 포트가 열린다
kubectl apply -f nodeport.yaml

# Service 확인
# → TYPE이 NodePort이고, PORT(S)에 80:30080/TCP 로 표시된다
# → 80 = Service 포트, 30080 = 노드에서 외부로 열린 포트
kubectl get svc

# Minikube에서 외부 접근 테스트
# → macOS에서 minikube는 Docker VM 안에서 실행되므로
#   NodeIP:30080으로 직접 접근이 불가능하다
# → minikube service --url 명령이 포트 포워딩을 설정해준다
# → 출력된 127.0.0.1:<포워딩포트> 로 브라우저에서 접근 가능
minikube service nodeport-service --url
```

#### NodePort 접근 흐름도

```
┌──────────────────────────────────────────────────────────────────┐
│                  NodePort 외부 접근 흐름                          │
└──────────────────────────────────────────────────────────────────┘

  macOS 브라우저
       │
       │ http://127.0.0.1:<포워딩포트>
       ▼
  ┌────────────────────┐  minikube service --url이
  │  포트 포워딩        │  자동으로 설정해주는 터널
  │  127.0.0.1:xxxxx   │
  └────────┬───────────┘
           │
           ▼
  ┌──────────────────────────────────────────────────┐
  │  Docker VM (minikube)                            │
  │                                                  │
  │  ┌─────────────┐                                 │
  │  │  Node       │                                 │
  │  │  :30080     │  ← nodePort                     │
  │  └──────┬──────┘                                 │
  │         │                                        │
  │         ▼                                        │
  │  ┌─────────────────┐     ┌──────────────┐        │
  │  │ nodeport-service│────→│ nginx Pod #1 │        │
  │  │ ClusterIP:80    │     │ :80          │        │
  │  │                 │────→┌──────────────┐        │
  │  │ selector:       │     │ nginx Pod #2 │        │
  │  │ app=nginx-for-  │     │ :80          │        │
  │  │ svc             │     └──────────────┘        │
  │  └─────────────────┘                             │
  │                                                  │
  └──────────────────────────────────────────────────┘

  ※ ClusterIP vs NodePort 차이 요약:
  ┌─────────────┬────────────────────────────────────┐
  │ ClusterIP   │ 클러스터 내부에서만 접근 가능        │
  │             │ testnet Pod → Service IP로 테스트    │
  ├─────────────┼────────────────────────────────────┤
  │ NodePort    │ 외부에서도 접근 가능                 │
  │             │ 브라우저 → NodeIP:30080 으로 테스트   │
  │             │ (minikube는 포트 포워딩 필요)        │
  └─────────────┴────────────────────────────────────┘
```

### 3.5 Ingress 컨트롤러

- 클러스터 외부에서 내부 파드로 **HTTP/HTTPS** 경로 관리
- URL 기반 라우팅, 가상 호스팅, SSL/TLS 종료 지원

#### Ingress가 필요한 이유

```
문제 상황: Service만으로 여러 앱을 외부에 노출하면?
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  앱마다 별도의 NodePort 또는 LoadBalancer가 필요하다:             │
│                                                                  │
│  주문 API  → NodePort :30001  (또는 LoadBalancer $$$)            │
│  상품 API  → NodePort :30002  (또는 LoadBalancer $$$)            │
│  유저 API  → NodePort :30003  (또는 LoadBalancer $$$)            │
│  관리 페이지 → NodePort :30004 (또는 LoadBalancer $$$)            │
│                                                                  │
│  → 포트 번호를 외워야 하고, 관리가 복잡해진다                     │
│  → LoadBalancer는 앱마다 공인IP + 비용이 발생한다                 │
│  → SSL 인증서도 앱마다 따로 설정해야 한다                         │
│                                                                  │
│                                                                  │
│  해결: Ingress가 하나의 진입점에서 URL로 분기                     │
│                                                                  │
│  ┌─────────────────────────────────┐                             │
│  │  Ingress (80/443 단일 진입점)    │                             │
│  │                                 │                             │
│  │  /orders  → 주문 API Service    │                             │
│  │  /products → 상품 API Service   │                             │
│  │  /users   → 유저 API Service    │                             │
│  │  /admin   → 관리 페이지 Service  │                             │
│  └─────────────────────────────────┘                             │
│                                                                  │
│  → 포트 하나(80/443)로 여러 앱을 운영                             │
│  → SSL 인증서 한 곳에서 관리                                      │
│  → 도메인/경로 기반의 직관적인 라우팅                              │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

#### Ingress vs Service 차이

| 방식 | 접근 방법 | 분기 기준 |
|------|----------|----------|
| NodePort/LoadBalancer Service | `IP:포트` | 포트 번호로 분기 |
| **Ingress** | `도메인/경로` | Host 헤더와 URL 경로로 분기 (같은 80/443 포트로 여러 도메인 운영) |

#### Ingress와 Service의 관계

```
┌──────────────────────────────────────────────────────────────────┐
│  Ingress는 Service를 대체하는 것이 아니라, 그 앞에 위치한다       │
│                                                                  │
│  외부 요청                                                       │
│     │                                                            │
│     ▼                                                            │
│  ┌─────────────────────┐                                         │
│  │  Ingress            │  ← L7 (HTTP/HTTPS 계층) 라우팅          │
│  │  "어떤 Service로    │     도메인, URL 경로, 헤더 기반          │
│  │   보낼지 결정"      │                                         │
│  └──────┬──────────────┘                                         │
│         │                                                        │
│    ┌────┴─────────┐                                              │
│    ▼               ▼                                             │
│  ┌──────────┐  ┌──────────┐                                      │
│  │ Service  │  │ Service  │  ← L4 (TCP 계층) 로드밸런싱           │
│  │ s1       │  │ s2       │     Pod에 트래픽 분산                  │
│  └────┬─────┘  └────┬─────┘                                      │
│       │              │                                            │
│    ┌──┴──┐       ┌──┴──┐                                         │
│    ▼     ▼       ▼     ▼                                         │
│  ┌───┐ ┌───┐  ┌───┐ ┌───┐                                       │
│  │Pod│ │Pod│  │Pod│ │Pod│                                        │
│  └───┘ └───┘  └───┘ └───┘                                       │
│                                                                  │
│  ※ Ingress = 교통 경찰 (어디로 가야 하는지 안내)                  │
│  ※ Service = 버스 (실제로 Pod까지 트래픽을 운반)                  │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

#### Ingress Controller

- Ingress 리소스의 규칙을 **실제로 구현하는 컴포넌트**
- Ingress는 설정, Controller는 실행 주체
- 공식: ingress-nginx (2025년 11월 은퇴 발표)
- 대안: Gateway API(신규 표준), Traefik, HAProxy Ingress, Istio Gateway, Cilium Ingress

```
Ingress 리소스 vs Ingress Controller
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  ┌──────────────────────┐    ┌──────────────────────┐            │
│  │  Ingress (리소스)     │    │  Ingress Controller   │           │
│  │                      │    │                       │           │
│  │  "설계도"             │    │  "실행하는 사람"       │           │
│  │                      │    │                       │           │
│  │  - host: foo.bar.com │───→│  ingress-nginx Pod    │           │
│  │    path: /foos1      │    │  (kube-system NS)     │           │
│  │    backend: s1       │    │                       │           │
│  │                      │    │  실제로 nginx.conf를   │           │
│  │  YAML로 규칙만 정의   │    │  생성하고 트래픽을     │           │
│  │                      │    │  라우팅한다            │           │
│  └──────────────────────┘    └──────────────────────┘            │
│                                                                  │
│  ※ Ingress 리소스만 만들고 Controller가 없으면 → 아무 일도 안 됨  │
│  ※ minikube addons enable ingress → Controller 자동 설치         │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

### 3.6 실습: Ingress 설정

```bash
# Ingress 컨트롤러 활성화
# → minikube에 ingress-nginx Controller Pod를 설치한다
# → 이 Pod가 Ingress 리소스의 규칙을 읽고 실제 라우팅을 수행한다
# → 설치 후 kube-system(또는 ingress-nginx) 네임스페이스에 Pod가 생성됨
minikube addons enable ingress
```

`ingress/ingress-basic.yaml`:

```yaml
apiVersion: networking.k8s.io/v1   # Ingress는 networking 그룹에 속한다
                                    # (Service=v1, Deployment=apps/v1, Ingress=networking.k8s.io/v1)
kind: Ingress                      # 리소스 종류: Ingress (L7 HTTP/HTTPS 라우팅 규칙)
metadata:
  name: test                       # Ingress 이름
  annotations:                     # 추가 설정 (Ingress Controller에 전달하는 힌트)
    nginx.ingress.kubernetes.io/rewrite-target: /
    # ↑ URL 재작성(Rewrite) 설정
    # → /foos1 로 들어온 요청을 백엔드 Pod에는 / 로 변환하여 전달
    # → 이유: nginx Pod는 /foos1 경로를 모르고, / 에서 응답하기 때문
    # → 예시: foo.bar.com/foos1 → s1 Pod의 / 로 전달됨
spec:
  rules:                           # 라우팅 규칙 목록 (여러 도메인/경로를 정의할 수 있다)

  # ─── 규칙 1: foo.bar.com 도메인 ───
  - host: foo.bar.com              # Host 헤더가 foo.bar.com인 요청만 매칭
                                    # → DNS 또는 /etc/hosts에서 이 도메인을 설정해야 한다
    http:
      paths:                       # 이 도메인 안에서 경로별로 분기
      - path: /foos1               # /foos1 로 시작하는 요청
        pathType: Prefix           # 매칭 방식: Prefix (접두사 일치)
                                    # → /foos1, /foos1/abc, /foos1/x/y 모두 매칭
                                    # → Exact: 정확히 /foos1만 매칭 (하위 경로 불일치)
        backend:                   # 트래픽을 전달할 백엔드
          service:
            name: s1               # Service 이름 (이 Service가 존재해야 한다)
            port:
              number: 80           # Service의 port (Service spec.ports[].port)

      - path: /bars2               # /bars2 로 시작하는 요청
        pathType: Prefix
        backend:
          service:
            name: s2               # s2 Service로 전달
            port:
              number: 80

  # ─── 규칙 2: bar.foo.com 도메인 ───
  - host: bar.foo.com              # 다른 도메인에 대한 별도의 규칙
                                    # → 같은 Ingress 하나로 여러 도메인을 처리할 수 있다
    http:
      paths:
      - path: /                    # 모든 경로 (/ 이하 전부)
        pathType: Prefix
        backend:
          service:
            name: s2               # s2 Service로 전달
            port:
              number: 80
```

> **pathType 비교**:
> - `Prefix`: `/foos1` → `/foos1`, `/foos1/abc`, `/foos1/x/y` 모두 매칭
> - `Exact`: `/foos1` → 정확히 `/foos1`만 매칭 (`/foos1/abc`는 404)

```bash
# Ingress 리소스 생성
# → Ingress Controller가 이 규칙을 읽고 내부 nginx.conf를 자동 갱신한다
kubectl apply -f ingress-basic.yaml

# Ingress 상세 정보 확인
# → Rules에서 host/path → backend 매핑 확인
# → Default backend: 어떤 규칙에도 매칭되지 않는 요청의 처리 확인
kubectl describe ingress test

# Ingress 목록 확인
# → ADDRESS에 Ingress Controller의 IP가 표시된다
# → HOSTS에 설정된 도메인 목록이 표시된다
kubectl get ingress
```

#### Ingress 라우팅 규칙 구조도

```
┌──────────────────────────────────────────────────────────────────┐
│                    Ingress 라우팅 전체도                          │
└──────────────────────────────────────────────────────────────────┘

  외부 요청
     │
     ▼
  ┌─────────────────────────────────────────────────────────────┐
  │                  Ingress Controller                         │
  │               (ingress-nginx Pod)                           │
  │                                                             │
  │  1단계: Host 헤더로 도메인 분기                               │
  │  ┌───────────────────────┬───────────────────────┐          │
  │  │  Host: foo.bar.com    │  Host: bar.foo.com    │          │
  │  └───────────┬───────────┘───────────┬───────────┘          │
  │              │                       │                      │
  │  2단계: URL 경로로 분기               │                      │
  │  ┌───────────┴──────────┐            │                      │
  │  │                      │            │                      │
  │  │  /foos1    /bars2    │     /  (모든 경로)                 │
  │  │    │         │       │            │                      │
  │  └────┼─────────┼───────┘            │                      │
  │       │         │                    │                      │
  │       ▼         ▼                    ▼                      │
  │  ┌─────────┐ ┌─────────┐      ┌─────────┐                  │
  │  │ svc: s1 │ │ svc: s2 │      │ svc: s2 │                  │
  │  │ :80     │ │ :80     │      │ :80     │                  │
  │  └────┬────┘ └────┬────┘      └────┬────┘                  │
  └───────┼───────────┼───────────────┼────────────────────────┘
          │           │               │
          ▼           ▼               ▼
     ┌────────┐  ┌────────┐     ┌────────┐
     │ Pod(s) │  │ Pod(s) │     │ Pod(s) │
     │ (s1)   │  │ (s2)   │     │ (s2)   │
     └────────┘  └────────┘     └────────┘

  ※ rewrite-target: / 동작:
     foo.bar.com/foos1/page → Pod에는 /page 로 전달됨
     (경로에서 /foos1 부분이 / 로 치환)
```

### 3.7 실습: 백엔드 Deployment + Ingress 연동

`deployment/deployment-nginx.yaml`:

```yaml
apiVersion: apps/v1                # Deployment → apps/v1
kind: Deployment
metadata:
  name: nginx-deployment
  labels:                          # Deployment 자체의 라벨 (리소스 분류/검색용)
    app: nginx-deployment
spec:
  replicas: 3                      # Pod 3개 유지 → Ingress를 통해 들어오는 트래픽을 분산
  selector:
    matchLabels:
      app: nginx-deployment        # 이 라벨의 Pod를 관리
  template:
    metadata:
      labels:
        app: nginx-deployment      # Pod에 부여할 라벨
                                    # → Service(s1)의 selector가 이 라벨을 참조한다
                                    # → Ingress → Service(s1) → 이 Pod들로 트래픽이 전달됨
    spec:
      containers:
      - name: nginx-deployment     # 컨테이너 이름
        image: nginx               # nginx 이미지 (태그 생략 시 latest)
        ports:
        - containerPort: 80        # nginx 리슨 포트
```

```bash
# 백엔드 Deployment 생성 (Pod 3개)
# → Ingress가 최종적으로 트래픽을 전달할 실제 Pod를 배포한다
kubectl apply -f deployment-nginx.yaml

# Service 생성 (Deployment를 Service로 노출)
# → kubectl expose는 Deployment의 라벨을 자동으로 selector로 사용한다
# → --name s1: Service 이름을 s1으로 지정 (Ingress의 backend.service.name과 일치해야 함)
# → 이 Service가 없으면 Ingress 규칙의 backend가 연결할 대상이 없어 503 에러 발생
kubectl expose deploy nginx-deployment --name s1

# minikube tunnel 실행 (별도 터미널에서 실행)
# → Ingress Controller가 외부에서 접근 가능하도록 터널을 생성한다
# → LoadBalancer 타입의 Service에 외부 IP를 할당하는 역할
# → 이 명령은 실행 상태를 유지해야 하므로 별도 터미널에서 실행한다
minikube tunnel

# /etc/hosts 편집 (Mac)
# → foo.bar.com 도메인을 127.0.0.1(localhost)로 연결한다
# → 실제 DNS 서버가 없으므로 로컬에서 도메인을 직접 매핑하는 것
# → 이 설정이 없으면 foo.bar.com이 어디인지 몰라서 접속 불가
sudo vi /etc/hosts
# 추가: 127.0.0.1  foo.bar.com

# 브라우저에서 접속
# → Host 헤더: foo.bar.com → Ingress 규칙 1 매칭
# → 경로: /foos1 → backend s1 → nginx Pod로 전달
# → rewrite-target: / 에 의해 Pod에는 / 로 요청됨 → nginx 기본 페이지 응답
# http://foo.bar.com:30187/foos1
```

#### 전체 트래픽 흐름 상세도

```
┌──────────────────────────────────────────────────────────────────┐
│         Ingress 연동 전체 흐름 (macOS + minikube)                 │
└──────────────────────────────────────────────────────────────────┘

  1. 브라우저에서 http://foo.bar.com/foos1 입력
     │
     ▼
  2. /etc/hosts 참조
     ┌──────────────────────────────┐
     │ 127.0.0.1  foo.bar.com      │  ← 로컬 DNS 역할
     └──────────────┬───────────────┘
                    │
                    ▼
  3. minikube tunnel (포트 포워딩)
     ┌──────────────────────────────┐
     │ 127.0.0.1 → Docker VM 내부   │  ← 터널이 없으면 연결 불가
     └──────────────┬───────────────┘
                    │
     ┌──────────────┼──────────────────────────────────────────┐
     │  Docker VM   ▼  (minikube)                              │
     │                                                         │
     │  4. Ingress Controller (ingress-nginx)                  │
     │     ┌───────────────────────────────────────┐           │
     │     │ Host: foo.bar.com  ✅ 매칭!           │           │
     │     │ Path: /foos1       ✅ 매칭!           │           │
     │     │ → backend: s1:80                      │           │
     │     │ → rewrite: /foos1 → /                 │           │
     │     └───────────────────────┬───────────────┘           │
     │                             │                           │
     │  5. Service s1              ▼                           │
     │     ┌───────────────────────────────────────┐           │
     │     │ selector: app=nginx-deployment        │           │
     │     │ → Endpoints: Pod IP 3개               │           │
     │     │ → 로드밸런싱으로 하나 선택             │           │
     │     └────────────┬──────────────────────────┘           │
     │                  │                                      │
     │  6. Pod (nginx)  ▼                                      │
     │     ┌──────────┐ ┌──────────┐ ┌──────────┐             │
     │     │ Pod #1   │ │ Pod #2   │ │ Pod #3   │             │
     │     │ nginx    │ │ nginx    │ │ nginx    │             │
     │     │ :80 → /  │ │ :80     │ │ :80     │             │
     │     │ 응답 생성│ │          │ │          │             │
     │     └──────────┘ └──────────┘ └──────────┘             │
     │                                                         │
     └─────────────────────────────────────────────────────────┘

  ※ 핵심 연결 체인:
     Ingress(YAML규칙) → Service(s1) → Pod(nginx-deployment)
     이 3개가 name/label로 정확히 연결되어야 동작한다

  ※ 연결이 안 될 때 체크리스트:
     □ Ingress의 backend.service.name = Service 이름(s1)?
     □ Service의 selector = Pod의 labels?
     □ /etc/hosts에 도메인이 등록되어 있는가?
     □ minikube tunnel이 실행 중인가?
     □ Ingress Controller가 설치되어 있는가? (minikube addons enable ingress)
```

### 3.8 네임스페이스(Namespace)

- 클러스터 내 자원을 **논리적으로 분리**하여 관리
- 리소스 분리, 액세스 제어, 리소스 할당, 네임스페이스별 설정

| 기본 네임스페이스 | 용도 |
|------------------|------|
| `default` | 기본 네임스페이스 |
| `kube-system` | k8s 시스템 리소스 |
| `kube-public` | 공개 데이터 |
| `kube-node-lease` | 노드 가용성 정보 |

### 3.9 실습: Hello World 앱 배포

```bash
minikube addons enable ingress

# 배포
kubectl create deployment web --image=gcr.io/google-samples/hello-app:1.0
kubectl expose deployment web --type=NodePort --port=8080

# 접속
kubectl get service web
minikube service web --url
```

### 3.10 실습: 무중단 배포 (Rolling Update)

`p4-deployment.yaml`:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: my-app
spec:
  replicas: 3                       # Pod 3개를 유지

  # ─── 배포 전략 (Strategy) ──────────────────────────────────
  strategy:
    type: RollingUpdate              # 배포 전략: RollingUpdate (기본값)
                                     # → 기존 Pod를 하나씩 교체하여 무중단 배포
                                     # → 다른 옵션: Recreate (전체 종료 후 재생성, 다운타임 발생)
    rollingUpdate:
      maxSurge: 1                    # 업데이트 중 replicas(3) 보다 최대 1개 더 생성 가능
                                     # → 최대 Pod 수 = 3 + 1 = 4개
                                     # → 새 Pod를 미리 띄워놓고 준비되면 기존 Pod를 종료
                                     # → 값이 클수록 빠르게 교체되지만 리소스를 더 사용
      maxUnavailable: 1              # 업데이트 중 최대 1개까지 사용 불가 허용
                                     # → 최소 가용 Pod 수 = 3 - 1 = 2개
                                     # → 값이 클수록 빠르게 교체되지만 가용성이 낮아짐
                                     # → 0으로 설정하면 항상 replicas 수만큼 가용 (가장 안전)

  selector:
    matchLabels:
      app: my-app                    # 관리할 Pod 선택 기준
  template:
    metadata:
      labels:
        app: my-app                  # Pod 라벨 (selector와 일치 필수)
    spec:
      containers:
      - name: my-container
        image: nginx:stable          # 초기 이미지 (나중에 nginx:latest로 업데이트 예정)
        ports:
        - containerPort: 80

        # ─── Readiness Probe ─────────────────────────────────
        # 무중단 배포의 핵심: 새 Pod가 "준비됨" 상태가 되어야 트래픽을 받는다
        # → Readiness가 없으면 새 Pod가 시작되자마자 트래픽을 받아 에러 발생 가능
        # → 롤링 업데이트 시 새 Pod의 Readiness 통과 → 기존 Pod 종료 순서로 진행
        readinessProbe:
          httpGet:
            path: /                  # HTTP GET으로 상태 확인
            port: 80
          initialDelaySeconds: 5     # 시작 후 5초 대기 후 첫 검사
          periodSeconds: 5           # 5초마다 반복

        # ─── Liveness Probe ──────────────────────────────────
        # 운영 중 컨테이너가 죽었는지 감시
        # → 실패 시 컨테이너를 재시작하여 자동 복구
        livenessProbe:
          httpGet:
            path: /
            port: 80
          initialDelaySeconds: 15    # Readiness보다 넉넉하게 설정 (무한 재시작 방지)
          periodSeconds: 20          # 20초마다 반복
```

> **strategy 설정 조합 예시**:
> - `maxSurge: 1, maxUnavailable: 0` → 가장 안전 (항상 3개 가용, 4개까지 생성)
> - `maxSurge: 0, maxUnavailable: 1` → 리소스 절약 (최대 3개, 최소 2개 가용)
> - `maxSurge: 1, maxUnavailable: 1` → 균형 (위 YAML 설정, 빠르고 적당히 안전)

`p4-service.yaml`:

```yaml
apiVersion: v1
kind: Service
metadata:
  name: my-service                   # Service 이름
spec:
  selector:
    app: my-app                      # Deployment의 Pod 라벨과 일치
                                     # → my-app Deployment가 만든 Pod 3개에 트래픽 분산
  ports:
  - protocol: TCP
    port: 80                         # Service 포트
    targetPort: 80                   # Pod 포트
  type: NodePort                     # 외부 접근용 NodePort 타입
                                     # → nodePort 생략 → 30000-32767 범위에서 랜덤 할당
```

```bash
# Deployment 배포 (nginx:stable 이미지로 Pod 3개 생성)
# → strategy에 정의된 롤링 업데이트 전략이 설정됨
kubectl apply -f p4-deployment.yaml

# Service 배포 (외부 접근용 NodePort)
# → Deployment의 Pod에 트래픽을 분산하는 Service 생성
kubectl apply -f p4-service.yaml

# 브라우저에서 접근 테스트
# → 현재 nginx:stable 버전의 페이지가 표시됨
minikube service my-service

# ──────────────────────────────────────────────
# 롤링 업데이트 실행
# ──────────────────────────────────────────────
# → nginx:stable → nginx:latest로 이미지를 변경한다
# → Deployment가 새 ReplicaSet을 생성하고 strategy 설정에 따라 점진적 교체:
#   1. 새 Pod 1개 생성 (maxSurge: 1 → 총 4개)
#   2. 새 Pod의 Readiness Probe 통과 확인
#   3. 기존 Pod 1개 종료 (maxUnavailable: 1 → 최소 2개 가용)
#   4. 모든 Pod가 교체될 때까지 반복
kubectl set image deployment/my-app my-container=nginx:latest

# 업데이트 진행 상황 실시간 확인
# → "successfully rolled out" 메시지가 나오면 완료
# → 중간에 에러 발생 시 kubectl rollout undo로 롤백
kubectl rollout status deployment/my-app
```

#### 무중단 배포 (Rolling Update) 구조도

```
1) RollingUpdate vs Recreate 전략 비교
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  RollingUpdate (무중단)              Recreate (다운타임 발생)     │
│                                                                  │
│  시간 ──→                            시간 ──→                    │
│                                                                  │
│  v1 ■■■■■■■■■                        v1 ■■■■■■                   │
│  v1 ■■■■■■■■■■■                      v1 ■■■■■■                   │
│  v1 ■■■■■■■■■■■■■                    v1 ■■■■■■                   │
│       v2   ■■■■■■■■■■■■■                      (전부 종료)       │
│         v2   ■■■■■■■■■■■                         v2 ■■■■■■■■    │
│           v2   ■■■■■■■■■                         v2 ■■■■■■■■    │
│                                                  v2 ■■■■■■■■    │
│  → 항상 최소 2개 가용              → 전체 종료 후 재생성          │
│  → 무중단!                         → 다운타임 발생!              │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘

2) maxSurge / maxUnavailable 동작 (replicas=3, maxSurge=1, maxUnavailable=1)
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  초기 상태 (replicas: 3)                                         │
│  ┌────────┐ ┌────────┐ ┌────────┐                                │
│  │ Pod v1 │ │ Pod v1 │ │ Pod v1 │    총 3개, 가용 3개            │
│  └────────┘ └────────┘ └────────┘                                │
│                                                                  │
│  단계 1: 새 Pod 생성 + 기존 1개 종료 시작                         │
│  ┌────────┐ ┌────────┐ ┌──────────┐ ┌──────────┐                │
│  │ Pod v1 │ │ Pod v1 │ │ Pod v1   │ │ Pod v2   │                │
│  │(가용)  │ │(가용)  │ │(종료중)  │ │(시작중)  │                │
│  └────────┘ └────────┘ └──────────┘ └──────────┘                │
│  → 총 4개 (maxSurge=1), 가용 2개 (maxUnavailable=1)             │
│                                                                  │
│  단계 2: v2 Readiness 통과 → 다음 교체                           │
│  ┌────────┐ ┌──────────┐ ┌────────┐ ┌──────────┐                │
│  │ Pod v1 │ │ Pod v1   │ │ Pod v2 │ │ Pod v2   │                │
│  │(가용)  │ │(종료중)  │ │(가용!) │ │(시작중)  │                │
│  └────────┘ └──────────┘ └────────┘ └──────────┘                │
│                                                                  │
│  단계 3: 교체 완료                                               │
│  ┌────────┐ ┌────────┐ ┌────────┐                                │
│  │ Pod v2 │ │ Pod v2 │ │ Pod v2 │    총 3개, 모두 v2             │
│  └────────┘ └────────┘ └────────┘                                │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘

3) Probe와 롤링 업데이트의 협력
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  새 Pod 생성                                                     │
│       │                                                          │
│       ▼                                                          │
│  컨테이너 시작 (nginx:latest)                                    │
│       │                                                          │
│       │ initialDelaySeconds: 5                                   │
│       ▼                                                          │
│  Readiness Probe 시작 (5초마다 / 체크)                           │
│       │                                                          │
│       ├── 실패 → 트래픽 안 받음, 기존 Pod 유지 (교체 진행 안 함)  │
│       │                                                          │
│       └── 성공 ✅                                                │
│            │                                                     │
│            ▼                                                     │
│       Endpoints에 등록 → 트래픽 수신 시작                        │
│            │                                                     │
│            ▼                                                     │
│       기존 v1 Pod 종료 시작 (Graceful Shutdown)                   │
│                                                                  │
│  ※ Readiness Probe가 없으면?                                     │
│     → 새 Pod가 시작되자마자 "준비됨"으로 판단                     │
│     → 아직 앱이 초기화 중인데 트래픽이 들어옴 → 500 에러!         │
│     → 무중단 배포에서 Readiness Probe는 필수                      │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘

4) 전체 연결 구조: Deployment + Service + Probe
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  외부 사용자                                                     │
│       │                                                          │
│       ▼                                                          │
│  ┌──────────────────┐                                            │
│  │  my-service      │  NodePort (외부 접근)                      │
│  │  selector:       │                                            │
│  │   app=my-app     │                                            │
│  └────────┬─────────┘                                            │
│           │                                                      │
│           │  Endpoints (Readiness Probe 통과한 Pod만)             │
│           │                                                      │
│     ┌─────┼─────────────────────┐                                │
│     ▼     ▼                     ▼                                │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐                          │
│  │ Pod v2   │ │ Pod v2   │ │ Pod v2   │  Deployment: my-app      │
│  │ Ready ✅ │ │ Ready ✅ │ │ Ready ✅ │  replicas: 3             │
│  │ Alive ✅ │ │ Alive ✅ │ │ Alive ✅ │  strategy: RollingUpdate │
│  └──────────┘ └──────────┘ └──────────┘                          │
│  Readiness   Readiness   Readiness                               │
│  Probe ✅    Probe ✅    Probe ✅                                │
│  Liveness    Liveness    Liveness                                 │
│  Probe ✅    Probe ✅    Probe ✅                                │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

---

## 4일차. k8s 볼륨, Persistent Volumes 의 이해 및 실습

### 4.1 컨테이너 데이터 저장 문제

- 컨테이너에 저장한 데이터는 컨테이너 삭제 시 **모두 사라짐**
- 데이터를 보존하려면 **컨테이너 외부에 저장**해야 함

```
┌──────────────────────────────────────────────────────────────────┐
│                    컨테이너 데이터의 문제                         │
└──────────────────────────────────────────────────────────────────┘

  컨테이너 실행 중:
  ┌──────────────────────┐
  │  Container           │
  │  ┌────────────────┐  │
  │  │  Writable Layer │  │  ← 컨테이너 내부에 쓰는 데이터
  │  │  (데이터 저장)   │  │     (로그, 업로드 파일, DB 등)
  │  └────────────────┘  │
  │  ┌────────────────┐  │
  │  │  Image Layer   │  │  ← 읽기 전용 (이미지 파일)
  │  │  (Read Only)   │  │
  │  └────────────────┘  │
  └──────────────────────┘

  컨테이너 삭제/재생성:
  ┌──────────────────────┐
  │  Container (NEW)     │
  │  ┌────────────────┐  │
  │  │  Writable Layer │  │  ← 비어있음! 이전 데이터 모두 사라짐 ❌
  │  │  (빈 상태)      │  │
  │  └────────────────┘  │
  │  ┌────────────────┐  │
  │  │  Image Layer   │  │
  │  │  (Read Only)   │  │
  │  └────────────────┘  │
  └──────────────────────┘

  해결: Volume으로 컨테이너 외부에 데이터를 저장
  ┌──────────────────────┐     ┌──────────────────┐
  │  Container           │     │    Volume         │
  │  ┌────────────────┐  │     │  (외부 저장소)    │
  │  │  /data  ───────┼──┼────→│  데이터 보존 ✅   │
  │  │  (마운트)      │  │     │                  │
  │  └────────────────┘  │     │  컨테이너가 죽어도│
  └──────────────────────┘     │  데이터는 유지    │
                               └──────────────────┘
```

### 4.2 볼륨 개념

- Pod 내의 컨테이너가 사용할 수 있는 데이터 저장 공간
- 컨테이너 재시작 시에도 데이터 유지 가능
- 다양한 백엔드(네트워크 디스크, 로컬 디스크 등) 지원

### 4.3 볼륨 유형

#### emptyDir

- Pod 할당 시 생성, **Pod 삭제 시 사라짐**
- 컨테이너 재시작 시에는 데이터 유지
- 용도: 작업 파일, 캐시

```yaml
# volume/volume-emptydir.yaml
apiVersion: v1
kind: Pod
metadata:
  name: kubernetes-simple-pod
spec:
  containers:
  - name: kubernetes-simple-pod
    image: arisu1000/simple-container-app:latest
    volumeMounts:                    # 컨테이너 내부에 볼륨을 마운트하는 설정
    - mountPath: /emptydir           # 컨테이너 안에서 볼륨이 연결될 경로
                                     # → 컨테이너에서 /emptydir에 파일을 쓰면 볼륨에 저장됨
      name: emptydir-vol             # 아래 volumes[].name과 일치해야 한다 (연결 고리)
  volumes:                           # Pod 수준에서 사용할 볼륨 정의
  - name: emptydir-vol               # 볼륨 이름 (volumeMounts.name과 매칭)
    emptyDir: {}                     # 볼륨 유형: emptyDir (빈 디렉토리)
                                     # → Pod가 노드에 배치될 때 빈 디렉토리 생성
                                     # → {} 는 기본 설정 (메모리 제한 없음, 디스크 사용)
                                     # → sizeLimit: "500Mi" 로 크기 제한 가능
```

#### hostPath

- 노드의 파일 시스템에 마운트
- **Pod 재시작 시에도 호스트에 데이터 보존**
- 용도: 로그 파일, Docker 이미지 등

```yaml
# volume/volume-hostpath.yaml
apiVersion: v1
kind: Pod
metadata:
  name: kubernetes-hostpath-pod
spec:
  containers:
  - name: kubernetes-hostpath-pod
    image: arisu1000/simple-container-app:latest
    volumeMounts:
    - mountPath: /test-volume        # 컨테이너 내부 마운트 경로
                                     # → /test-volume에 쓴 데이터 = 노드의 /tmp에 저장됨
      name: hostpath-vol
    ports:
    - containerPort: 8080
  volumes:
  - name: hostpath-vol
    hostPath:                        # 볼륨 유형: hostPath (노드의 파일시스템 직접 마운트)
      path: /tmp                     # 노드(호스트)에서 마운트할 경로
                                     # → 이 경로가 노드에 실제로 존재해야 한다
      type: Directory                # 경로 타입 검증:
                                     # → Directory: 이미 존재하는 디렉토리여야 함
                                     # → DirectoryOrCreate: 없으면 자동 생성
                                     # → File: 이미 존재하는 파일이어야 함
                                     # → FileOrCreate: 없으면 자동 생성
                                     # ⚠️ hostPath는 노드에 종속 → Pod가 다른 노드로 이동하면
                                     #    이전 노드의 데이터에 접근 불가 (멀티노드 환경에서 주의)
```

#### NFS (Network File System)

- 네트워크를 통해 접근 가능한 외부 파일 시스템
- 여러 Pod가 같은 볼륨에 접근하여 데이터 공유 가능
- 영구적 데이터 저장

```yaml
# volume/volume-nfsserver.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: nfs-server
  labels:
    app: nfs-server
spec:
  replicas: 1                       # NFS 서버는 1개만 실행 (스토리지 서버 역할)
  selector:
    matchLabels:
      app: nfs-server
  template:
    metadata:
      labels:
        app: nfs-server
    spec:
      containers:
      - name: nfs-server
        image: arisu1000/nfs-server:latest   # NFS 서버 이미지
        ports:
        - name: nfs                  # NFS 프로토콜 포트
          containerPort: 2049        # → 클라이언트가 파일을 읽고 쓸 때 사용
        - name: mountd               # 마운트 데몬 포트
          containerPort: 20048       # → 클라이언트가 NFS 볼륨을 마운트할 때 사용
        - name: rpcbind              # RPC 바인드 포트
          containerPort: 111         # → NFS 서비스 검색에 사용
        securityContext:
          privileged: true           # 특권 모드: NFS 서버가 커널 수준 파일시스템 작업을 수행하므로 필요
                                     # ⚠️ 보안 위험이 있으므로 운영 환경에서는 별도 NFS 서버 권장
        volumeMounts:
        - mountPath: /exports        # NFS로 공유할 디렉토리 (컨테이너 내부)
          name: hostpath-vol         # → 노드의 /tmp 데이터를 /exports로 NFS 공유
      volumes:
      - name: hostpath-vol
        hostPath:
          path: /tmp                 # 노드의 /tmp를 NFS 서버의 백엔드 스토리지로 사용
          type: Directory
```

### 4.4 볼륨과 Pod의 생명주기

| 볼륨 유형 | Pod 삭제 시 | Pod 재시작 시 |
|-----------|------------|-------------|
| emptyDir | 데이터 삭제 | 데이터 유지 |
| hostPath | 데이터 보존 (호스트에 남음) | 데이터 유지 |
| NFS | 데이터 보존 (외부 저장소) | 데이터 유지 |

#### 볼륨 유형별 데이터 저장 위치 구조도

```
┌──────────────────────────────────────────────────────────────────┐
│                   3가지 볼륨 유형 비교                            │
└──────────────────────────────────────────────────────────────────┘

1) emptyDir — Pod 내부 임시 저장
   ┌───────────────────────────────────┐
   │  Node                            │
   │  ┌─────────────────────────────┐  │
   │  │  Pod                        │  │
   │  │  ┌────────┐  ┌───────────┐  │  │
   │  │  │Container│←→│ emptyDir  │  │  │  ← Pod 안에서만 존재
   │  │  └────────┘  │ (임시)    │  │  │
   │  │              └───────────┘  │  │
   │  └─────────────────────────────┘  │
   │  Pod 삭제 → emptyDir도 삭제 ❌    │
   └───────────────────────────────────┘

2) hostPath — 노드 파일시스템에 저장
   ┌───────────────────────────────────┐
   │  Node                            │
   │  ┌─────────────────────────────┐  │
   │  │  Pod                        │  │
   │  │  ┌────────┐                 │  │
   │  │  │Container│── /test-volume──┼──┼──→ Node:/tmp ✅
   │  │  └────────┘                 │  │     (노드에 남음)
   │  └─────────────────────────────┘  │
   │  Pod 삭제 → Node:/tmp 데이터 유지  │
   │  ⚠️ 다른 노드로 이동 시 접근 불가   │
   └───────────────────────────────────┘

3) NFS — 네트워크 외부 저장소에 저장
   ┌──────────────────┐     ┌──────────────────┐
   │  Node A          │     │  NFS Server      │
   │  ┌────────────┐  │     │                  │
   │  │ Pod A      │──┼────→│  /exports ✅     │
   │  └────────────┘  │     │  (영구 보존)      │
   └──────────────────┘     │                  │
   ┌──────────────────┐     │  여러 Pod가       │
   │  Node B          │     │  동시에 접근 가능  │
   │  ┌────────────┐  │     │                  │
   │  │ Pod B      │──┼────→│                  │
   │  └────────────┘  │     │                  │
   └──────────────────┘     └──────────────────┘
   Pod/Node 삭제 → NFS 데이터 유지
   다른 노드에서도 접근 가능 ✅
```

### 4.5 Persistent Volumes (PV)

- 클러스터 관리자가 생성하는 **클러스터 수준의 스토리지 리소스**
- Pod의 라이프사이클과 **독립적으로 존재**
- 클러스터 전체에서 사용 가능, 다양한 파드와 재사용 가능

#### PV vs 일반 볼륨

| 항목 | 일반 볼륨 | Persistent Volume |
|------|----------|-------------------|
| 정의 위치 | Pod 사양 내부 | 클러스터 수준 (별도 리소스) |
| 생명주기 | Pod과 함께 생성/삭제 | Pod과 독립 |
| 재사용 | 불가 | 가능 |

### 4.6 Persistent Volume Claims (PVC)

- 사용자가 스토리지를 **요청하는 방법**
- 필요한 크기와 접근 모드를 정의하면 k8s가 일치하는 PV를 바인딩
- 한 번 바인딩된 PV는 다른 PVC에 사용 불가

#### PV / PVC 관계 구조도

```
┌──────────────────────────────────────────────────────────────────┐
│            PV와 PVC의 관계 (주유소 비유)                          │
└──────────────────────────────────────────────────────────────────┘

  ┌────────────────┐    ┌────────────────┐    ┌────────────────┐
  │  관리자 (Admin) │    │  PV            │    │  실제 스토리지  │
  │                │───→│  (주유기)       │───→│  (연료 탱크)   │
  │  "스토리지를    │    │                │    │  hostPath      │
  │   미리 준비"   │    │  용량: 1Gi     │    │  NFS           │
  └────────────────┘    │  접근: RWO     │    │  AWS EBS       │
                        └───────┬────────┘    └────────────────┘
                                │
                         바인딩 (연결)
                                │
  ┌────────────────┐    ┌───────┴────────┐
  │  개발자 (User)  │    │  PVC           │
  │                │───→│  (주유 요청)    │
  │  "500Mi 스토리지│    │                │
  │   주세요"      │    │  요청: 500Mi   │
  └────────────────┘    │  접근: RWO     │
                        └───────┬────────┘
                                │
                          Pod에서 사용
                                │
                        ┌───────┴────────┐
                        │  Pod           │
                        │  volumes:      │
                        │   - pvc:my-pvc │
                        │  volumeMounts: │
                        │   - /mnt/data  │
                        └────────────────┘

  ※ 개발자는 PV의 세부 사항(hostPath, NFS 등)을 몰라도 된다
  ※ PVC만 요청하면 k8s가 조건에 맞는 PV를 자동으로 찾아 연결해준다
  ※ 관심사의 분리: Admin = 인프라 관리, Developer = 용량/접근 방식만 요청
```

### 4.7 PV/PVC 라이프사이클

```
프로비저닝 → 바인딩 → 사용 중 → 반환
```

1. **프로비저닝**: PV 생성 (정적 또는 동적)
   - 정적: 관리자가 미리 PV 생성
   - 동적: StorageClass 기반으로 요청 시 자동 생성
2. **바인딩**: PVC와 PV 연결 (조건 일치하는 PV가 없으면 대기)
3. **사용 중**: Pod에서 PVC를 볼륨으로 사용
4. **반환**: PVC 삭제 후 PV 초기화

#### PV/PVC 라이프사이클 구조도

```
┌──────────────────────────────────────────────────────────────────┐
│                  PV/PVC 생명주기 흐름                             │
└──────────────────────────────────────────────────────────────────┘

  1. 프로비저닝                2. 바인딩
  ┌──────────────┐            ┌──────────────────────────────┐
  │ 정적 프로비저닝│            │  PVC 생성 시 자동 매칭       │
  │              │            │                              │
  │ Admin이 PV를 │            │  PVC(500Mi, RWO, manual)     │
  │ 미리 생성     │            │       │                      │
  │              │            │       ▼  조건 비교            │
  │ kubectl apply│            │  PV(1Gi, RWO, manual) ✅     │
  │ -f pv.yaml   │            │  → 용량 충분, 접근모드 일치,  │
  │              │            │    storageClass 일치          │
  │              │            │  → STATUS: Bound             │
  ├──────────────┤            └──────────────────────────────┘
  │ 동적 프로비저닝│
  │              │            3. 사용 중
  │ PVC 생성 시   │            ┌──────────────────────────────┐
  │ StorageClass가│            │  Pod가 PVC를 볼륨으로 마운트  │
  │ PV를 자동 생성│            │                              │
  │              │            │  Pod → PVC → PV → 실제 저장소 │
  └──────────────┘            │                              │
                              │  데이터 읽기/쓰기 수행        │
                              └──────────────────────────────┘

                              4. 반환 (PVC 삭제 후)
                              ┌──────────────────────────────┐
                              │  Reclaim Policy에 따라 처리:  │
                              │                              │
                              │  Retain:                     │
                              │    PV → Released 상태        │
                              │    데이터 보존 ✅             │
                              │    수동으로 정리 후 재사용     │
                              │                              │
                              │  Delete:                     │
                              │    PV + 데이터 자동 삭제      │
                              │    클라우드 디스크도 제거      │
                              └──────────────────────────────┘
```

#### 반환 정책(Reclaim Policy)

| 정책 | 동작 | 데이터 보존 | 사용 사례 |
|------|------|-----------|----------|
| **Retain** | PVC 삭제 후 PV 유지 (Released 상태) | 보존됨 | DB, 로그 등 중요 데이터 |
| **Delete** | PVC 삭제 시 PV도 자동 삭제 | 삭제됨 | 클라우드 환경, 일회성 데이터 |
| **Recycle** (Deprecated) | PV 초기화 후 재사용 | 삭제됨 | 현재 Retain으로 대체 권장 |

### 4.8 실습: PV 생성

`pv.yaml`:

```yaml
apiVersion: v1                       # PV는 핵심 리소스 → v1
kind: PersistentVolume               # 리소스 종류: PersistentVolume
                                     # → 클러스터 수준의 리소스 (네임스페이스에 속하지 않음)
                                     # → kubectl get pv 로 조회 (-n 옵션 불필요)
metadata:
  name: my-pv                        # PV 이름
spec:
  capacity:
    storage: 1Gi                     # 스토리지 용량: 1GiB
                                     # → PVC가 요청하는 용량 이상이어야 바인딩 가능
                                     # → 예: PVC가 500Mi 요청 → 1Gi PV에 바인딩 가능 ✅
                                     # → 예: PVC가 2Gi 요청 → 1Gi PV에 바인딩 불가 ❌
  accessModes:
    - ReadWriteOnce                  # 접근 모드: 하나의 노드에서만 읽기/쓰기 가능
                                     # → ReadWriteOnce (RWO): 단일 노드 읽기/쓰기
                                     # → ReadOnlyMany (ROX): 여러 노드에서 읽기 전용
                                     # → ReadWriteMany (RWX): 여러 노드에서 읽기/쓰기 (NFS 등)
                                     # → PVC의 accessModes와 일치해야 바인딩 가능
  persistentVolumeReclaimPolicy: Retain  # 반환 정책: Retain (PVC 삭제 후 데이터 보존)
                                         # → Released 상태로 전환, 수동 정리 후 재사용 가능
  storageClassName: manual           # 스토리지 클래스 이름 (PVC와 매칭하는 분류 기준)
                                     # → PVC의 storageClassName과 일치해야 바인딩 가능
                                     # → "manual"은 사용자가 임의로 정한 이름
                                     # → 동적 프로비저닝 시에는 실제 StorageClass 리소스 사용
  hostPath:
    path: "/mnt/data"                # 실제 데이터 저장 위치: 노드의 /mnt/data 디렉토리
                                     # → minikube에서는 VM 내부의 /mnt/data
                                     # → 운영 환경에서는 NFS, AWS EBS, GCE PD 등을 사용
```

> **PV 바인딩 조건 3가지** (모두 충족해야 PVC와 바인딩):
> 1. `capacity` ≥ PVC의 `requests.storage`
> 2. `accessModes`가 PVC의 `accessModes`를 포함
> 3. `storageClassName`이 PVC의 `storageClassName`과 일치

```bash
# PV 생성
# → 클러스터에 1Gi 크기의 스토리지를 등록한다
# → 아직 PVC에 바인딩되지 않아 STATUS: Available 상태
kubectl apply -f pv.yaml

# PV 상태 확인
# → STATUS 컬럼 확인:
#   Available → 아직 PVC에 바인딩되지 않음 (사용 가능)
#   Bound → PVC에 바인딩됨 (사용 중)
#   Released → PVC 삭제 후 반환됨 (재사용 전 정리 필요)
#   Failed → 에러 발생
kubectl get pv
```

### 4.9 실습: PVC 생성

`pvc.yaml`:

```yaml
apiVersion: v1                       # PVC도 핵심 리소스 → v1
kind: PersistentVolumeClaim          # 리소스 종류: PVC (스토리지 요청서)
                                     # → PV와 달리 네임스페이스에 속한다
metadata:
  name: my-pvc                       # PVC 이름 (Pod에서 이 이름으로 참조)
spec:
  accessModes:
    - ReadWriteOnce                  # 요청하는 접근 모드: 단일 노드 읽기/쓰기
                                     # → PV의 accessModes와 일치해야 바인딩됨
  resources:
    requests:
      storage: 500Mi                 # 요청하는 용량: 500MiB
                                     # → PV의 capacity(1Gi) ≥ 500Mi 이므로 바인딩 가능 ✅
                                     # → 실제로 500Mi만 쓸 수 있는 게 아니라 PV 전체(1Gi) 할당
  storageClassName: manual           # PV의 storageClassName과 일치해야 매칭
                                     # → "manual" 클래스의 PV만 검색하여 바인딩 대상으로 선택
```

```bash
# PVC 생성
# → k8s가 조건(accessModes, storage, storageClassName)에 맞는 PV를 자동으로 찾는다
# → my-pv가 조건에 맞으므로 즉시 바인딩됨
kubectl apply -f pvc.yaml

# PVC 상태 확인
# → STATUS: Bound이면 PV와 성공적으로 연결됨
# → VOLUME 컬럼에 바인딩된 PV 이름(my-pv)이 표시된다
# → STATUS: Pending이면 조건에 맞는 PV가 없다는 의미
kubectl get pvc
```

### 4.10 실습: PVC를 사용하는 Pod 실행

`pod.yaml`:

```yaml
apiVersion: v1
kind: Pod
metadata:
  name: my-pod
spec:
  containers:
  - name: my-container
    image: busybox                   # 경량 리눅스 이미지 (셸 명령 실행용)
    command: ["/bin/sh", "-c", "echo 'Hello Minikube!' > /mnt/data/test.txt && sleep 3600"]
    # ↑ 컨테이너 시작 시 실행할 명령어:
    #   1. 'Hello Minikube!' 텍스트를 /mnt/data/test.txt 파일에 저장
    #   2. sleep 3600 → 1시간 동안 컨테이너를 유지 (테스트할 시간 확보)
    #   → /mnt/data는 아래 volumeMounts로 PVC에 연결되어 있으므로
    #     test.txt는 PV(노드의 /mnt/data)에 실제로 저장된다
    volumeMounts:
    - name: my-storage               # volumes[].name과 매칭
      mountPath: /mnt/data           # 컨테이너 내부에서 볼륨이 마운트될 경로
                                     # → 이 경로에 쓰는 데이터 = PV의 실제 저장소에 저장됨
  volumes:
  - name: my-storage                 # 볼륨 이름
    persistentVolumeClaim:           # 볼륨 유형: PVC를 통해 PV에 연결
      claimName: my-pvc              # 사용할 PVC 이름 (4.9에서 생성한 PVC)
                                     # → my-pvc → my-pv → 노드:/mnt/data 순서로 연결됨
```

> **volumes와 volumeMounts의 관계**: `volumes`는 Pod이 사용할 볼륨을 정의하고, `volumeMounts`는 컨테이너 안에서 그 볼륨을 어디에 마운트할지 지정한다. `name`으로 서로 연결된다.

```bash
# Pod 생성
# → my-pvc를 통해 my-pv에 연결되고, 컨테이너가 /mnt/data에 파일을 쓴다
kubectl apply -f pod.yaml

# Pod 상태 확인
# → STATUS: Running이면 볼륨 마운트 성공
# → STATUS: Pending + Events에 "PVC not bound" → PVC가 PV에 바인딩되지 않았다는 의미
kubectl get pods

# 볼륨에 쓰인 데이터 확인
# → 컨테이너 내부의 /mnt/data/test.txt를 읽어본다
# → "Hello Minikube!"가 출력되면 PV → PVC → Pod 연결이 정상
kubectl exec -it my-pod -- cat /mnt/data/test.txt
# 출력: Hello Minikube!
```

#### PV → PVC → Pod 연결 전체 구조도

```
┌──────────────────────────────────────────────────────────────────┐
│                PV / PVC / Pod 연결 흐름                           │
└──────────────────────────────────────────────────────────────────┘

  ┌──────────────────────────────────────────────────────────────┐
  │  Kubernetes Cluster                                         │
  │                                                             │
  │  ┌─────────────────┐     PV는 클러스터 수준 (NS 없음)       │
  │  │  PV: my-pv      │                                       │
  │  │  capacity: 1Gi  │                                       │
  │  │  accessModes:   │                                       │
  │  │    RWO          │                                       │
  │  │  storageClass:  │                                       │
  │  │    manual       │                                       │
  │  │  hostPath:      │                                       │
  │  │    /mnt/data    │                                       │
  │  └────────┬────────┘                                       │
  │           │ 바인딩 (자동)                                    │
  │           │ storage ≥ 500Mi ✅                              │
  │           │ accessModes: RWO ✅                             │
  │           │ storageClass: manual ✅                         │
  │  ┌────────┴────────┐                                       │
  │  │  PVC: my-pvc    │     PVC는 네임스페이스에 속함           │
  │  │  request: 500Mi │                                       │
  │  │  accessModes:   │                                       │
  │  │    RWO          │                                       │
  │  │  storageClass:  │                                       │
  │  │    manual       │                                       │
  │  └────────┬────────┘                                       │
  │           │ claimName: my-pvc                               │
  │  ┌────────┴────────────────────────────────────┐           │
  │  │  Pod: my-pod                                │           │
  │  │                                             │           │
  │  │  volumes:                                   │           │
  │  │    - name: my-storage                       │           │
  │  │      persistentVolumeClaim:                 │           │
  │  │        claimName: my-pvc ──────────┐        │           │
  │  │                                    │        │           │
  │  │  containers:                       │        │           │
  │  │    volumeMounts:                   │        │           │
  │  │      - name: my-storage ←──────────┘        │           │
  │  │        mountPath: /mnt/data                 │           │
  │  │                                             │           │
  │  │  컨테이너 내부:                              │           │
  │  │  /mnt/data/test.txt → "Hello Minikube!"     │           │
  │  └─────────────────────────────────────────────┘           │
  │           │                                                │
  │           ▼ 실제 저장 위치                                  │
  │  ┌─────────────────┐                                       │
  │  │  Node (minikube) │                                      │
  │  │  /mnt/data/      │  ← 실제 파일이 저장되는 곳             │
  │  │   test.txt       │                                      │
  │  └─────────────────┘                                       │
  └──────────────────────────────────────────────────────────────┘
```

### 4.11 실습: PVC 삭제 후 PV 상태 확인

```bash
# ──────────────────────────────────────────────
# PVC 삭제 → PV 상태 변화 확인
# ──────────────────────────────────────────────
# → PVC를 삭제하면 PV의 STATUS가 Bound → Released로 변경된다
# → Retain 정책이므로 PV와 데이터는 그대로 남아있다
# → Released 상태의 PV는 새 PVC에 자동 바인딩되지 않는다 (수동 정리 필요)
kubectl delete pvc my-pvc
kubectl get pv

# PV 재사용을 위한 초기화 (Retain 정책일 때)
# → Released 상태의 PV에 남아있는 이전 PVC 참조(claimRef)를 제거한다
# → 제거 후 STATUS가 Released → Available로 변경되어 새 PVC에 바인딩 가능
# → ⚠️ 데이터는 그대로 남아있으므로 필요시 수동으로 정리해야 한다
kubectl patch pv my-pv -p '{"spec":{"claimRef":null}}'

# 전체 클린업 (실습 리소스 정리)
# → Pod를 먼저 삭제해야 PVC/PV 삭제 시 Terminating에 빠지지 않는다
kubectl delete pod my-pod
kubectl delete pv my-pv
```

#### PV 상태 변화 흐름도

```
┌──────────────────────────────────────────────────────────────────┐
│                    PV STATUS 상태 변화                            │
└──────────────────────────────────────────────────────────────────┘

  kubectl apply -f pv.yaml
       │
       ▼
  ┌──────────┐  kubectl apply -f pvc.yaml   ┌──────────┐
  │ Available │ ──────────────────────────→  │  Bound   │
  │ (사용가능) │  PVC 조건 매칭 → 자동 바인딩  │ (사용 중) │
  └──────────┘                               └────┬─────┘
                                                   │
                                    kubectl delete pvc my-pvc
                                                   │
                                                   ▼
                                             ┌──────────┐
                                             │ Released  │
                                             │ (반환됨)  │
                                             └────┬─────┘
                                                  │
                              ┌────────────────────┤
                              │                    │
                    Retain 정책:             Delete 정책:
                    ┌──────────────┐      ┌──────────────┐
                    │ 데이터 보존   │      │ PV + 데이터   │
                    │ claimRef 제거 │      │ 자동 삭제     │
                    │ 후 재사용 가능│      │               │
                    └──────┬───────┘      └──────────────┘
                           │
                  kubectl patch pv
                  claimRef: null
                           │
                           ▼
                     ┌──────────┐
                     │ Available │  ← 다시 새 PVC에 바인딩 가능
                     └──────────┘
```

### 4.12 트러블슈팅: PV/PVC 삭제 안 됨 (Terminating 상태)

Pod가 PVC를 사용 중이면 삭제가 보류된다.

```
원인: Kubernetes의 보호 메커니즘 (Storage Object in Use Protection)
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│  kubectl delete pvc my-pvc    (PVC 삭제 시도)                    │
│       │                                                          │
│       ▼                                                          │
│  k8s 확인: "이 PVC를 사용하는 Pod가 있는가?"                      │
│       │                                                          │
│       ├── Pod 없음 → PVC 즉시 삭제 ✅                            │
│       │                                                          │
│       └── Pod 사용 중 → PVC STATUS: Terminating ⏳               │
│            │                                                     │
│            │  finalizer가 삭제를 막고 있음:                       │
│            │  "kubernetes.io/pvc-protection"                      │
│            │                                                     │
│            │  → Pod가 삭제될 때까지 대기                          │
│            │  → Pod 삭제 후 자동으로 PVC 삭제 완료                 │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

```bash
# ──────────────────────────────────────────────
# 해결 순서 (위에서부터 시도)
# ──────────────────────────────────────────────

# 1. PVC를 사용 중인 Pod 먼저 삭제
# → Pod가 PVC를 참조하고 있으므로 Pod를 먼저 제거해야 한다
# → Pod 삭제 후 PVC가 자동으로 삭제 완료되는 경우가 대부분
kubectl delete pod <pod-name>

# 2. PVC 상태 확인
# → Pod 삭제 후 STATUS가 Terminating → 사라지면 해결
# → 아직 Terminating이면 3단계로 진행
kubectl get pvc <pvc-name>

# 3. Finalizer 확인 및 제거 (YAML 편집)
# → metadata.finalizers 섹션에 있는 보호 항목을 삭제한다
# → 편집기에서 finalizers: [...] 전체를 지우고 저장
# → ⚠️ 보호 메커니즘을 우회하는 것이므로 데이터 유실에 주의
kubectl edit pvc <pvc-name>
# finalizers 섹션 삭제 후 저장

# 4. 강제 삭제 (최후 수단)
# → kubectl edit 없이 한 줄 명령어로 finalizer를 제거
# → PVC가 즉시 삭제된다
# → ⚠️ 운영 환경에서는 데이터가 정리되지 않은 상태에서 삭제될 수 있으므로 주의
kubectl patch pvc <pvc-name> -p '{"metadata":{"finalizers":null}}'
```

#### 올바른 리소스 삭제 순서

```
┌──────────────────────────────────────────────────────────────────┐
│                  리소스 삭제 순서 (안전한 방법)                    │
└──────────────────────────────────────────────────────────────────┘

  ※ 아래에서 위로 삭제하면 Terminating에 빠진다!
  ※ 위에서 아래로 순서대로 삭제해야 안전하다

  1단계: Pod 삭제        kubectl delete pod my-pod
       │
       ▼
  2단계: PVC 삭제        kubectl delete pvc my-pvc
       │                 → Pod가 없으므로 즉시 삭제됨
       ▼
  3단계: PV 삭제         kubectl delete pv my-pv
       │                 → PVC가 없으므로 즉시 삭제됨
       ▼
  완료 ✅

  ⚠️ 잘못된 순서:
  PV 삭제 → PVC가 아직 참조 중 → Terminating
  PVC 삭제 → Pod가 아직 사용 중 → Terminating
```

---

## 부록: k8s 핵심 용어 정리

| 용어 | 설명 |
|------|------|
| **Pod** | 스케줄링 가능한 가장 작은 단위. 1개 이상의 컨테이너 포함 |
| **Node** | 파드가 배포되는 물리/가상 머신 |
| **Service** | 파드에 대한 지속적 접근 제공 (로드 밸런싱, 서비스 디스커버리) |
| **Deployment** | 파드와 ReplicaSet의 선언적 업데이트 관리 |
| **ReplicaSet** | 파드 복사본 수를 유지하도록 보장 |
| **ConfigMap** | 구성 데이터를 키-값 쌍으로 저장 (비기밀) |
| **Secret** | 민감 정보를 안전하게 저장 (비밀번호, 토큰, 키) |
| **Volume** | 파드의 데이터 유지를 위한 저장 공간 |
| **Namespace** | 클러스터 내 자원을 논리적으로 분리 |
| **Ingress** | 외부 HTTP/HTTPS 트래픽을 내부 서비스로 라우팅 |
| **PV** | 클러스터 수준의 영구 스토리지 리소스 |
| **PVC** | 사용자의 스토리지 요청 (PV에 바인딩) |

---

## 부록: Lens (k8s IDE)

- Kubernetes 클러스터 관리를 위한 GUI 도구
- 주요 기능: 멀티 클러스터 관리, 실시간 모니터링, 리소스 CRUD, 통합 터미널
- 다운로드: https://k8slens.dev/
- kubeconfig 파일로 클러스터 추가 후 대시보드에서 리소스 관리

---

## 부록: Kubernetes vs AWS 인프라 용어 대비

> AWS에 익숙한 사용자를 위해 Kubernetes 개념을 AWS 서비스에 대비하여 정리한다.

### 클러스터 아키텍처

```
┌─ Kubernetes Cluster ─────────────────────────────────────┐
│                                                          │
│  ┌─ Master Node (Control Plane) ──┐                      │
│  │  API Server                    │                      │
│  │  etcd                          │    AWS로 치면?        │
│  │  Scheduler                     │    → EKS Control Plane│
│  │  Controller Manager            │      (AWS가 관리)     │
│  └────────────────────────────────┘                      │
│                                                          │
│  ┌─ Worker Node ──┐  ┌─ Worker Node ──┐                  │
│  │  kubelet       │  │  kubelet       │   AWS로 치면?     │
│  │  kube-proxy    │  │  kube-proxy    │   → EC2 인스턴스  │
│  │  ┌───┐ ┌───┐  │  │  ┌───┐ ┌───┐  │                   │
│  │  │Pod│ │Pod│  │  │  │Pod│ │Pod│  │                   │
│  │  └───┘ └───┘  │  │  └───┘ └───┘  │                   │
│  └────────────────┘  └────────────────┘                  │
└──────────────────────────────────────────────────────────┘
```

#### Master Node 구성요소

| K8s 구성요소 | AWS 대비 | 설명 |
|---|---|---|
| **API Server** | AWS API Gateway + AWS Console | 모든 요청의 접수 창구. `kubectl` 명령 = AWS Console에서 버튼 클릭 |
| **etcd** | DynamoDB (내부용) | 클러스터의 상태 DB. 현재 Pod 수, 위치 등을 기록 |
| **Scheduler** | EC2 Auto Placement | 빈 서버 찾아서 컨테이너 배치. EC2 시작 시 AWS가 물리 호스트를 고르는 것과 동일 |
| **Controller Manager** | Auto Scaling Group의 헬스체크 | 원하는 상태를 유지하는 감시자. ASG가 인스턴스 수를 유지하는 것과 같은 역할 |

#### Worker Node 구성요소

| K8s 구성요소 | AWS 대비 | 설명 |
|---|---|---|
| **Node** | EC2 인스턴스 | 컨테이너가 실제로 돌아가는 서버 |
| **kubelet** | EC2의 ECS Agent | 마스터 지시를 받아 컨테이너를 실행/관리하는 에이전트 |
| **kube-proxy** | Security Group + ENI | 네트워크 규칙 관리, 트래픽을 올바른 Pod로 전달 |

### Pod와 Deployment

```
AWS 세계                          K8s 세계
─────────                        ──────────

ECS Task Definition  ──────────→  Pod spec (YAML)
  "컨테이너를 어떻게 실행할지"        "컨테이너를 어떻게 실행할지"

ECS Task             ──────────→  Pod
  "실행 중인 컨테이너 묶음"           "실행 중인 컨테이너 묶음"

ECS Service          ──────────→  Deployment
  "Task를 N개 유지해줘"              "Pod를 N개 유지해줘"
  "롤링 업데이트 해줘"               "롤링 업데이트 해줘"

ASG (desired count)  ──────────→  ReplicaSet
  "EC2를 항상 3대 유지"              "Pod를 항상 3개 유지"
```

| K8s 개념 | AWS 대비 | 설명 |
|---|---|---|
| **Pod** | ECS Task | 가장 작은 실행 단위. 1개 이상의 컨테이너 묶음 |
| **Deployment** | ECS Service | Pod를 몇 개 유지하고, 어떻게 업데이트할지 선언 |
| **ReplicaSet** | ASG의 desired capacity | 항상 N개를 유지하는 규칙. 직접 만들 일은 거의 없음 |
| **Namespace** | AWS Account 또는 VPC | 리소스를 논리적으로 격리 (`dev` / `staging` / `prod`) |
| **kubectl** | AWS CLI | 명령줄 관리 도구 |

#### Pod 생명주기를 AWS로 비유

```
Pending   = EC2 "Pending" 상태 (AMI 다운로드, 인스턴스 시작 중)
Running   = EC2 "Running" 상태 (정상 동작)
Failed    = EC2 "Terminated" (비정상 종료)
Unknown   = EC2 Status Check Failed (통신 불가)
```

### Service와 Ingress

```
┌──────────────────────────────────────────────────────────────┐
│                    외부 사용자 (인터넷)                         │
└──────────────┬───────────────────────┬───────────────────────┘
               │                       │
     ┌─────────▼─────────┐   ┌────────▼──────────┐
     │  LoadBalancer      │   │  Ingress          │
     │  = AWS ALB/NLB     │   │  = ALB + 경로규칙   │
     └─────────┬──────────┘   └────────┬──────────┘
               │                       │
     ┌─────────▼──────────────────────▼───────────┐
     │  NodePort                                    │
     │  = EC2의 Security Group에서 특정 포트 오픈     │
     └─────────────────────┬───────────────────────┘
                           │
     ┌─────────────────────▼───────────────────────┐
     │  ClusterIP (기본)                             │
     │  = VPC 내부 Private IP (외부 접근 불가)         │
     │  = Internal ALB 또는 Service Discovery        │
     └─────────────────────────────────────────────┘
```

| K8s Service 타입 | AWS 대비 | 언제 사용? |
|---|---|---|
| **ClusterIP** | VPC 내부 통신 (Private Subnet) | DB, 내부 API처럼 외부 노출 불필요한 서비스 |
| **NodePort** | EC2 Security Group에서 30000번대 포트 오픈 | 개발/테스트용. 프로덕션에서는 거의 안 씀 |
| **LoadBalancer** | ALB / NLB | 외부 트래픽을 받아야 하는 서비스 |

#### Ingress = ALB의 Listener Rules

```
AWS ALB 설정                         K8s Ingress 설정
──────────                           ────────────────

ALB Listener Rule:                   Ingress Rule:
  IF host = "api.example.com"          host: api.example.com
    AND path = "/users/*"              path: /users
    THEN forward to → TG-A             backend: user-service:80

  IF host = "api.example.com"          host: api.example.com
    AND path = "/orders/*"             path: /orders
    THEN forward to → TG-B             backend: order-service:80

Target Group A  →  EC2들              Service A  →  Pod들
Target Group B  →  EC2들              Service B  →  Pod들
```

**Ingress = ALB + Listener Rules**, **Ingress Controller = ALB 자체(실행 엔진)**

#### Probe = Target Group Health Check

| K8s Probe | AWS 대비 | 역할 |
|---|---|---|
| **Liveness Probe** | EC2 Auto Recovery | 죽었으면 재시작 |
| **Readiness Probe** | ALB Target Group Health Check | 헬스체크 실패 시 트래픽 차단 |

### 볼륨과 PV/PVC

```
AWS 세계                              K8s 세계
─────────                            ──────────

EC2 Instance Store    ──────────→    emptyDir
  "EC2 종료하면 데이터 사라짐"           "Pod 삭제하면 데이터 사라짐"

EBS Volume            ──────────→    hostPath / PersistentVolume
  "EC2와 별개로 존재하는 디스크"         "Pod와 별개로 존재하는 디스크"

EFS (공유 파일시스템)   ──────────→    NFS Volume
  "여러 EC2가 동시에 마운트"            "여러 Pod가 동시에 마운트"
```

| K8s 개념 | AWS 대비 | 설명 |
|---|---|---|
| **PersistentVolume (PV)** | EBS Volume | 관리자가 미리 만들어 놓은 디스크 |
| **PersistentVolumeClaim (PVC)** | EC2에서 EBS Attach 요청 | "이 크기의 디스크 필요합니다" 요청. K8s가 맞는 PV를 찾아서 연결 |
| **StorageClass** | EBS 볼륨 타입 (gp2, gp3, io1) | 어떤 종류의 스토리지를 쓸지 정의. 동적 프로비저닝 시 자동 PV 생성 |
| **Reclaim Policy: Retain** | EBS DeleteOnTermination: false | EC2 종료해도 EBS 볼륨 보존 |
| **Reclaim Policy: Delete** | EBS DeleteOnTermination: true | EC2 종료 시 EBS도 같이 삭제 |

### 전체 요약 대비표

| K8s | AWS | 한 줄 요약 |
|---|---|---|
| Cluster | EKS Cluster | 전체 인프라 환경 |
| Master Node | EKS Control Plane | AWS가 알아서 관리해주는 두뇌 |
| Worker Node | EC2 | 실제 앱이 돌아가는 서버 |
| Pod | ECS Task | 컨테이너 실행 단위 |
| Deployment | ECS Service | Pod 개수 유지 + 롤링 업데이트 |
| ReplicaSet | ASG desired count | N개 유지 보장 |
| Service (ClusterIP) | Internal ALB / Private IP | 내부 통신용 |
| Service (NodePort) | SG 포트 오픈 | 개발용 외부 접근 |
| Service (LoadBalancer) | ALB / NLB | 프로덕션 외부 접근 |
| Ingress | ALB Listener Rules | URL/도메인 기반 라우팅 |
| Ingress Controller | ALB 자체 | 라우팅을 실행하는 엔진 |
| Liveness Probe | EC2 Auto Recovery | 죽으면 재시작 |
| Readiness Probe | ALB Health Check | 준비 안 되면 트래픽 차단 |
| Namespace | AWS Account / VPC | 리소스 논리 격리 |
| ConfigMap | SSM Parameter Store | 설정값 외부 관리 |
| Secret | Secrets Manager | 비밀 정보 관리 |
| emptyDir | EC2 Instance Store | 임시 스토리지 |
| PV | EBS Volume | 영구 디스크 |
| PVC | EBS Attach 요청 | "이 크기의 디스크 주세요" |
| NFS | EFS | 공유 파일 시스템 |
| kubectl | AWS CLI | 명령줄 관리 도구 |

> **핵심 차이**: AWS는 각 서비스를 **개별적으로 생성/연결**하지만, K8s는 **YAML 하나에 원하는 상태를 선언하면 시스템이 알아서 그 상태를 만들고 유지**한다. AWS CloudFormation으로 인프라를 선언적으로 관리하는 것과 비슷한 철학이다.