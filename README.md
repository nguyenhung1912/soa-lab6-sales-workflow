# BÀI THỰC HÀNH SỐ 6: KẾT NỐI QUY TRÌNH VÀ KIỂM THỬ CÁC DỊCH VỤ

## Kiểm thử

- Giao diện web: http://localhost:8084
- Swagger UI: http://localhost:8084/swagger-ui/index.html
- Postman Collection: `postman/SOA_Lab6_Sales_Workflow.postman_collection.json`
- Đăng nhập bằng tài khoản đã cấu hình ở Auth Service (Lab 2 - cổng 8080) để lấy JWT Token.

## Danh sách API

| STT | Phương thức | URL                                   | Mô tả                                                        | Quyền truy cập |
| :-: | :---------: | :------------------------------------ | :----------------------------------------------------------- | :------------: |
|  1  |    `GET`    | `/api/workflow/health`                | Kiểm tra trạng thái 5 dịch vụ                                |   Công khai    |
|  2  |   `POST`    | `/api/workflow/auth/login`            | Đăng nhập lấy JWT Token (gọi cổng 8080)                      |   Công khai    |
|  3  |    `GET`    | `/api/workflow/products`              | Lấy danh sách sản phẩm (gọi cổng 8081)                       | Cần JWT Token  |
|  4  |   `POST`    | `/api/workflow/orders`                | Tạo đơn hàng, thêm sản phẩm và trừ tồn kho (cổng 8082, 8081) | Cần JWT Token  |
|  5  |    `PUT`    | `/api/workflow/orders/{id}/complete`  | Thanh toán, vận chuyển và cập nhật trạng thái đơn hàng       | Cần JWT Token  |
|  6  |   `POST`    | `/api/workflow/reports/generate`      | Tạo báo cáo đơn hàng và báo cáo sản phẩm (cổng 8083)         | Cần JWT Token  |
|  7  |   `POST`    | `/api/workflow/checkout/full`         | Chạy trọn gói từ tạo đơn đến tạo báo cáo                     | Cần JWT Token  |
|  8  |    `GET`    | `/api/workflow/analytics`             | Thống kê doanh thu, chi phí, lợi nhuận tổng hợp              | Cần JWT Token  |
|  9  |    `GET`    | `/api/workflow/reports/orders`        | Danh sách báo cáo đơn hàng                                   | Cần JWT Token  |
| 10  |    `GET`    | `/api/workflow/reports/orders/{id}`   | Chi tiết báo cáo một đơn hàng                                | Cần JWT Token  |
| 11  |    `GET`    | `/api/workflow/reports/products`      | Danh sách báo cáo sản phẩm                                   | Cần JWT Token  |
| 12  |    `GET`    | `/api/workflow/reports/products/{id}` | Chi tiết báo cáo một sản phẩm                                | Cần JWT Token  |
