### Phần A: Phân tích & Đề xuất (đa giải pháp)

**1. Phân tích I/O**

* **Input — Service nhận từ Controller:**
    * `categoryName` (String): tên danh mục cần áp dụng giảm giá (ví dụ "Laptop").
    * `discountPercentage` (Double / BigDecimal): phần trăm giảm (ví dụ 15.0).
* **Output — kết quả Service trả ngược lên Controller:**
    * Một số nguyên (`int`) là số sản phẩm đã được cập nhật thành công.
    * Hoặc thông báo lỗi / Custom Exception nếu vướng các bẫy dữ liệu (ví dụ `IllegalArgumentException`, `ProductNotFoundException`).

**2. Hai hướng triển khai bằng Spring Data JPA**

* **Hướng 1 — Tải toàn bộ entity lên RAM rồi save lại (Fetch & Save):**
    * Gọi `findByCategoryNameAndStatus(categoryName, "ACTIVE")` để kéo cả 50.000 entity `Product` lên RAM.
    * Duyệt qua bằng `for` (hoặc Stream API), tính giá mới và `setPrice()` cho từng đối tượng.
    * Để Hibernate flush thông qua *Dirty Checking* (tự lưu khi `@Transactional` kết thúc), hoặc gọi tường minh `saveAll(productList)` để đẩy tất cả xuống DB.
* **Hướng 2 — Bulk Update bằng JPQL ngay tại DB:**
    * Không tải entity lên Java. Chỉ cần khai báo một method trong `ProductRepository` đi kèm `@Modifying` + `@Query`.
    * Câu lệnh JPQL: `UPDATE Product p SET p.price = p.price - (p.price * :discount / 100) WHERE p.categoryName = :categoryName AND p.status = 'ACTIVE'`.
    * Chính DB sẽ quét và thay đổi dữ liệu, hàm trả về số nguyên `int` chính là số dòng bị ảnh hưởng.

---

### Phần B: So sánh và lựa chọn

**1. Bảng so sánh**

| Tiêu chí | Hướng 1 (Fetch & Save trên RAM) | Hướng 2 (Bulk Update qua JPQL) |
| :--- | :--- | :--- |
| **Tiêu thụ bộ nhớ** | **Rất tốn (nguy hiểm):** phải tạo và giữ 50.000 Java Object trong RAM, dễ ăn `OutOfMemoryError` (OOM) làm sập tiến trình. | **Cực thấp (tối ưu):** không entity nào được nạp lên RAM, ứng dụng chỉ gửi xuống DB một chuỗi SQL kèm tham số. |
| **Tốc độ & số lệnh SQL** | **Chậm:** sinh 1 lệnh `SELECT` lấy 50k record + 50.000 lệnh `UPDATE` (kể cả khi bật batch-size, lượng I/O qua mạng vẫn rất lớn). | **Nhanh:** chỉ một lệnh `UPDATE` duy nhất chạy ngay phía DB. |
| **Rủi ro lệch dữ liệu (Persistence Context)** | **Thấp:** entity trên RAM được sửa song song với DB, cache L1 của Hibernate vẫn nhất quán. | **Cao:** DB thay đổi "ngầm" còn cache L1 của Hibernate không hề biết. Nếu method khác đang giữ entity cũ, dữ liệu sẽ lệch. Cần thêm `clearAutomatically = true`. |

**2. Kết luận lựa chọn:** Với khối lượng 50.000 bản ghi, **Hướng 2 (Bulk Update bằng JPQL)** là lựa chọn bắt buộc. Hướng 1 hoặc làm sập server, hoặc kéo dài hàng phút mới xong — quá rủi ro cho các đợt cao điểm như Black Friday.

---

### Phần C: Thiết kế & triển khai code

**1. Luồng logic phía Service:**

1. **[Bẫy 1]** Validate `discountPercentage`: nếu `< 0` hoặc `> 100`, ném `IllegalArgumentException("Phần trăm giảm giá không hợp lệ")` và dừng ngay.
2. Nếu OK, gọi xuống Repository hàm `bulkUpdatePrice` với `categoryName` và `discountPercentage`.
3. Repository trả về `int updatedRows` — là số sản phẩm đã đổi giá.
4. **[Bẫy 2]** Kiểm tra `updatedRows`: nếu `== 0` nghĩa là sai tên danh mục hoặc danh mục đó không có sản phẩm nào ACTIVE — ném `CategoryEmptyException("Không tìm thấy sản phẩm nào để cập nhật")`.
5. Nếu `updatedRows > 0`, trả về Controller chuỗi thông báo "Cập nhật thành công X sản phẩm".
