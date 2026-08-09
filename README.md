# OptiStock – Multi-Tenant SaaS Inventory Management System

**OptiStock** là hệ thống quản lý kho hàng đa chi nhánh/đa doanh nghiệp (Multi-Tenant SaaS Inventory) thông minh và hiện đại. Dự án được xây dựng với mục tiêu giúp các doanh nghiệp tối ưu hóa quy trình kiểm kê, lưu kho, bán hàng và hạch toán tài chính kế toán trên một nền tảng duy nhất, đảm bảo tính bảo mật và độc lập dữ liệu cao giữa các tenant.

---

## Mục lục
1. [Architecture & System Overview (Sơ đồ kiến trúc & Data Flow)](#1-architecture--system-overview-sơ-đồ-kiến-trúc--data-flow)
2. [Key Features (Tính năng nổi bật)](#2-key-features-tính-năng-nổi-bật)
3. [Tech Stack (Công nghệ sử dụng)](#3-tech-stack-công-nghệ-sử-dụng)
4. [Prerequisites & Environment Variables (Yêu cầu & Cấu hình)](#4-prerequisites--environment-variables-yêu-cầu--cấu-hình)
5. [Installation & Running Locally (Hướng dẫn cài đặt & Chạy ứng dụng)](#5-installation--running-locally-hướng-dẫn-cài-đặt--chạy-ứng-dụng)
6. [Testing (Hướng dẫn chạy Test Suite)](#6-testing-hướng-dẫn-chạy-test-suite)
7. [API Documentation (Danh sách API Endpoints chính)](#7-api-documentation-danh-sách-api-endpoints-chính)
8. [Project Structure (Cấu trúc thư mục)](#8-project-structure-cấu-trúc-thư-mục)
9. [Future Roadmap (Kế hoạch phát triển)](#9-future-roadmap-kế-hoạch-phát-triển)
10. [Contact & Author (Thông tin liên hệ)](#10-contact--author-thông-tin-liên-hệ)

---

## 1. Architecture & System Overview (Sơ đồ kiến trúc & Data Flow)

Hệ thống được thiết kế theo mô hình client-server phân tách rõ ràng. Dữ liệu giữa các doanh nghiệp (Tenant) được cô lập một cách logic (logical separation) trong cơ sở dữ liệu MongoDB bằng định danh `tenantId`.

### Sơ đồ kiến trúc hệ thống (System Architecture)

```mermaid
graph TD
    subgraph Client Layer
        ReactClient["React SPA (Vite + Ant Design)"]
    end

    subgraph API & Security Layer
        SpringSecurity["Spring Security (JWT, CORS, RBAC)"]
    end

    subgraph Application Service Layer
        AuthSvc["Auth Service (Local & Google OAuth2)"]
        OnboardSvc["Tenant Onboarding Service"]
        ProductSvc["Product & Inventory Service"]
        StocktakeSvc["Stocktaking & Voucher Service"]
        SalesSvc["Sales Order & ATP Checking"]
        FinanceSvc["Finance & Accounting Service"]
        ReportSvc["Report Service (Excel POI)"]
        EmailSvc["Email Event Publisher"]
    end

    subgraph Messaging & Queue
        RabbitMQ[("RabbitMQ Broker")]
        EmailListener["Email Listener (Consumer)"]
    end

    subgraph Database Layer
        MongoDB[("MongoDB Database")]
    end

    ReactClient -- HTTP / JSON --> SpringSecurity
    SpringSecurity --> AuthSvc
    SpringSecurity --> OnboardSvc
    SpringSecurity --> ProductSvc
    SpringSecurity --> StocktakeSvc
    SpringSecurity --> SalesSvc
    SpringSecurity --> FinanceSvc
    SpringSecurity --> ReportSvc
    
    EmailSvc -- Publish Event --> RabbitMQ
    RabbitMQ -- Consume --> EmailListener
    EmailListener -- SMTP --> GmailAPI["Gmail SMTP Server"]

    AuthSvc --> MongoDB
    OnboardSvc --> MongoDB
    ProductSvc --> MongoDB
    StocktakeSvc --> MongoDB
    SalesSvc --> MongoDB
    FinanceSvc --> MongoDB
    ReportSvc --> MongoDB
```

### Quy trình Onboarding Tenant & Phân tách dữ liệu (Tenant Onboarding Data Flow)

```mermaid
sequenceDiagram
    autonumber
    actor Owner as Tenant Owner (User)
    participant Client as React Frontend
    participant Gateway as Spring Security
    participant OnboardSvc as Onboarding Service
    participant RabbitMQ as RabbitMQ Queue
    participant DB as MongoDB

    Owner->>Client: Điền thông tin Doanh nghiệp & Industry Template (FMCG, Retail...)
    Client->>Gateway: POST /api/v1/onboarding/tenant (with JWT Bearer Token)
    Gateway->>Gateway: Xác thực JWT & lấy User Context
    Gateway->>OnboardSvc: Chuyển tiếp Request
    OnboardSvc->>DB: Kiểm tra User tồn tại trong hệ thống
    OnboardSvc->>OnboardSvc: Sinh mã tenantId (slug) & Khởi tạo Tenant mới
    OnboardSvc->>DB: Lưu Tenant & Thêm User vào danh sách TenantMember (Vai trò: OWNER)
    OnboardSvc->>OnboardSvc: Tải cấu hình Industry Template (Locations, Categories mẫu)
    OnboardSvc->>DB: Seed dữ liệu mẫu (Kho chính, Danh mục mẫu...)
    OnboardSvc->>RabbitMQ: Push EmailPayload vào Queue (optistock.email.queue)
    OnboardSvc-->>Client: Trả về 201 Created (Tenant ID & Workspace details)
    Client-->>Owner: Hiển thị giao diện Workspace mới thiết lập
    Note over RabbitMQ, DB: EmailListener tiêu thụ queue và gửi thư chào mừng & link kích hoạt đến user.
```

---

## 2. Key Features (Tính năng nổi bật)

- **Cơ chế Multi-Tenant Cô lập Dữ liệu**: Hỗ trợ nhiều doanh nghiệp đăng ký, khởi tạo và sử dụng hệ thống một cách độc lập trên cùng một hạ tầng cơ sở dữ liệu.
- **Mẫu Thiết lập Theo Ngành Hàng (Industry Templates)**: Tự động khởi tạo cấu hình kho bãi, danh mục sản phẩm, đơn vị đo lường mẫu dựa theo ngành kinh doanh lúc đăng ký (FMCG, Thời trang, Điện máy...).
- **Hệ Thống Phân Quyền Vai Trò (RBAC)**: Phân quyền truy cập rõ ràng và bảo mật giữa các vai trò trong tổ chức: *Owner (Chủ sở hữu)*, *Admin (Quản trị viên)*, *Manager (Quản lý kho)*, *Staff (Nhân viên)*, *Accountant (Kế toán)*.
- **Quy Trình Kiểm Kho Thông Minh (Stocktake Process)**: 
  - Nhân viên sử dụng camera trên điện thoại/máy tính quét mã **QR/Barcode** để kiểm đếm thực tế.
  - Gửi yêu cầu điều chỉnh (Voucher) lên hệ thống.
  - Quản lý duyệt phiếu điều chỉnh để hệ thống tự động cập nhật số lượng tồn kho thực tế, ghi nhận chênh lệch và cập nhật nhật ký kiểm kê (Audit Log).
- **Quản Lý Bán Hàng & Đặt Hàng (Sales & POS)**: Khởi tạo đơn hàng nhanh chóng, kiểm tra tồn kho khả dụng (ATP - Available-To-Promise), thanh toán đa hình thức (Tiền mặt, Chuyển khoản qua QR Code), quản lý lịch sử mua hàng của Khách hàng.
- **Báo Cáo Tài Chính & Kế Toán (Finance & Accounting)**: 
  - Thống kê doanh thu, chi phí, dòng tiền thực tế theo thời gian thực.
  - Tính toán giá trị tồn kho, giá vốn hàng bán (COGS) phục vụ nghiệp vụ kế toán kho.
- **Xử Lý Email Bất Đồng Bộ (Async Email Processing)**: Tích hợp RabbitMQ để gửi các email gửi lời mời tham gia workspace, gửi thông tin tài khoản, cảnh báo hết hàng bất đồng bộ, giúp tối ưu hóa thời gian phản hồi API.
- **Xuất Nhập Dữ Liệu Excel**: Tích hợp thư viện Apache POI giúp xuất báo cáo doanh thu, sản phẩm, và nhập hàng loạt danh sách sản phẩm nhanh chóng từ file Excel.

---

## 3. Tech Stack (Công nghệ sử dụng)

### Backend
- **Core Framework**: Java 21, Spring Boot 3.2.2
- **Database**: MongoDB (Spring Data MongoDB)
- **Message Broker**: RabbitMQ (Spring AMQP)
- **Security**: Spring Security, JWT (Json Web Token), Google OAuth 2.0 Client
- **Office Files**: Apache POI (Excel `.xlsx` import/export)
- **Mail**: Spring Mail (Gmail SMTP)
- **Build Tool**: Maven

### Frontend
- **Core Library**: React 19
- **Build Tool**: Vite (Fast HMR)
- **Design System**: Ant Design (v5)
- **Routing**: React Router v7
- **Charts**: Recharts (Visualizing inventory & finance metrics)
- **Scanner**: html5-qrcode (QR/Barcode camera scanning)
- **API Client**: Axios

---

## 4. Prerequisites & Environment Variables (Yêu cầu & Cấu hình)

### Yêu cầu cài đặt hệ thống (Prerequisites)
- **Java Development Kit (JDK)**: Phiên bản 21 trở lên
- **Node.js**: Phiên bản 18.x hoặc cao hơn (khuyên dùng LTS) và npm 9+
- **MongoDB**: Đã khởi chạy tại địa chỉ `mongodb://localhost:27017`
- **RabbitMQ**: Đang hoạt động trên cổng `5672` (hoặc cổng default)

### Cấu hình biến môi trường và Properties

#### Backend Configuration (`backend/src/main/resources/application.properties`)
```properties
# 1. Cấu hình cổng chạy ứng dụng
server.port=8080
spring.profiles.active=dev

# 2. Cơ sở dữ liệu MongoDB
spring.data.mongodb.uri=mongodb://localhost:27017/optistock_db

# 3. Khóa ký Token JWT (Phải đủ dài và bảo mật)
optistock.app.jwtSecret=OptiStockSecretKeyDungDeKyTokenJWTPhaiRatDaiVaBaoMat123456789!@#$%^&*()
optistock.app.jwtExpirationMs=86400000

# 4. Cấu hình Mail Server (Gmail SMTP)
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-gmail@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

# 5. Đăng nhập qua Google (OAuth2 Client)
google.client.id=your-google-oauth2-client-id.apps.googleusercontent.com

# 6. Cấu hình Broker RabbitMQ
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=user
spring.rabbitmq.password=password

# Tên Queue / Exchange gửi Email
optistock.rabbitmq.queue.email=optistock.email.queue
optistock.rabbitmq.exchange.email=optistock.email.exchange
optistock.rabbitmq.routingkey.email=optistock.email.routingkey
```

#### Frontend Configuration (`frontend/src/App.jsx` hoặc `.env`)
Hiện tại Frontend đang kết nối API cứng tại địa chỉ localhost. Để tối ưu hóa, bạn có thể triển khai file `.env` chứa các giá trị sau:
```env
VITE_API_BASE_URL=http://localhost:8080/api
VITE_GOOGLE_CLIENT_ID=your-google-oauth2-client-id.apps.googleusercontent.com
```

---

## 5. Installation & Running Locally (Hướng dẫn cài đặt & Chạy ứng dụng)

### Bước 1: Khởi động cơ sở dữ liệu và Broker
Đảm bảo **MongoDB** và **RabbitMQ** của bạn đã được khởi động và chạy bình thường:
```bash
# Ví dụ khởi động bằng Docker nếu có cài Docker Desktop
docker run -d --name mongodb -p 27017:27017 mongo:latest
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```

### Bước 2: Build & Chạy Backend
Di chuyển vào thư mục `backend` và chạy Maven:
```bash
cd backend
# Cài đặt các thư viện và biên dịch dự án
./mvnw clean install

# Khởi chạy server Spring Boot
./mvnw spring-boot:run
```
*Server Backend sẽ lắng nghe tại cổng `http://localhost:8080`.*

### Bước 3: Cài đặt & Chạy Frontend
Di chuyển vào thư mục `frontend`:
```bash
cd ../frontend
# Cài đặt các packages cần thiết
npm install

# Chạy frontend ở chế độ dev mode
npm run dev
```
*Vite sẽ khởi chạy dự án tại cổng mặc định `http://localhost:5173`.*

---

## 6. Testing (Hướng dẫn chạy Test Suite)

Dự án OptiStock có tích hợp kiểm thử đơn vị và kiểm thử tích hợp (Unit & Integration Testing) tại cả hai đầu backend.

### Chạy Test Suite tự động trên Spring Boot
Để chạy toàn bộ các bài test có sẵn trong thư mục `src/test/java` (bao gồm kiểm thử Onboarding với Mock dữ liệu MongoDB):
```bash
cd backend
./mvnw test
```

### Chạy kịch bản kiểm thử tích hợp Tenant Onboarding bằng Shell Script
Thư mục `backend` cung cấp một tệp script `tenant_onboarding_test.sh` dùng để giả lập và kiểm tra trực tiếp luồng API thiết lập Tenant:
1. Đảm bảo Backend Server đang chạy tại cổng `8080`.
2. Mở script `tenant_onboarding_test.sh` và dán JWT Token hợp lệ vào biến `JWT_TOKEN`.
3. Chạy lệnh:
```bash
bash tenant_onboarding_test.sh
```

---

## 7. API Documentation (Danh sách API Endpoints chính)

Tất cả các API nghiệp vụ kho (ngoại trừ Auth và Onboarding) đều yêu cầu cung cấp Header xác định không gian làm việc:
- `Authorization`: `Bearer <JWT_TOKEN>`
- `X-Workspace-Id`: `<tenantId_hoặc_workspaceId>`

| Nhóm chức năng | Phương thức | API Endpoint | Mô tả |
| :--- | :---: | :--- | :--- |
| **Xác thực (Auth)** | `POST` | `/api/auth/register` | Đăng ký tài khoản người dùng mới |
| | `POST` | `/api/auth/login` | Đăng nhập hệ thống, lấy JWT Token |
| | `POST` | `/api/auth/google` | Đăng nhập nhanh bằng tài khoản Google |
| **Onboarding** | `POST` | `/api/v1/onboarding/tenant` | Onboard Tenant mới: Tạo Workspace, cấu hình mặc định |
| **Quản lý kho** | `GET` | `/api/v1/workspaces/{tenantId}/products` | Lấy danh sách sản phẩm (có lọc, phân trang) |
| | `POST` | `/api/v1/workspaces/{tenantId}/products` | Thêm sản phẩm mới thủ công |
| | `POST` | `/api/v1/workspaces/{tenantId}/products/import` | Nhập danh sách sản phẩm hàng loạt từ file Excel |
| **Địa điểm** | `GET` | `/api/v1/workspaces/{tenantId}/locations` | Xem danh sách các vị trí / kho / kệ của tenant |
| **Kiểm kê (Staff)**| `GET` | `/api/v1/staff/stocktakes` | Nhân viên lấy danh sách lịch kiểm kê được giao |
| | `POST` | `/api/v1/staff/stocktakes/submit` | Nhân viên nộp kết quả đếm thực tế (quét mã vạch) |
| **Kiểm kê (Manager)**| `GET` | `/api/v1/manager/stocktakes` | Quản lý lấy danh sách phiếu kiểm kê cần duyệt |
| | `POST` | `/api/v1/manager/stocktakes/approve` | Quản lý duyệt điều chỉnh và cập nhật tồn kho live |
| **Bán hàng (Sales)** | `GET` | `/api/v1/sale/products/availability` | Lấy danh sách tồn kho khả dụng để chuẩn bị bán |
| | `POST` | `/api/v1/sale/orders` | Khởi tạo đơn bán hàng / hóa đơn mới |
| **Tài chính & BC** | `GET` | `/api/v1/workspaces/{workspaceId}/finance` | Lấy số liệu tài chính dòng tiền doanh thu / chi phí |
| | `GET` | `/api/v1/workspaces/{workspaceId}/reports/export` | Xuất báo cáo tồn kho tổng hợp định dạng Excel |

---

## 8. Project Structure (Cấu trúc thư mục)

```text
OptiStock/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/optistock/backend/
│   │   │   │   ├── config/          # Cấu hình bảo mật, RabbitMQ, Dữ liệu mẫu (Seeders)
│   │   │   │   ├── controller/      # REST API Controllers (Auth, Onboarding, Products, v.v.)
│   │   │   │   ├── dto/             # Data Transfer Objects đại diện payload Request/Response
│   │   │   │   ├── enums/           # Định nghĩa Enum trạng thái, phân quyền, kiểu địa điểm
│   │   │   │   ├── exception/       # Bộ bắt lỗi toàn cục (Global Exception Handlers)
│   │   │   │   ├── listener/        # Lắng nghe & xử lý hàng đợi RabbitMQ (EmailListener)
│   │   │   │   ├── model/           # Bộ các thực thể (Entities) lưu trữ trong MongoDB
│   │   │   │   ├── repository/      # Spring Data MongoDB Repositories
│   │   │   │   ├── security/        # JWT Filter, CORS, cấu hình phân quyền Security
│   │   │   │   ├── service/         # Xử lý Logic nghiệp vụ (Business Service Layer)
│   │   │   │   └── util/            # Lớp tiện ích bổ trợ (Context, Parser)
│   │   │   └── resources/
│   │   │       └── application.properties # Cấu hình môi trường chạy của dự án
│   │   └── test/                    # Thư mục kiểm thử (Unit test dịch vụ và API)
│   ├── pom.xml                      # Cấu hình dependency của Maven backend
│   └── tenant_onboarding_test.sh    # Script chạy thử nghiệm API onboarding
│
├── frontend/
│   ├── src/
│   │   ├── api/                     # Cấu hình Axios Client kết nối API backend
│   │   ├── assets/                  # Hình ảnh, tài nguyên tĩnh
│   │   ├── components/              # Các UI Components tái sử dụng (Bảng, Form, Modal)
│   │   ├── context/                 # Quản lý React Context (Xác thực, Tenant, Theme)
│   │   ├── layouts/                 # Layout chính: Sidebar, Header, Admin/Workspace Layout
│   │   ├── pages/                   # Các trang hiển thị chính
│   │   │   ├── workspace/           # Phân hệ Dashboard, Kho, Vị trí, Bán hàng, Kiểm kho, Tài chính
│   │   │   ├── Login/ Register/     # Giao diện đăng nhập, đăng ký tài khoản
│   │   │   └── TenantOnboarding/    # Quy trình đăng ký workspace doanh nghiệp
│   │   ├── routes/                  # Quản lý định tuyến (React Router Dom)
│   │   ├── styles/                  # Chứa tệp CSS mô-đun và cấu hình màu chủ đạo
│   │   └── utils/                   # Các hàm bổ trợ định dạng tiền tệ, ngày tháng
│   ├── package.json                 # Cấu hình thư viện và script npm của frontend
│   └── vite.config.js               # Cấu hình công cụ đóng gói Vite
└── package.json                     # Package chung toàn hệ thống
```

---

## 9. Future Roadmap (Kế hoạch phát triển)

- [ ] **Tích hợp công cụ tìm kiếm Elasticsearch**: Hỗ trợ tìm kiếm thông tin sản phẩm và lọc nâng cao cực nhanh cho các kho hàng quy mô hàng triệu SKU.
- [ ] **Tính năng Tối ưu Vị trí lưu trữ**: Gợi ý khu vực để hàng tối ưu dựa theo tần suất xuất/nhập hàng (Phân tích ABC-XYZ).
- [ ] **Mở rộng thanh toán SaaS**: Kết nối cổng thanh toán VNPAY, MOMO hoặc Stripe để tự động gia hạn gói dịch vụ (Subscription plans).
- [ ] **Ứng dụng Mobile Native**: Xây dựng ứng dụng di động dành riêng cho nhân viên kho thực hiện quét vạch và kiểm kho offline không cần mạng.

---

## 10. Contact & Author (Thông tin liên hệ)

Nếu bạn gặp khó khăn trong quá trình cài đặt hoặc có bất kỳ câu hỏi/góp ý nào để cải tiến dự án, vui lòng liên hệ:

- **Tác giả**: Tue Dinh
- **Email**: dinhcm123321@gmail.com
- **Dự án**: [OptiStock – Multi-Tenant SaaS Inventory](https://github.com/DinhCNTT/OptiStock-Multi-Tenant-SaaS-Inventory-)

---
*Chúc bạn có những trải nghiệm tuyệt vời khi vận hành thử nghiệm OptiStock!*
