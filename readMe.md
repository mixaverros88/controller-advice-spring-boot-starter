# default-controller-advice-spring-boot-starter

A Spring Boot starter that provides sensible, production-ready `@RestControllerAdvice` defaults using
Spring 6's `ProblemDetail` (RFC 9457). Stop reinventing exception handling in every project — drop this
in and override only what you need.

---

## Features

- ✅ Zero-config — works out of the box
- ✅ Built on `ProblemDetail` (RFC 9457 / Spring 6+)
- ✅ Covers the most common exception categories out of the box
- ✅ Fully overridable — extend `BaseGlobalExceptionHandler` and replace any handler+
- ✅ Configurable via `application.properties` / `application.yml`
- ✅ Optional Hibernate module — activates only if Hibernate is on the classpath

---

## Requirements

| Dependency  | Version |
|-------------|---------|
| Java        | 17+     |
| Spring Boot | 3.x+    |
| Spring Web  | 6.x+    |

---

## Installation

**Maven**
```xml
<dependency>
    <groupId>io.github.yourusername</groupId>
    <artifactId>default-controller-advice-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

**Gradle**
```groovy
implementation 'io.github.yourusername:default-controller-advice-spring-boot-starter:1.0.0'
```

No `@EnableXxx` annotation required — auto-configured by Spring Boot.

---

## Default Exception Mappings

### Standard Spring / Jakarta

| Exception                                | HTTP Status                 | Notes                                    |
|------------------------------------------|-----------------------------|------------------------------------------|
| `MethodArgumentNotValidException`        | `400 Bad Request`           | Returns all field errors in the detail   |
| `ConstraintViolationException`           | `400 Bad Request`           | Returns path, invalid value, and message |
| `HttpMessageNotReadableException`        | `400 Bad Request`           | Malformed or unreadable request body     |
| `ValidationException`                    | `400 Bad Request`           |                                          |
| `HttpRequestMethodNotSupportedException` | `405 Method Not Allowed`    |                                          |
| `TooManyRequests`                        | `429 Too Many Requests`     |                                          |
| `ObjectOptimisticLockingFailureException`| `409 Conflict`              | Safe retry message returned              |
| `OptimisticLockingFailureException`      | `409 Conflict`              | Safe retry message returned              |
| `SQLException`                           | `400 Bad Request`           | Detail hidden, generic message returned  |
| `DataIntegrityViolationException`        | `400 Bad Request`           | Detail hidden, generic message returned  |
| `NullPointerException`                   | `500 Internal Server Error` | Detail hidden from response              |
| `NoSuchElementException`                 | `500 Internal Server Error` | Detail hidden from response              |
| `TimeoutException`                       | `500 Internal Server Error` | Detail hidden from response              |
| `RuntimeException`                       | `500 Internal Server Error` | Catch-all fallback, detail hidden        |

### Hibernate module (auto-activated if Hibernate is on classpath)

| Exception                     | HTTP Status                 | Notes                       |
|-------------------------------|-----------------------------|-----------------------------|
| `LazyInitializationException` | `500 Internal Server Error` | Detail hidden from response |
| `NonUniqueResultException`    | `500 Internal Server Error` | Detail hidden from response |
| `InstantiationException`      | `500 Internal Server Error` | Detail hidden from response |
| `PathElementException`        | `500 Internal Server Error` | Detail hidden from response |
| `PropertyValueException`      | `400 Bad Request`           |                             |

---

## Example Responses

**Validation error (`400`)**
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "[Field Name: email Message: must be a well-formed email address, Field Name: name Message: must not be blank]",
  "instance": "/api/users"
}
```

**Optimistic locking conflict (`409`)**
```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Row was updated or deleted by another user. Please refresh the page and try again",
  "instance": "/api/orders/42"
}
```

**Internal server error (`500`)**
```json
{
  "type": "about:blank",
  "title": "Internal Server Error",
  "status": 500,
  "detail": "Something Went Wrong. Please Try Again Later",
  "instance": "/api/payments"
}
```

---

## Configuration

```yaml
default-controller-advice:
  enabled: true
  internal-error-message: "Something Went Wrong. Please Try Again Later"
  include-stack-trace: false
  log-level-4xx: INFO
  log-level-5xx: ERROR
```

| Property                                           | Default                                        | Description                                |
|----------------------------------------------------|------------------------------------------------|--------------------------------------------|
| `default-controller-advice.enabled`                | `true`                                         | Set to `false` to disable entirely         |
| `default-controller-advice.internal-error-message` | `Something Went Wrong. Please Try Again Later` | Message returned for 5xx errors            |
| `default-controller-advice.include-stack-trace`    | `false`                                        | Include stack trace in response (dev only) |
| `default-controller-advice.log-level-4xx`          | `INFO`                                         | Log level for 4xx exceptions               |
| `default-controller-advice.log-level-5xx`          | `ERROR`                                        | Log level for 5xx exceptions               |

---

## Customization

### Option 1 — Override a specific handler

Extend `BaseGlobalExceptionHandler` and override only the methods you need.
The auto-configuration detects your subclass via `@ConditionalOnMissingBean` and backs off automatically.

```java
@RestControllerAdvice
public class MyExceptionHandler extends BaseGlobalExceptionHandler {

    public MyExceptionHandler(ExceptionHandlerProperties properties) {
        super(properties);
    }

    @Override
    public ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        // your custom validation error format
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
    }
}
```

### Option 2 — Add your own domain exceptions on top

```java
@RestControllerAdvice
public class MyExceptionHandler extends BaseGlobalExceptionHandler {

    public MyExceptionHandler(ExceptionHandlerProperties properties) {
        super(properties);
    }

    @ExceptionHandler(OrderNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail handleOrderNotFound(OrderNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(PaymentFailedException.class)
    @ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
    public ProblemDetail handlePaymentFailed(PaymentFailedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }
}
```

### Option 3 — Disable entirely

```yaml
default-controller-advice:
  enabled: false
```

---

## Why not Zalando Problem?

[Zalando Problem](https://github.com/zalando/problem-spring-web) is a solid library, but it requires
adopting the full Zalando `Problem` type model and has a heavier dependency footprint. This library
stays close to native Spring 6 idioms (`ProblemDetail`, `@RestControllerAdvice`) — no new types to learn,
no lock-in.

---

## Contributing

Contributions are welcome. Please open an issue before submitting a PR to discuss what you'd like to change.

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/my-handler`)
3. Commit your changes
4. Open a Pull Request

---

## License

[Apache License 2.0](LICENSE)