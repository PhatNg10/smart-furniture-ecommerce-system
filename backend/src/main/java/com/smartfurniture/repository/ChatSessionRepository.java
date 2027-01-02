package com.smartfurniture.repository;

import com.smartfurniture.dto.report.ResponseConsultedItem;
import com.smartfurniture.entity.ChatSession;
import com.smartfurniture.entity.enums.CampaignChannel;
import com.smartfurniture.entity.enums.ChatSessionStatus;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.ProductType;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Đọc ghi phiên chat tư vấn và lấy số liệu báo cáo từ chat. */
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    // Phiên đang chờ hoặc đang chat của khách, để khách mở lại trang vẫn thấy
    Optional<ChatSession> findFirstByCustomerIdAndStatusInOrderByIdDesc(Long customerId,
                                                                        Collection<ChatSessionStatus> statuses);

    // Phiên nhân viên đang tiếp
    Optional<ChatSession> findFirstByStaffIdAndStatus(Long staffId, ChatSessionStatus status);

    // Các yêu cầu đang chờ, ai mở chat trước thì đứng trước
    List<ChatSession> findByStatusOrderById(ChatSessionStatus status);

    // Lịch sử các cuộc chat đã có nhân viên nhận, điều kiện nào để trống thì bỏ qua
    @EntityGraph(attributePaths = {"customer", "staff", "product", "apartmentPackage"})
    @Query("""
            select s from ChatSession s join s.customer c
            where s.staff is not null
              and (:staffId is null or s.staff.id = :staffId)
              and (:customer is null
                   or c.fullName like concat('%', :customer, '%')
                   or c.username like concat('%', :customer, '%')
                   or c.email like concat('%', :customer, '%')
                   or c.phone like concat('%', :customer, '%'))
              and (:fromTime is null or s.createdAt >= :fromTime)
              and (:toTime is null or s.createdAt < :toTime)
            order by s.createdAt desc, s.id desc
            """)
    Page<ChatSession> search(Long staffId, String customer, LocalDateTime fromTime, LocalDateTime toTime,
                             Pageable pageable);

    // Các số liệu dưới đây lọc theo loại của sản phẩm được hỏi, và theo kênh quảng cáo khách từng bấm vào

    // Số khách đã mở chat
    @Query("""
            select count(distinct s.customer.id) from ChatSession s left join s.product p
            where s.createdAt >= :fromTime and s.createdAt < :toTime
              and (:productType is null or p.type = :productType)
              and (:channel is null or s.customer.id in (
                    select x.customer.id from EventLog x where x.sessionId in (
                        select e.sessionId from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                        where c.channel = :channel)))
            """)
    long countCustomersOpenedChat(LocalDateTime fromTime, LocalDateTime toTime, ProductType productType,
                                  CampaignChannel channel);

    // Số khách được nhân viên tư vấn
    @Query("""
            select count(distinct s.customer.id) from ChatSession s left join s.product p
            where s.createdAt >= :fromTime and s.createdAt < :toTime and s.acceptedAt is not null
              and (:productType is null or p.type = :productType)
              and (:channel is null or s.customer.id in (
                    select x.customer.id from EventLog x where x.sessionId in (
                        select e.sessionId from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                        where c.channel = :channel)))
            """)
    long countCustomersConsulted(LocalDateTime fromTime, LocalDateTime toTime, ProductType productType,
                                 CampaignChannel channel);

    // Số khách được tư vấn rồi đặt đơn, chỉ tính đơn có trạng thái truyền vào
    @Query("""
            select count(distinct s.customer.id) from ChatSession s left join s.product p
            where s.createdAt >= :fromTime and s.createdAt < :toTime and s.acceptedAt is not null
              and exists (select 1 from Order o
                          where o.customer = s.customer and o.createdAt >= s.createdAt and o.status in :statuses)
              and (:productType is null or p.type = :productType)
              and (:channel is null or s.customer.id in (
                    select x.customer.id from EventLog x where x.sessionId in (
                        select e.sessionId from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                        where c.channel = :channel)))
            """)
    long countCustomersOrderedAfterChat(LocalDateTime fromTime, LocalDateTime toTime,
                                        Collection<OrderStatus> statuses, ProductType productType,
                                        CampaignChannel channel);

    // Sản phẩm và gói được hỏi tư vấn nhiều nhất
    @Query("""
            select new com.smartfurniture.dto.report.ResponseConsultedItem(
                p.id, a.id, coalesce(p.name, a.name), count(s))
            from ChatSession s left join s.product p left join s.apartmentPackage a
            where s.createdAt >= :fromTime and s.createdAt < :toTime
              and (p.id is not null or a.id is not null)
              and (:productType is null or p.type = :productType)
              and (:channel is null or s.customer.id in (
                    select x.customer.id from EventLog x where x.sessionId in (
                        select e.sessionId from EventLog e join Campaign c on c.utmCampaign = e.utmCampaign
                        where c.channel = :channel)))
            group by p.id, a.id, p.name, a.name
            order by count(s) desc
            """)
    List<ResponseConsultedItem> findMostConsulted(LocalDateTime fromTime, LocalDateTime toTime,
                                                  ProductType productType, CampaignChannel channel, Limit limit);
}
