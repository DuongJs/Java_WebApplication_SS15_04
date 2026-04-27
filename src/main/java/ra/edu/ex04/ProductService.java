package ra.edu.ex04;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    public String applyDiscountForCategory(String categoryName, Double discountPercentage) {

        // [Bẫy 1] Validate ngưỡng phần trăm: phải nằm trong [0, 100]
        boolean invalidDiscount = (discountPercentage == null)
                || (discountPercentage < 0)
                || (discountPercentage > 100);
        if (invalidDiscount) {
            throw new IllegalArgumentException(
                    "Lỗi: Phần trăm giảm giá phải nằm trong khoảng từ 0 đến 100.");
        }

        // Đẩy lệnh bulk-update xuống DB, nhận về số dòng bị tác động
        int affectedRows = productRepository.applyBatchDiscount(categoryName, discountPercentage);

        // [Bẫy 2] Danh mục không tồn tại / không có sản phẩm ACTIVE nào
        if (affectedRows == 0) {
            throw new RuntimeException(
                    "Không tìm thấy sản phẩm nào đang hoạt động trong danh mục '"
                            + categoryName + "' để cập nhật.");
        }

        return "Thành công! Đã áp dụng giảm giá " + discountPercentage
                + "% cho " + affectedRows + " sản phẩm.";
    }
}
