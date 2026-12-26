# redis-streams

## 구성

- Redis Streams 기반 비동기 작업 큐
- 소비: Spring Data Redis `StreamMessageListenerContainer`, 소비 그룹 `redis-streams`
- 전달 보장: 최대 1회, 실패 메시지 재시도 없음
- `StreamType` 1개 = 메시지 타입 1개 = 핸들러 1개 = stream 1개

## 처리 흐름

```
StreamPublisher --XADD MAXLEN ~ 50000--> stream
stream --XREADGROUP COUNT 16 BLOCK 2s--> StreamConsumers
StreamConsumers --핸들러별 가상 스레드--> StreamHandler.handle --성공, 실패, 만료 모두--> XACKDEL
```

## 구현 포인트

| 클래스 | 역할 |
|---|---|
| `StreamPublisher` | 메시지를 `payload` 필드의 JSON으로 발행 |
| `StreamConfig` | 폴링 컨테이너 빈 등록 |
| `StreamConsumers` | 소비 그룹 생성, 핸들러별 구독, 만료 판정, 종료 대기 |
| `StreamHandler` | 메시지 타입별 처리 로직, `concurrency`와 `maxAge` 정의 |
| `StreamMetrics` | `stream.messages` 카운터, `outcome` 태그로 결과 구분 |

- 처리 중 메시지는 PEL에 보관, 처리 후 `XACKDEL`로 PEL과 stream에서 원자적 제거
- `concurrency` 초과 시 폴링 스레드 대기로 다음 읽기 지연
- 소비 그룹은 id `0`부터 생성, 소비 시작 전 메시지도 처리
- 폴링 실패 시 1초 후 소비 그룹 재생성과 재시도
- `maxAge` 초과 메시지는 핸들러 호출 없이 WARN 로그 후 삭제
- 종료 시 처리 중 메시지를 최대 10초 대기

## 제약

- `XACKDEL` 지원을 위해 Redis 8.2 이상 필요
- 읽은 뒤 프로세스가 비정상 종료되면 해당 메시지는 재처리 없이 PEL과 stream에 잔류
- 유실이 허용되지 않는 작업은 `XAUTOCLAIM` 재처리 필요
- `MAXLEN` 초과 시 오래된 미처리 메시지부터 삭제

## 실행

- 애플리케이션: `localhost:6379` Redis 실행 후 `./gradlew bootRun`
- 테스트: Docker 실행 후 `./gradlew test`
- Rancher Desktop 테스트: `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock ./gradlew test`
