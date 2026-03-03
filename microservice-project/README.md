# Microservice Architecture Guide & Flow Explanation

This document explains the core concepts, security flows, and configurations for our complete Spring Boot Microservice project. 

---

## 🏗️ 1. Complete Architecture & Request Flow

When a client (like a mobile app or a React web app) makes a request, it doesn't talk directly to your User, Product, or Order service. Instead, it talks to the **API Gateway**.

### The Journey of a Request (Client to Downstream Service):
1. **Client Request**: The client sends an HTTP request (e.g., `POST /api/orders`) to the API Gateway at `http://localhost:8080`.
2. **API Gateway Intercepts**: 
   - The Gateway checks its `application.yml` routes. It sees that `/api/orders` belongs to the `order-service`.
   - Before forwarding, the request hits the **Global Filters** (like our `LoggingFilter` and `JwtAuthenticationFilter`).
3. **Security Check (JWT Filter)**:
   - The `JwtAuthenticationFilter` looks for an `Authorization: Bearer <token>` header.
   - It validates the token using our `JwtUtil`.
   - If valid, it extracts the user's information (like `userId` and `email`).
   - *Crucial Step*: The Gateway **injects these details as HTTP Headers** (e.g., `X-User-Email`) into the request.
4. **Service Discovery (Eureka)**:
   - The Gateway asks Eureka ("Where is `order-service` running?").
   - Eureka replies with the exact IP and port (e.g., `localhost:8083`).
5. **Downstream Service**:
   - The Gateway forwards the request to the Order Service, including the injected headers.
   - The Order Service Controller reads the `X-User-Email` header to know exactly who is making the request without having to re-verify the JWT!
6. **Inter-Service Communication (Feign)**:
   - To calculate the total price, the Order Service needs to check the product price.
   - It uses a **Feign Client** to make an internal HTTP call from `order-service` to `product-service` (again, using Eureka to find it).
7. **Response**: The flow reverses, and the Gateway sends the final result back to the client.

---

## 🔒 2. Security Flow: Monolithic vs Microservices

### 🏢 In a Monolithic Application:
In a traditional single app (monolith), security is centralized:
1. **Request arrives at Tomcat (Server)**.
2. Hits **Spring Security Filter Chain** (like `UsernamePasswordAuthenticationFilter` or `JwtRequestFilter`).
3. Spring Security validates the credentials/token.
4. If valid, it saves the user details in the `SecurityContextHolder`.
5. Finally, the request reaches your **Controller**.

### 🕸️ In a Microservice Application:
In a microservice world, we *do not* want to put Spring Security token validation logic into every single microservice. It would be a nightmare to maintain. Instead:
1. **Authentication happens at the Gateway**: The API Gateway acts as the security bouncer. It validates the JWT for *all* microservices.
2. **Internal Trust**: The backend microservices (User, Product, Order) are hidden behind the Gateway. They trust the Gateway blindly.
3. **Header Passing**: Instead of using `SecurityContextHolder`, backend microservices figure out who the user is by reading HTTP headers (`@RequestHeader("X-User-Email")`) that the Gateway securely injected.
4. **Internal Security**: For extra security (in production), you would ensure your microservices only accept network traffic coming from the Gateway's internal IP address, or use internal mTLS, so no one can bypass the Gateway and access them directly.

## 🔐 4. End-to-End JWT Security Flow

This is how the security works from the moment a brand new user arrives, up until they successfully place an order.

### Phase 1: Registration (Creating the User)
1. **Client sends request**: `POST http://localhost:8080/auth/register` with `{ "name": "John", "email": "john@email.com", "password": "pass" }`
2. **API Gateway**: Sees the path starts with `/auth/`. Our `JwtAuthenticationFilter` is programmed to **skip** validation for `/auth/**` paths because you don't have a token yet when you are registering!
3. **User Service**: The Gateway forwards the request to `user-service` (Port 8081).
4. `AuthController` -> `AuthService`: 
   - Checks if the email already exists.
   - Hashes the password using `BCryptPasswordEncoder` (never store plain text!).
   - Saves the new user to the database.
5. **Token Creation**: `JwtUtil` generates a new JSON Web Token. It packs the `userId` and `role` securely inside the token payload, signs it with our secret key (`app.jwt.secret`), and sets an expiration time.
6. **Response**: The User Service sends the new token back through the Gateway to the Client.

### Phase 2: Login (Getting a Token)
1. **Client sends request**: `POST http://localhost:8080/auth/login` with email and password.
2. **API Gateway**: Again, skips the JWT filter because it's an `/auth/**` path. forwards to `user-service`.
3. **User Service**: 
   - Finds the user by email in the database.
   - Compares the provided password with the hashed password in the DB using `BCryptPasswordEncoder.matches()`. 
   - If they match, `JwtUtil` creates a brand new token just like in Registration.
4. **Response**: The token is returned to the client.

### Phase 3: Accessing Protected Resources (The JwtAuthenticationFilter)
Now the user wants to buy a product. They need to call a protected API: `POST http://localhost:8080/api/orders`.

1. **Client sends request**: Client MUST attach the token in the HTTP Headers: `Authorization: Bearer <their_token>`.
2. **API Gateway (The Bouncer)**: The request hits the `JwtAuthenticationFilter`. This is the most critical security file in the project.

#### 🕵️‍♂️ Deep Dive: What exactly happens inside `JwtAuthenticationFilter`?
Here is the step-by-step logic of the filter:
* **Step A (Path Check)**: Is this an `/auth/**` path? No, it's `/api/orders`. We must validate it.
* **Step B (Header Check)**: Does the request have an `Authorization` header starting with `Bearer `? If no -> `401 Unauthorized` (Block the request).
* **Step C (Token Extraction)**: Extract the actual token string (remove "Bearer ").
* **Step D (Token Validation)**: It passes the token to the Gateway's `JwtUtil.isTokenValid()`. 
  * The `JwtUtil` uses the exact same `app.jwt.secret` that the User Service used to create the token.
  * It checks if the signature matches (meaning the token wasn't tampered with) and if it has expired.
  * If invalid -> `401 Unauthorized`.
* **Step E (Claim Extraction)**: If valid, the Gateway reads the payload inside the token to uncover the user's `userId`, `email`, and `role`.
* **Step F (Header Injection - The Magic Hook)**: The Gateway modifies the incoming HTTP request. It adds **new custom headers**:
  * `X-User-Id: <id>`
  * `X-User-Email: john@email.com`
  * `X-User-Role: USER`
* **Step G (Forwarding)**: The Gateway sends this *modified* request to the `order-service` via Eureka.

### Phase 4: Product / Order Service Execution
1. **Order Service receives request**: The request arrives at the `OrderController`.
2. **Identify User**: Because the API Gateway already did the hard work of validating the token, the Order Service's Spring Security is turned off (configured to `permitAll()`). 
3. The `OrderController` simply reads the injected headers (`@RequestHeader("X-User-Email")` or via `HttpServletRequest.getHeader()`) to know who the user is.

#### ❓ Why use Headers here after the Security Check?
Even though the Gateway says "it's valid," the Order Service needs the headers for three reasons:
*   **Identity (Ownership)**: The Order Service needs to know *who* is buying. It takes the email from the `X-User-Email` header and saves it in the `Order` entity as the owner.
*   **Authorization (Filtering)**: When a user calls `/api/orders/my-orders`, the service uses the header to filter the database and show ONLY that user's orders, preventing them from seeing other people's data.
*   **Performance (Trust)**: Instead of the Order Service having to store the secret key and re-calculate/re-validate the JWT (which is slow), it trusts the Gateway's "Stamp of Approval" from the headers.

4. **Business Logic**: It creates the order under that user's email and returns a `201 Created` via the Gateway.

---

## 🧠 5. Points to Remember & Key Configurations per Service

Here is what you need to remember for each service when building a microservice architecture:

### 🌐 1. Eureka Server (Service Registry)
- **Think of this as:** The phonebook.
- **Key Annotation**: `@EnableEurekaServer` on the main class.
- **Key Config**: We must tell Eureka *not* to register itself as a client.
  ```yaml
  eureka:
    client:
      register-with-eureka: false # I am the server, don't register me
      fetch-registry: false       # Don't try to fetch data from another Eureka
  ```

### 🚪 2. API Gateway
- **Think of this as:** The front door bouncer & traffic cop.
- **Key Annotations**: None specific to Gateway routing (it's driven by `application.yml` and `@Component` on the filters).
- **Key Configs**: Routes are defined using `lb://` (Load Balancer) which tells the Gateway to look up the service name in Eureka instead of hardcoding IPs.
  ```yaml
  routes:
    - id: order-service
      uri: lb://order-service # Ask Eureka where this is!
      predicates:
        - Path=/api/orders/**
  ```
- **Filter Interface**: `GlobalFilter` and `Ordered`. (Used to intercept ALL requests entering the system).

### 👥 3. User Service, 📦 4. Product Service, 🛒 5. Order Service
- **Think of these as**: The actual business workers.
- **Key Annotations**:
  - `@EnableDiscoveryClient`: Tells the service "Wake up and tell Eureka you are alive." (Often optional in modern Spring Boot if Eureka starter is present, but good practice to include).
  - `@RestController`, `@Service`, `@Repository`: Standard Spring MVC/JPA annotations.
  - `@EntityListeners(AuditingEntityListener.class)`: Used alongside `@EnableJpaAuditing` to automatically fill in `createdAt` and `updatedAt` timestamps in the Database.

### 📞 Special Case: Inter-Service Communication (Order Service)
- **The Problem**: The Order Service only has a `productId`. It needs the `price` from the Product Service.
- **The Solution**: OpenFeign.
- **Key Annotations**:
  - `@EnableFeignClients` on the main class to turn on Feign.
  - `@FeignClient(name = "product-service")` on an interface to declare "I want to talk to the product service".
  - Inside the interface, we just write the method signature (like `@GetMapping("/api/products/{id}")`) and Feign auto-generates the HTTP request code for us behind the scenes!
