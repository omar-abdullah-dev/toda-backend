# ToDa Backend — Sequence Diagrams

## 1. User Registration & OTP Activation

```mermaid
sequenceDiagram
    actor Client
    participant AuthController
    participant AuthService
    participant OtpService
    participant EmailService
    participant UserDB as user_db (MySQL)

    Client->>AuthController: POST /api/v1/auth/register {name, email, password}
    AuthController->>AuthService: register(request)
    AuthService->>UserDB: existsByEmail(email)
    UserDB-->>AuthService: false
    AuthService->>UserDB: save User (BCrypt password, enabled=false)
    AuthService->>OtpService: generateAndSendActivationOtp(user)
    OtpService->>UserDB: invalidate old OTPs & save 5-digit OTP (5 min expiry)
    OtpService->>EmailService: sendActivationOtp(email, otp)
    AuthService-->>AuthController: 201 Created (MessageResponse)
    AuthController-->>Client: 201 Created

    Client->>AuthController: POST /api/v1/auth/activate?email=... (Header: OTP)
    AuthController->>AuthService: activate(email, otp)
    AuthService->>OtpService: verifyOtp(user, otp)
    OtpService->>UserDB: findLatestActiveOtpByUserId & mark used=true
    AuthService->>UserDB: update User (enabled=true)
    AuthController-->>Client: 200 OK ("Account activated successfully")
```

---

## 2. Login & JWT Generation

```mermaid
sequenceDiagram
    actor Client
    participant AuthController
    participant AuthService
    participant AuthManager as AuthenticationManager
    participant JwtService
    participant UserDB as user_db (MySQL)

    Client->>AuthController: POST /api/v1/auth/login {email, password}
    AuthController->>AuthService: login(request)
    AuthService->>AuthManager: authenticate(email, password)
    AuthManager->>UserDB: loadUserByUsername(email) & verify BCrypt + isEnabled()
    AuthManager-->>AuthService: Authenticated
    AuthService->>JwtService: createToken(user)
    JwtService-->>AuthService: Signed HS256 JWT (jti, sub, userId, role, exp)
    AuthService->>UserDB: save Token (revoked=false, expired=false)
    AuthService-->>AuthController: AuthResponse {token, userId, email, role}
    AuthController-->>Client: 200 OK + JWT
```

---

## 3. Authenticated ToDo Request (`todo-service` ↔ `user-service` `/checkToken`)

```mermaid
sequenceDiagram
    actor Client
    participant TodoFilter as TokenValidationFilter
    participant AuthClient as UserAuthClient (RestTemplate)
    participant UserService as user-service (/checkToken)
    participant UserDB as user_db (MySQL)
    participant TodoController
    participant TodoService
    participant TodoDB as todo_db (MySQL)

    Client->>TodoFilter: POST /api/v1/todos (Header: Authorization Bearer JWT)
    TodoFilter->>AuthClient: checkToken(authHeader)
    AuthClient->>UserService: GET /api/v1/auth/checkToken (Header: Authorization)
    UserService->>UserDB: Verify JWT signature, user enabled, token !revoked && !expired
    alt Token Valid
        UserService-->>AuthClient: 200 OK {valid: true, userId, email, role}
        AuthClient-->>TodoFilter: CheckTokenResponse
        TodoFilter->>TodoController: Set AuthenticatedUser in SecurityContextHolder
        TodoController->>TodoService: createTodo(userId, request)
        TodoService->>TodoDB: save Item + ItemDetails (user_id = userId)
        TodoDB-->>TodoService: Saved Item
        TodoController-->>Client: 201 Created (TodoResponse)
    else Token Invalid or Revoked
        UserService-->>AuthClient: 401 Unauthorized
        AuthClient-->>TodoFilter: InvalidTokenException
        TodoFilter-->>Client: 401 Unauthorized (ErrorResponse JSON)
    else user-service Offline
        AuthClient-->>TodoFilter: AuthServiceUnavailableException
        TodoFilter-->>Client: 503 Service Unavailable (ErrorResponse JSON)
    end
```

---

## 4. Forgot Password & Change Password

```mermaid
sequenceDiagram
    actor Client
    participant AuthController
    participant AuthService
    participant OtpService
    participant EmailService
    participant UserDB as user_db (MySQL)

    Client->>AuthController: POST /api/v1/auth/forgetPassword {email} (or JWT header)
    AuthController->>AuthService: forgetPassword(email, authHeader)
    AuthService->>OtpService: generateAndSendPasswordResetOtp(user)
    OtpService->>UserDB: invalidate old OTPs & save new 5-digit OTP
    OtpService->>EmailService: sendPasswordResetOtp(email, otp)
    AuthController-->>Client: 200 OK

    Client->>AuthController: POST /api/v1/auth/changePassword {email, newPassword, confirmPassword} (Header: OTP)
    AuthController->>AuthService: changePassword(request, otp, authHeader)
    AuthService->>OtpService: verifyOtp(user, otp)
    AuthService->>UserDB: update User.password (BCrypt)
    AuthService->>UserDB: revoke all valid tokens for user
    AuthController-->>Client: 200 OK ("Password changed successfully")
```

---

## 5. Logout & Subsequent Token Rejection

```mermaid
sequenceDiagram
    actor Client
    participant UserService as user-service
    participant UserDB as user_db (MySQL)
    participant TodoService as todo-service

    Client->>UserService: POST /api/v1/auth/logout (Header: Bearer JWT)
    UserService->>UserDB: set token.revoked = true, token.expired = true
    UserService-->>Client: 200 OK ("Logged out successfully")

    Client->>TodoService: GET /api/v1/todos (Header: same revoked JWT)
    TodoService->>UserService: GET /api/v1/auth/checkToken
    UserService->>UserDB: token.revoked == true
    UserService-->>TodoService: 401 Unauthorized
    TodoService-->>Client: 401 Unauthorized
```

---

## 6. Delete Account Flow

```mermaid
sequenceDiagram
    actor Client
    participant UserController
    participant UserService
    participant UserDB as user_db (MySQL)

    Client->>UserController: DELETE /api/v1/users/delete {password} (Header: Bearer JWT)
    UserController->>UserService: deleteAccount(authenticatedEmail, password)
    UserService->>UserDB: findByEmail(authenticatedEmail)
    UserService->>UserService: passwordEncoder.matches(password, user.password)
    alt Password Matches
        UserService->>UserDB: delete User (cascades to otp & jwt rows)
        UserController-->>Client: 204 No Content
    else Password Mismatch
        UserController-->>Client: 403 Forbidden ("Invalid password")
    end
```
