# ToDa Backend — UML Class Diagrams

## 1. `user-service` Class Diagram

```mermaid
classDiagram
    class User {
        -Long id
        -String name
        -String email
        -String password
        -String photoUrl
        -Role role
        -boolean enabled
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
        +getAuthorities()
        +getUsername() String
        +isEnabled() boolean
    }

    class Role {
        <<enumeration>>
        USER
        ADMIN
    }

    class Otp {
        -Long id
        -String otp
        -LocalDateTime expirationTime
        -boolean used
        -LocalDateTime createdAt
    }

    class Token {
        -Long id
        -String token
        -TokenType tokenType
        -boolean revoked
        -boolean expired
        -LocalDateTime createdAt
    }

    class TokenType {
        <<enumeration>>
        BEARER
    }

    class UserRepository {
        <<interface>>
        +findByEmail(String) Optional~User~
        +existsByEmail(String) boolean
    }

    class OtpRepository {
        <<interface>>
        +findLatestActiveOtpByUserId(Long) Optional~Otp~
        +findLatestActiveOtpByEmail(String) Optional~Otp~
        +findActiveOtpsByUserId(Long) List~Otp~
    }

    class TokenRepository {
        <<interface>>
        +findByToken(String) Optional~Token~
        +findAllValidTokensByUser(Long) List~Token~
    }

    class JwtService {
        -String secretKey
        -long expirationTime
        +createToken(User) String
        +extractEmail(String) String
        +extractUserId(String) Long
        +extractRole(String) String
        +isTokenValid(String, String) boolean
    }

    class EmailService {
        +sendActivationOtp(String, String) void
        +sendPasswordResetOtp(String, String) void
    }

    class OtpService {
        +generateAndSendActivationOtp(User) String
        +generateAndSendPasswordResetOtp(User) String
        +verifyOtp(User, String) void
    }

    class UserService {
        +getUserByEmail(String) UserProfileResponse
        +updateProfile(String, UpdateProfileRequest) UserProfileResponse
        +deleteAccount(String, String) void
    }

    class AuthService {
        +register(RegisterRequest) MessageResponse
        +activate(String, String) MessageResponse
        +regenerateOtp(String) MessageResponse
        +login(LoginRequest) AuthResponse
        +checkToken(String) CheckTokenResponse
        +forgetPassword(String, String) MessageResponse
        +changePassword(ChangePasswordRequest, String, String) MessageResponse
        +logout(String) MessageResponse
    }

    class UserDetailsServiceImpl {
        +loadUserByUsername(String) UserDetails
    }

    class JwtAuthorizationFilter {
        #doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
    }

    class AuthController
    class UserController

    User "1" --> "0..*" Otp : has
    User "1" --> "0..*" Token : owns
    User --> Role
    Token --> TokenType

    AuthController --> AuthService
    UserController --> UserService
    AuthService --> UserRepository
    AuthService --> TokenRepository
    AuthService --> JwtService
    AuthService --> OtpService
    OtpService --> OtpRepository
    OtpService --> EmailService
    UserService --> UserRepository
    UserDetailsServiceImpl --> UserRepository
    JwtAuthorizationFilter --> JwtService
    JwtAuthorizationFilter --> TokenRepository
    JwtAuthorizationFilter --> UserDetailsServiceImpl
```

---

## 2. `todo-service` Class Diagram

```mermaid
classDiagram
    class Item {
        -Long id
        -String title
        -Long userId
    }

    class ItemDetails {
        -Long id
        -String description
        -LocalDateTime createdAt
        -Priority priority
        -TaskStatus status
    }

    class Priority {
        <<enumeration>>
        HIGH
        MEDIUM
        LOW
    }

    class TaskStatus {
        <<enumeration>>
        PENDING
        COMPLETED
    }

    class ItemRepository {
        <<interface>>
        +findByUserId(Long, Pageable) Page~Item~
        +findByIdAndUserId(Long, Long) Optional~Item~
        +searchByTitle(Long, String, Pageable) Page~Item~
    }

    class TodoService {
        +createTodo(Long, CreateTodoRequest) TodoResponse
        +getTodos(Long, int, int, String, String) Page~TodoResponse~
        +getTodoById(Long, Long) TodoResponse
        +searchTodosByTitle(Long, String, int, int) Page~TodoResponse~
        +updateTodo(Long, Long, UpdateTodoRequest) TodoResponse
        +toggleTodoStatus(Long, Long) TodoResponse
        +deleteTodo(Long, Long) void
    }

    class UserAuthClient {
        -String userServiceBaseUrl
        +checkToken(String) CheckTokenResponse
    }

    class AuthenticatedUser {
        -Long userId
        -String email
        -String role
    }

    class TokenValidationFilter {
        #doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
    }

    class TodoController

    Item "1" --> "1" ItemDetails : owns
    ItemDetails --> Priority
    ItemDetails --> TaskStatus

    TodoController --> TodoService
    TodoController ..> AuthenticatedUser
    TodoService --> ItemRepository
    TokenValidationFilter --> UserAuthClient
    TokenValidationFilter ..> AuthenticatedUser
```
