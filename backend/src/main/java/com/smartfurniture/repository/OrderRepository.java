package com.smartfurniture.repository;

import com.smartfurniture.dto.report.ResponseAverageOrderValue;
import com.smartfurniture.dto.report.ResponseCustomerLocation;
import com.smartfurniture.dto.report.ResponseRevenueByDate;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.entity.enums.CampaignChannel;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.ProductType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Đọc ghi đơn hàng và lấy số liệu báo cáo từ đơn. Các món trong đơn được lưu theo đơn. */
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Khóa đơn lại trong lúc sửa, để hai thao tác cùng lúc không ghi đè nhau (ví dụ tiền vừa đến và đơn vừa hết hạn)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(Long id);

    // Khách chỉ xem được đơn của mình
    Optional<Order> findByIdAndCustomerId(Long id, Long customerId);

    Page<Order> findByCustomerIdOrderByCreatedAtDesc(Long customerId, Pageable pageable);

    boolean existsByOrderCode(String orderCode);

    // Kiểm tra hóa đơn khi quét mã QR
    Optional<Order> findByVerifyCode(String verifyCode);

    // Nhân viên tìm và lọc đơn, điều kiện nào để trống thì bỏ qua
    @EntityGraph(attributePaths = "customer")
    @Query("""
            select o from Order o join o.customer c
            where (:keyword is null
                   or o.orderCode like concat('%', :keyword, '%')
                   or c.fullName like concat('%', :keyword, '%')
                   or c.phone like concat('%', :keyword, '%')
                   or o.receiverName like concat('%', :keyword, '%')
                   or o.receiverPhone like concat('%', :keyword, '%'))
              and (:status is null or o.status = :status)
              and (:fromTime is null or o.createdAt >= :fromTime)
              and (:toTime is null or o.createdAt < :toTime)
              and (:needsRefund = false
                   or (o.status in (CANCELLED, EXPIRED)
                       and (select coalesce(sum(case when p.type = REFUND then -p.amount else p.amount end), 0)
                            from Payment p where p.order = o and p.status = PAID) > 0)
                   or (o.status = RETURNED
                       and (select sum(i.lineTotal) from OrderItem i where i.order = o)
                         > (select coalesce(sum(p.amount), 0) from Payment p
                            where p.order = o and p.status = PAID and p.type = REFUND)))
            """)
    Page<Order> search(String keyword, OrderStatus status, LocalDateTime fromTime, LocalDateTime toTime,
                       boolean needsRefund, Pageable pageable);

    // Tìm đơn quá hạn thanh toán để chuyển sang hết hạn
    @Query("select o.id from Order o where o.status = :status and o.createdAt < :time order by o.id")
    List<Long> findIdsByStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime time);

    // Khách đã dùng voucher này chưa, không tính đơn đã hủy hoặc hết hạn
    @Query("""
            select count(o) > 0 from Order o
            where o.customer.id = :customerId and o.voucher.id = :voucherId
              and o.status not in (CANCELLED, EXPIRED)
            """)
    boolean hasUsedVoucher(Long customerId, Integer voucherId);

    // Khách đã mua sản phẩm này chưa, mua lẻ hoặc mua trong gói đều được, chỉ tính đơn đã hoàn tất
    @Query("""
            select count(o) > 0 from Order o join o.items i
            where o.customer.id = :customerId and o.status = COMPLETED
              and (i.product.id = :productId
                   or exists (select 1 from RoomItem r
                              where r.room.apartmentPackage = i.apartmentPackage and r.product.id = :productId))
            """)
    boolean hasPurchased(Long customerId, Long productId);

    // Gói này có nằm trong đơn nào chưa kết thúc không
    @Query("""
            select count(o) > 0 from Order o join o.items i
            where i.apartmentPackage.id = :packageId
              and o.status in (PENDING_PAYMENT, DEPOSITED, CONFIRMED, DELIVERING)
            """)
    boolean hasOpenOrderWithPackage(Integer packageId);

    // Doanh thu theo ngày của các đơn hoàn tất, không gồm phí vận chuyển
    @Query("""
            select new com.smartfurniture.dto.report.ResponseRevenueByDate(
                cast(o.completedAt as LocalDate), count(distinct o.id), sum(i.lineTotal))
            from Order o join o.items i left join i.product p
            where o.status = COMPLETED and o.completedAt >= :fromTime and o.completedAt < :toTime
              and (:productType is null or p.type = :productType)
              and (:channel is null or exists (
                    select 1 from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                    where e.order = o and e.eventName = PURCHASE and c.channel = :channel))
            group by cast(o.completedAt as LocalDate)
            order by cast(o.completedAt as LocalDate)
            """)
    List<ResponseRevenueByDate> findRevenueByDate(LocalDateTime fromTime, LocalDateTime toTime,
                                                  ProductType productType, CampaignChannel channel);

    // Giá trị trung bình của các đơn có mua gói, theo loại căn hộ
    @Query("""
            select new com.smartfurniture.dto.report.ResponseAverageOrderValue(
                t.type, count(t.orderId), cast(avg(t.total) as BigDecimal))
            from (select p.apartmentType as type, o.id as orderId,
                         (select sum(x.lineTotal) from OrderItem x where x.order.id = o.id) as total
                  from Order o join o.items i join i.apartmentPackage p
                  where o.status = COMPLETED and o.completedAt >= :fromTime and o.completedAt < :toTime
                    and (:channel is null or exists (
                          select 1 from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                          where e.order = o and e.eventName = PURCHASE and c.channel = :channel))
                  group by p.apartmentType, o.id) t
            group by t.type
            """)
    List<ResponseAverageOrderValue> findAverageValueByApartmentType(LocalDateTime fromTime, LocalDateTime toTime,
                                                                    CampaignChannel channel);

    // Vị trí giao của các đơn hoàn tất, để vẽ bản đồ khách hàng
    @Query("""
            select new com.smartfurniture.dto.report.ResponseCustomerLocation(o.lat, o.lng, o.ward.province.name)
            from Order o
            where o.status = COMPLETED and o.completedAt >= :fromTime and o.completedAt < :toTime
              and (:productType is null or exists (
                    select 1 from OrderItem i where i.order = o and i.product.type = :productType))
              and (:channel is null or exists (
                    select 1 from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                    where e.order = o and e.eventName = PURCHASE and c.channel = :channel))
            """)
    List<ResponseCustomerLocation> findCustomerLocations(LocalDateTime fromTime, LocalDateTime toTime,
                                                         ProductType productType, CampaignChannel channel);

    // Các đơn hoàn tất nằm sau một điểm trên biểu đồ, điều kiện nào để trống thì bỏ qua
    @EntityGraph(attributePaths = "customer")
    @Query("""
            select o from Order o
            where o.status = COMPLETED and o.completedAt >= :fromTime and o.completedAt < :toTime
              and (:productType is null or exists (
                    select 1 from OrderItem i where i.order = o and i.product.type = :productType))
              and (:apartmentType is null or exists (
                    select 1 from OrderItem i where i.order = o and i.apartmentPackage.apartmentType = :apartmentType))
              and (:channel is null or exists (
                    select 1 from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                    where e.order = o and e.eventName = PURCHASE and c.channel = :channel))
              and (:campaignId is null or exists (
                    select 1 from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                    where e.order = o and e.eventName = PURCHASE and c.id = :campaignId))
            """)
    Page<Order> findCompleted(LocalDateTime fromTime, LocalDateTime toTime, ProductType productType,
                              CampaignChannel channel, Integer campaignId, ApartmentType apartmentType,
                              Pageable pageable);
}
