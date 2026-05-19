# Social-Microservices

Mạng xã hội nhỏ được xây dựng theo kiến trúc Microservices. Dự án tách biệt các chức năng (API Gateway, dịch vụ hồ sơ, dịch vụ chat, ...) để dễ mở rộng, triển khai độc lập và phát triển song song.

---
## Mục lục
- [Tổng quan](#tổng-quan)
- [Kiến trúc & Dịch vụ](#kiến-trúc--dịch-vụ)
- [Công nghệ chính](#công-nghệ-chính)
- [Yêu cầu trước khi chạy](#yêu-cầu-trước-khi-chạy)
- [Chạy dự án (local)](#chạy-dự-án-local)
- [Biến môi trường mẫu](#biến-môi-trường-mẫu)
- [API & Tài liệu](#api--tài-liệu)
- [Kiểm thử](#kiểm-thử)
- [Triển khai (Docker / K8s)](#triển-khai-docker--k8s)
- [Góp phần & Phong cách code](#góp-phần--phong-cách-code)
- [License](#license)

---
## Tổng quan
Dự án này là một ví dụ về hệ thống mạng xã hội nhỏ được triển khai bằng nhiều microservices. Mỗi service chịu trách nhiệm một phần chức năng (quản lý hồ sơ, chat realtime, routing/aggregation qua API Gateway, ...). Mục tiêu:
- Tách biệt trách nhiệm (separation of concerns)
- Dễ dàng mở rộng theo chiều ngang
- Triển khai độc lập từng service

---
## Kiến trúc & Dịch vụ
(Theo cấu trúc thư mục hiện có — cập nhật nếu thêm service mới)
- api-gateway: Cổng định tuyến tất cả endpoint, chịu trách nhiệm gateway-level concerns (auth forwarding, rate limiting, routing).
- profile-service: Quản lý dữ liệu người dùng (hồ sơ, avatar, thông tin cá nhân).
- chat-service: Chat realtime giữa người dùng (WebSocket / STOMP / Socket.IO).
- (Có thể mở rộng): auth-service, feed-service, notification-service, media-service,...

Giao tiếp giữa các service có thể sử dụng: REST (HTTP/JSON), gRPC, hoặc message broker (Kafka / RabbitMQ) để xử lý bất đồng bộ.

---
## Công nghệ chính
Dựa trên ngôn ngữ của repo:
- Backend: Java (thông thường dùng Spring Boot / Spring Cloud)
- Frontend / tiện ích: JavaScript (SPA — ví dụ React / Vue / Svelte tùy repo)
- Các công nghệ thường dùng trong mẫu này:
  - Spring Boot, Spring Cloud (Gateway, Config, Discovery)
  - Spring Security + JWT cho authentication/authorization
  - WebSocket / STOMP cho chat realtime
  - Cơ sở dữ liệu: PostgreSQL / MongoDB
  - Cache / Session: Redis
  - Message broker (tuỳ chọn): Kafka / RabbitMQ
  - Container: Docker, Docker Compose, Kubernetes
  - CI/CD: GitHub Actions / GitLab CI

Lưu ý: nếu repo đã có cấu hình cụ thể (ví dụ dùng Maven hoặc Gradle, hoặc frontend framework cụ thể), mình sẽ cập nhật README để phản ánh chính xác.

---
## Yêu cầu trước khi chạy
- Java 17+ (hoặc version tương ứng với dự án)
- Maven hoặc Gradle (tùy cấu hình)
- Node.js + npm/yarn (nếu có frontend)
- Docker & Docker Compose (nếu dùng container)
- (Tuỳ) PostgreSQL / MongoDB / Redis / RabbitMQ nếu bạn chạy bằng môi trường local, hoặc dùng Docker Compose để dựng nhanh

---
## Chạy dự án (local)

Cách 1 — chạy từng service (phát triển)
1. Clone repo:
   git clone https://github.com/duongnd2801/Social-Microservices.git
2. Vào thư mục service cần chạy, ví dụ profile-service:
   cd profile-service
3. Thiết lập biến môi trường (xem phần Biến môi trường mẫu)
4. Build & chạy:
   - Maven:
     mvn clean package
     java -jar target/*.jar
   - Hoặc trực tiếp:
     mvn spring-boot:run

Cách 2 — chạy toàn bộ bằng Docker Compose (khuyến nghị để dựng nhanh)
1. Tạo file `.env` hoặc chỉnh `docker-compose.yml`
2. Chạy:
   docker-compose up --build

(Thêm hướng dẫn cụ thể khi thấy file docker-compose.yml trong repo.)

---
## Biến môi trường mẫu
Ví dụ các biến môi trường phổ thông (tùy service mà thay đổi):
- SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/social
- SPRING_DATASOURCE_USERNAME=postgres
- SPRING_DATASOURCE_PASSWORD=secret
- SPRING_PROFILES_ACTIVE=local
- JWT_SECRET=changeme
- REDIS_HOST=redis
- RABBITMQ_HOST=rabbitmq

Đặt các biến này trong `.env` hoặc cấu hình secrets khi chạy trên môi trường CI/CD.

---
## API & Tài liệu
- Nếu service sử dụng Swagger / OpenAPI, truy cập:
  - http://{service-host}:{port}/swagger-ui.html
  - hoặc http://{service-host}:{port}/actuator
- Các endpoint chính sẽ được liệt kê ở từng service (folder) — mình có thể tự động sinh danh sách endpoints nếu bạn muốn.

Ví dụ mẫu (Profile):
- GET /api/profiles/{username} — Lấy thông tin hồ sơ
- POST /api/profiles — Tạo hoặc cập nhật hồ sơ

Chat (realtime):
- WebSocket endpoint: ws://{host}:{port}/ws
- Sử dụng STOMP cho subscribe/publish

---
## Kiểm thử
- Backend: mvn test (hoặc gradle test)
- Frontend: npm test / yarn test
- Tích hợp thêm các test e2e nếu có (Cypress, Playwright)

---
## Triển khai
- Docker: Dockerfile cho từng service, build image và push registry.
- Docker Compose: dùng cho môi trường staging/local.
- Kubernetes: manifests / Helm charts (nếu có), cấu hình secrets/ConfigMap cho env.

---
## Góp phần & Phong cách code
- Mở PR cho mọi thay đổi chức năng; viết mô tả rõ ràng và link issue nếu có.
- Viết unit test cho logic quan trọng.
- Tuân thủ code style của Java (Google Java Style hoặc Spring style) và ESLint cho JS.
- Review sẽ kiểm tra: bảo mật (validate input), logs, performance, test coverage.

---
## Tài nguyên & mở rộng
- Thêm auth-service riêng nếu muốn tách authentication/authorization.
- Dùng message broker (Kafka/RabbitMQ) để xử lý notification & feed bất đồng bộ.
- Thêm observability: Prometheus + Grafana, Zipkin hoặc Jaeger cho tracing.

---
## License
MIT License — cập nhật theo nhu cầu dự án.

---

Nếu bạn muốn mình cập nhật README từng service (api-gateway/README.md, chat-service/README.md) hoặc tạo PR thay vì commit trực tiếp lên nhánh mặc định, hãy báo mình biết.
