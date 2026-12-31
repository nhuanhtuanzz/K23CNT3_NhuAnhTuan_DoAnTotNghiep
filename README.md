# ElectroMart

## 1. Giới thiệu
ElectroMart là website thương mại điện tử chuyên kinh doanh
thiết bị điện tử, hỗ trợ khách hàng mua sắm và tư vấn sản phẩm
qua chatbot AI.

## 2. Chức năng chính

### Khách hàng
- Đăng ký, đăng nhập và quản lý tài khoản.
- Xem danh sách và chi tiết sản phẩm.
- Tìm kiếm, lọc sản phẩm theo danh mục và thương hiệu.
- Thêm sản phẩm vào giỏ hàng.
- Đặt hàng và thanh toán.
- Theo dõi lịch sử đơn hàng.
- Tư vấn sản phẩm bằng chatbot AI.

### Quản trị viên
- Quản lý sản phẩm và danh mục.
- Quản lý tài khoản người dùng.
- Quản lý đơn hàng và cập nhật trạng thái.
- Theo dõi thông tin bán hàng.

## 3. Công nghệ sử dụng
- Java 21
- Spring Boot 4.0.8
- Spring Data JPA
- MySQL
- Thymeleaf
- HTML, CSS, JavaScript
- Maven
- Ollama
- VNPay Sandbox

## 4. Yêu cầu cài đặt
- JDK 21
- MySQL Server
- Ollama nếu muốn sử dụng chatbot AI
- Internet để tải thư viện Maven trong lần chạy đầu tiên

## 5. Cấu trúc dự án

- src/main/java: Mã nguồn Java.
- src/main/resources: Giao diện và tài nguyên.
- src/main/resources/db/init.sql: Tệp khởi tạo cơ sở dữ liệu.
- rag-data: Dữ liệu phục vụ chatbot.
- docs: Tài liệu hướng dẫn bổ sung.
- pom.xml: Cấu hình Maven.

## 6. Hướng dẫn chạy trên Windows

### Bước 1
Giải nén mã nguồn dự án.

### Bước 2
Khởi động MySQL và nhập tệp cơ sở dữ liệu phù hợp:
src/main/resources/db/init.sql

### Bước 3
Mở src/main/resources/application.properties
và thiết lập kết nối MySQL theo máy đang sử dụng.

### Bước 4
Mở PowerShell tại thư mục chứa pom.xml.

Chạy lệnh

    .\mvnw.cmd spring-boot:run

### Bước 5
Truy cập website tại

http://localhost:8080

## 7. Chatbot AI
Khởi động Ollama và sử dụng các mô hình tương ứng
với cấu hình của ứng dụng.

## 8. Thanh toán VNPay
Cấu hình thông tin môi trường thử nghiệm VNPay
theo docs/VNPAY.md.

## 9. Tác giả
Nhữ Anh Tuấn
Lớp K23CNT3
