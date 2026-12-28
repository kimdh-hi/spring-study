# springboot4 migration

- springboot 3.5.16 -> springboot 4.2.1

## launch script 제거

- https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide#embedded-executable-uber-jar-launch-scripts
- springboot 4.0 부터 launch script 제거됨

### 대상

- 완전 실행형 war/jar (fully executable jar/war)
- `ExecStart=/bin/sh -c "/some-path/app.war >> /some-path/tomcat/app.log"` 처럼 war를 직접 실행하는 경우
- 빌드 설정 (4.x에서는 삭제)
    - `pom.xml`: `<executable>true</executable>`
    - `build.gradle.kts`:
        
        ```kotlin
        tasks.named<BootWar>("bootWar") {
            launchScript()
        }
        ```
        

### 런치 스크립트란

- springboot가 war/jar 앞에 붙여 주던 셸 스크립트. `java -jar`를 대신 실행해 줌
- 런치 스크립트가 하던 일
    - java 찾기 (JAVA_HOME -> PATH -> /usr/bin/java 순 찾음)
    - war와 같은 경로의 `같은파일명.conf`를 `source`로 읽음
        - `JAVA_OPTS` -> `-jar` 앞에, `RUN_ARGS` -> war 뒤에 붙임
        - `umask` 같은 명령도 실행됨
    - war가 있는 디렉터리로 `cd` 후 실행
- 런치 스크립트 코드
    - https://github.com/spring-projects/spring-boot/blob/3.5.x/spring-boot-project/spring-boot-tools/spring-boot-loader-tools/src/main/resources/org/springframework/boot/loader/tools/launch.script

### 런치 스크립트 제거 이유

- Unix 계열 OS 전용이고 제약이 많았음
- springboot가 권장하는 효율적 배포(efficient deployment)와 충돌
    - uber jar(fat jar)를 그대로 실행하지 않고, 압축을 푼 구조에서 실행하는 방식을 권장
    - 중첩 jar 읽기 비용이 없어 시작 시간이 짧아짐 (시작 후 실행 속도는 동일)
    - AOT cache, CDS 사용에 유리
    - 4.2.0 전환에서는 선택사항
    
    ```
    java -Djarmode=tools -jar app.war extract   # 압축 풀기
    java -jar app/app.jar                       # 풀린 구조로 실행
    ```
    

## 수정 사항

### 1. env 파일 생성 (app.conf 대체)

`/path/app.env`

```bash
JAVA_OPTS="-Xmx2g -Drm_home=/DATA/WEB/remotemeeting -Xlog:gc:./logs/gc.log:time"
RUN_ARGS="--spring.config.additional-location=file:/path/config/application.properties --server.address=0.0.0.0"
```

- 문법 주의: `.conf`는 bash 스크립트, `.env`는 `이름=값` 목록
    - `JAVA_OPTS="$JAVA_OPTS ..."` 이어 붙이기 불가 -> 한 줄로 합치기
    - `umask` 등 명령 불가 -> 유닛 파일 `UMask=`로

### 2. 유닛 파일 수정 (`/etc/systemd/system/app.service`)

```
# 변경 전
ExecStart=/bin/sh -c "/path/app.war >> /path/tomcat/app.log"

# 변경 후
WorkingDirectory=/path            # 없으면 추가 (런치 스크립트의 cd 대체)
UMask=0027                        # .conf의 umask 대체
EnvironmentFile=/path/app.env     # .conf의 JAVA_OPTS, RUN_ARGS 대체
ExecStart=/bin/sh -c "exec /usr/lib/jvm/java-25/bin/java $JAVA_OPTS -jar /path/app.war $RUN_ARGS >> /path/tomcat/app.log"
```

- JDK 25 설치 경로는 서버에서 확인 후 기입 (배포판, 설치 방식에 따라 다름)
    - `ls /usr/lib/jvm/`
    - `/usr/lib/jvm/java-25/bin/java -version`
- 참고: Spring Boot 4.2는 Java 17 이상 필요, 27까지 호환

## pinpont agent 2.x jdk25 미지원

- 결론: pinpoint agent/collector 4.0.1로 업그레이드 이후 springboot4(jdk25) 배포
    - pinpoint 3.1.1부터 jdk25, spring7 호환 (공식 지원은 pinpoint 4.0.0부터)
- 기존 jdk17 + pinpoint 2.5.3(agent, collector 모두)
    - pinpoint agent/collector 2.5.3 사용중, springboot3.5.16(jdk17) -> springboot4.2.1(jdk25) 마이그레이션
    - pinpoint 2.5.3은 jdk19까지만 지원
    - jdk25 대상 pinpoint agent 추가시 아래 에러 발생되며 pinpoint 추적 코드가 포함되지 않고 원본 클래스가 실행
    - `java.lang.IllegalArgumentException: Unsupported class file major version 69`
- collector 만 2.5.3으로 두고 agent만 올리는 것도 미지원
    - agent 4.0.1 -> collector 데이터 전송방식 등 변경됨
- pinpoint 2.x도 jdk 17까지 지원하므로 springboot3.5.16, jdk17 조합 가능
- 단, springboot4.2.1, jdk17 인 경우 pinpoint 2.5.3 공식 미지원
    - 사용은 가능하지만 추적 누락 가능
    - pinpoint는 jdk코드 뿐만 아니라 spring 내부코드에서 추적코드를 넣는데 boot4(spring7) 에서 관련 코드 변경됨
    - https://github.com/pinpoint-apm/pinpoint/releases/tag/v3.1.1
        - Spring Framework 7 compatibility

### pinpoint docker

- legacy: https://github.com/pinpoint-apm/pinpoint-docker
    - archived
    - 2.5.3 이후 릴리즈 없음
- https://github.com/pinpoint-apm/pinpoint-kubernetes
    - 4.0.1 까지 릴리즈
    - k8s + helm 환경 대상
    - 단일서버에서 사용시 minikube 와 같은 소형 k8s 필요 (최소 8.3gib 메모리 필요)
- pinpint 개별 공식 이미지
    - https://hub.docker.com/r/pinpointdocker/pinpoint-web
    - https://hub.docker.com/r/pinpointdocker/pinpoint-collector
    - https://hub.docker.com/r/pinpointdocker/pinpoint-hbase
    - https://hub.docker.com/r/pinpointdocker/pinpoint-agent
- agent jar
    - https://github.com/pinpoint-apm/pinpoint/releases/tag/v4.0.1
    - pinpoint-agent-4.0.1.tar.gz