## BCrypt

### BCrypt?

- 비밀번호 db 저장시 사용하는 해시 함수
- sha-256의 경우에도 db저장시 해시값을 저장하여 db에 평문이 노출되지 않도록 하지만 아래 두가지 문제가 있음
    - 해시 연산이 너무 빠름 (GPU 사용 시 초당 수십억 번)
    - 같은 비밀번호는 같은 해시가 됨 (기본적으로 salt 개념 없음. 단, 직접 salt 구현해서는 얼마든지 가능)
    - 즉, 무차별 대입/사전 공격 등에 매우 취약
- bcrypt 결과는 항상 60자 문자열
    - 예시: `$2b$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW`
    - `$2b$`: bcrypt 버전
    - `12$`: cost (2^12회 반복)
    - `R9h/cIPz0gi.URNNX3kh2O` (다음 22자): salt
    - `PST9/PgBkq...` (나머지 31자): 해시값
- sha-256 의 경우 salt 사용시 별도 컬럼에 salt 값을 저장 필요하고 해시 계산 비용도 고정된다.
    - PBKDF2 인코더(Password4j 기반) 사용하는 경우 `{salt}:{hash}` 형식 사용 가능하긴 함
- bcrypt 의 경우 한 개 컬럼에 salt, cost, hash 전부 다 저장되고, cost 를 통해 해시 계산 비용 조정이 가능하다

### bcrypt 특징

- salt
    - 128비트 무작위값(salt)을 해시 생성시 섞는다.
    - 동일 평문 passowrd 에 대해 매번 다른 해시가 생성된다.
    - salt 는 db에 평문으로 같이 저장된다.
    - 공격자가 salt 를 알아도 미리 계산한 해시 목록을 그대로 가져다 사용할 수 없다. (=> 해시 테이블 공격 대응)
    - 단, salt만으로는 한 개 해시에 대한 무차별 대입 공격은 막지 못한다. (=> cost 로 대응한다.)
- cost, strength
    - cost 가 1 오를 때마다 해시 계산을 위한 반복횟수는 2배 증가한다.
    - spring security strength(=cost) default: 10
        - https://docs.spring.io/spring-security/reference/api/java/org/springframework/security/crypto/bcrypt/BCryptPasswordEncoder.html
        - 4~31 지정 가능
    - cost 10 = 해시 하나를 계산하려면 섞기를 2^10 = 1,024번 반복
    - 컴퓨터 성능이 올라감에 따라 cost 를 올려가며 같은 수준의 보안 유지 가능 (Future-Adaptable)
    - 섞기: eksblowfish 방식으로 salt, 평문을 넣어 2^cost 번 섞는다. (자세한 암호학적 원리까지는 모름)
    - spring security 측은 암호를 검증하는데 약 1초가 걸리도록 하는 것을 권장한다.

### BCrypt cost 상향 조정

- 비밀번호 해시 계산에 1s가 걸리는 것을 권장하지만 spring security 기본값(10) 사용시 테스트 환경마다 다르겠지만 0.x~0.0x 소요
- Laravel 은 cost 기본값을 10에서 12로 상향 조정
    - https://github.com/laravel/laravel/pull/6245
    - python 측 bcrypt 라이브러리도 cost 기본값 12임
- spring 측에서 관련 이슈는 올라왔으나 기본값 10 유지중
    - 단, 문서상에 암호 계산 1s를 권장하므로 시스템에 맞춰 상향조정하라는 것으로 이해하면 될 듯
- cost(strength) 12로 상향조정하는 것 검토
    - 단, 기존 비밀번호에는 영향없음. 새 cost 는 새로 저장/변겨되는 비밀번호부터 적용
    - 10->12 상향시 계산시간 4배 증가

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);   // 10->12
}
```

## OWASP 비밀번호 저장시 권고사항

- https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- OWASP 기준 Argon2PasswordEncoder, SCryptPasswordEncoder 를 BCryptPasswordEncoder 대체하여 사용 검토 가능
    - OWASP는 Argon2id를 권장하고 Argon2id 를 사용하지 못하는 경우 scrypt를 사용하는 것을 권장.
    - bcrypt 는 레거시 시스템 사용 용도로 규정
- 단, 여전히 default 는 BCryptPasswordEncoder임

## Reference

- https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
- https://docs.spring.io/spring-security/reference/api/java/org/springframework/security/crypto/bcrypt/BCryptPasswordEncoder.html
- https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html