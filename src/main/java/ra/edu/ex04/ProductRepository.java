package ra.edu.ex04;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // clearAutomatically = true: dọn sạch Cache L1 của Hibernate sau khi UPDATE,
    // tránh trường hợp DB đã đổi nhưng entity trong Persistence Context vẫn giữ giá cũ
    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("UPDATE Product p " +
           "   SET p.price = p.price - (p.price * :discount / 100) " +
           " WHERE p.categoryName = :categoryName " +
           "   AND p.status = 'ACTIVE'")
    int applyBatchDiscount(@Param("categoryName") String categoryName,
                           @Param("discount") Double discountPercentage);
}
