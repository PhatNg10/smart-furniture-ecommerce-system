package com.smartfurniture.service;

import com.smartfurniture.dto.chatmessage.ResponseChatMessage;
import com.smartfurniture.dto.chatsession.ChatEventType;
import com.smartfurniture.dto.chatsession.RequestSearchChat;
import com.smartfurniture.dto.chatsession.RequestStartChat;
import com.smartfurniture.dto.chatsession.ResponseChatEvent;
import com.smartfurniture.dto.chatsession.ResponseChatRequest;
import com.smartfurniture.dto.chatsession.ResponseChatSession;
import com.smartfurniture.dto.chatsession.ResponseStaffChatState;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.entity.ChatMessage;
import com.smartfurniture.entity.ChatSession;
import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.enums.ChatSender;
import com.smartfurniture.entity.enums.ChatSessionStatus;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.ChatMessageRepository;
import com.smartfurniture.repository.ChatSessionRepository;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.repository.StaffRepository;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.UserRole;
import com.smartfurniture.websocket.ChatNotifier;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Chat tư vấn: chia yêu cầu lần lượt cho nhân viên đứng đầu hàng đợi và chuyển tin nhắn giữa hai bên.
 * Các hàm đổi trạng thái chạy lần lượt (synchronized) để hai nhân viên không cùng nhận một khách.
 */
@Service
@RequiredArgsConstructor
public class ChatService {

    /** Thời gian một nhân viên được giữ yêu cầu trước khi chuyển cho người khác. */
    private static final Duration OFFER_TIME = Duration.ofSeconds(15);
    /** Khách chờ quá thời gian này thì báo không có người nhận. */
    private static final Duration MAX_WAIT = Duration.ofMinutes(2);
    private static final int PAGE_SIZE = 20;
    /** Số tin cũ khách xem lại được trong khung chat. */
    private static final int CUSTOMER_HISTORY_SIZE = 200;
    private static final List<ChatSessionStatus> OPEN_STATUSES =
            List.of(ChatSessionStatus.WAITING, ChatSessionStatus.ACTIVE);

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;
    private final ProductRepository productRepository;
    private final ApartmentPackageRepository packageRepository;
    private final ChatNotifier chatNotifier;
    private final TransactionTemplate transaction;

    // Yêu cầu đang nằm ở nhân viên nào, tìm theo id của phiên chat. Chỉ cần nhớ trong vài giây nên không lưu CSDL
    private final Map<Long, Offer> offers = new HashMap<>();

    // ----- Khách -----

    public synchronized ResponseChatSession start(Long customerId, RequestStartChat form) {
        Long sessionId = transaction.execute(status -> {
            if (findOpenSession(customerId).isPresent()) {
                throw new ApiException(HttpStatus.CONFLICT, "Đang có một cuộc chat chưa kết thúc");
            }
            ChatSession session = new ChatSession();
            session.setCustomer(customerRepository.getReferenceById(customerId));
            session.setStatus(ChatSessionStatus.WAITING);
            if (form.productId() != null) {
                session.setProduct(productRepository.findById(form.productId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm")));
            }
            if (form.packageId() != null) {
                session.setApartmentPackage(packageRepository.findById(form.packageId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy gói căn hộ")));
            }
            chatSessionRepository.save(session);
            saveMessage(session, ChatSender.CUSTOMER, form.question());
            return session.getId();
        });
        dispatch();
        return transaction.execute(status -> toResponse(findSession(sessionId)));
    }

    /** Phiên đang mở của khách, để trống nếu không có. */
    public Optional<ResponseChatSession> getCurrent(Long customerId) {
        return transaction.execute(status -> findOpenSession(customerId).map(this::toResponse));
    }

    /** Tin nhắn trong mọi cuộc chat của khách, để khung chat vẫn giữ nội dung sau khi kết thúc. */
    public List<ResponseChatMessage> getHistory(Long customerId) {
        return transaction.execute(status -> chatMessageRepository
                .findLatestByCustomer(customerId, Limit.of(CUSTOMER_HISTORY_SIZE)).reversed().stream()
                .map(this::toResponse).toList());
    }

    // ----- Lịch sử chat của nhân viên -----

    /** Để trống staffId nếu xem của mọi nhân viên. */
    public ResponsePage<ResponseChatSession> search(Long staffId, RequestSearchChat filter, int page) {
        return transaction.execute(status -> ResponsePage.from(chatSessionRepository.search(staffId,
                ProductService.blankToNull(filter.customer()),
                filter.fromDate() == null ? null : filter.fromDate().atStartOfDay(),
                filter.toDate() == null ? null : filter.toDate().plusDays(1).atStartOfDay(),
                PageRequest.of(page, PAGE_SIZE)).map(this::toResponse)));
    }

    /** Quản trị viên xem được mọi cuộc chat. */
    public List<ResponseChatMessage> getMessagesForAdmin(Long sessionId) {
        return transaction.execute(status -> toMessages(findSession(sessionId)));
    }

    // ----- Nhân viên -----

    public ResponseStaffChatState getState(Long staffId) {
        ResponseChatRequest request = findRequest(staffId);
        return transaction.execute(status -> new ResponseStaffChatState(
                staffRepository.findById(staffId).orElseThrow().getChatQueueAt() != null,
                request,
                chatSessionRepository.findFirstByStaffIdAndStatus(staffId, ChatSessionStatus.ACTIVE)
                        .map(this::toResponse).orElse(null)));
    }

    /** Bắt đầu trực, đứng cuối hàng đợi. Đang trực rồi thì giữ nguyên chỗ. */
    public synchronized void goOnline(Long staffId) {
        transaction.executeWithoutResult(status -> {
            Staff staff = staffRepository.findById(staffId).orElseThrow();
            if (staff.getChatQueueAt() == null) {
                staff.setChatQueueAt(LocalDateTime.now());
            }
        });
        dispatch();
    }

    /** Ngừng trực. Yêu cầu đang chờ người này được chuyển cho người khác, cuộc chat đang tiếp vẫn giữ. */
    public synchronized void goOffline(Long staffId) {
        transaction.executeWithoutResult(status ->
                staffRepository.findById(staffId).ifPresent(staff -> staff.setChatQueueAt(null)));
        if (offers.values().removeIf(offer -> offer.staffId().equals(staffId))) {
            dispatch();
        }
    }

    /** Hệ thống vừa khởi động lại nên chưa nhân viên nào kết nối. */
    public synchronized void setAllStaffOffline() {
        transaction.executeWithoutResult(status -> staffRepository.findByChatQueueAtIsNotNull()
                .forEach(staff -> staff.setChatQueueAt(null)));
    }

    public synchronized ResponseChatSession accept(Long sessionId, Long staffId) {
        checkOffer(sessionId, staffId);
        ResponseChatSession response = transaction.execute(status -> {
            ChatSession session = findSession(sessionId);
            session.setStaff(staffRepository.getReferenceById(staffId));
            session.setStatus(ChatSessionStatus.ACTIVE);
            session.setAcceptedAt(LocalDateTime.now());
            ResponseChatSession result = toResponse(session);
            notifyBoth(session, new ResponseChatEvent(ChatEventType.ACCEPTED, sessionId, null, result, null));
            return result;
        });
        offers.remove(sessionId);
        return response;
    }

    /** Từ chối thì xuống cuối hàng đợi, yêu cầu chuyển cho người kế tiếp. */
    public synchronized void decline(Long sessionId, Long staffId) {
        checkOffer(sessionId, staffId);
        offers.remove(sessionId);
        transaction.executeWithoutResult(status -> moveToEndOfQueue(staffId));
        dispatch();
    }

    // ----- Cả hai bên -----

    public List<ResponseChatMessage> getMessages(Long sessionId, CurrentUser user) {
        return transaction.execute(status -> toMessages(findOwnSession(sessionId, user)));
    }

    public ResponseChatMessage sendMessage(Long sessionId, CurrentUser user, String content) {
        return transaction.execute(status -> {
            ChatSession session = findOwnSession(sessionId, user);
            if (session.getStatus() != ChatSessionStatus.ACTIVE) {
                throw new ApiException(HttpStatus.CONFLICT, "Cuộc chat chưa bắt đầu hoặc đã kết thúc");
            }
            ChatSender sender = isCustomer(user) ? ChatSender.CUSTOMER : ChatSender.STAFF;
            ResponseChatMessage message = toResponse(saveMessage(session, sender, content));
            notifyBoth(session, new ResponseChatEvent(ChatEventType.MESSAGE, sessionId, null, null, message));
            return message;
        });
    }

    /** Kết thúc cuộc chat. Khách cũng dùng để thôi chờ khi chưa có người nhận. */
    public synchronized void close(Long sessionId, CurrentUser user) {
        transaction.executeWithoutResult(status -> {
            ChatSession session = findOwnSession(sessionId, user);
            if (!OPEN_STATUSES.contains(session.getStatus())) {
                return;
            }
            session.setStatus(ChatSessionStatus.CLOSED);
            session.setClosedAt(LocalDateTime.now());
            notifyBoth(session, new ResponseChatEvent(ChatEventType.CLOSED, sessionId, null, toResponse(session), null));
            if (session.getStaff() != null) {
                moveToEndOfQueue(session.getStaff().getId());
            }
        });
        Offer offer = offers.remove(sessionId);
        if (offer != null) {
            notifyRequestEnded(offer.staffId(), sessionId);
        }
        dispatch();
    }

    // ----- Chia yêu cầu -----

    /** Chia các yêu cầu đang chờ cho nhân viên rảnh. Được gọi mỗi giây và sau mỗi thay đổi. */
    public synchronized void dispatch() {
        transaction.executeWithoutResult(status -> {
            LocalDateTime now = LocalDateTime.now();
            for (ChatSession session : chatSessionRepository.findByStatusOrderById(ChatSessionStatus.WAITING)) {
                dispatch(session, now);
            }
        });
    }

    private void dispatch(ChatSession session, LocalDateTime now) {
        Offer offer = offers.get(session.getId());
        if (offer != null && offer.expiresAt().isAfter(now)) {
            return;
        }
        if (offer != null) {
            offers.remove(session.getId());
            moveToEndOfQueue(offer.staffId());
            notifyRequestEnded(offer.staffId(), session.getId());
        }
        boolean waitedTooLong = session.getCreatedAt().plus(MAX_WAIT).isBefore(now);
        if (waitedTooLong || !staffRepository.existsByChatQueueAtIsNotNullAndActiveTrue()) {
            markMissed(session);
            return;
        }
        staffRepository.findChatQueue().stream()
                .filter(staff -> offers.values().stream().noneMatch(item -> item.staffId().equals(staff.getId())))
                .findFirst()
                .ifPresent(staff -> offerTo(staff, session, now));
    }

    private void offerTo(Staff staff, ChatSession session, LocalDateTime now) {
        ResponseChatRequest request = new ResponseChatRequest(session.getId(),
                OrderDetailService.displayName(session.getCustomer()), findQuestion(session),
                productId(session), packageId(session), itemName(session), now.plus(OFFER_TIME));
        offers.put(session.getId(), new Offer(staff.getId(), request.expiresAt(), request));
        chatNotifier.send(CurrentUser.staffName(staff.getId()),
                new ResponseChatEvent(ChatEventType.REQUEST, session.getId(), request, null, null));
    }

    private void markMissed(ChatSession session) {
        session.setStatus(ChatSessionStatus.MISSED);
        session.setClosedAt(LocalDateTime.now());
        chatNotifier.send(CurrentUser.customerName(session.getCustomer().getId()),
                new ResponseChatEvent(ChatEventType.MISSED, session.getId(), null, toResponse(session), null));
    }

    // Nhân viên đã ngừng trực thì không đưa lại vào hàng đợi
    private void moveToEndOfQueue(Long staffId) {
        staffRepository.findById(staffId).filter(staff -> staff.getChatQueueAt() != null)
                .ifPresent(staff -> staff.setChatQueueAt(LocalDateTime.now()));
        staffRepository.flush();
    }

    private void notifyRequestEnded(Long staffId, Long sessionId) {
        chatNotifier.send(CurrentUser.staffName(staffId),
                new ResponseChatEvent(ChatEventType.REQUEST_ENDED, sessionId, null, null, null));
    }

    private void notifyBoth(ChatSession session, ResponseChatEvent event) {
        chatNotifier.send(CurrentUser.customerName(session.getCustomer().getId()), event);
        if (session.getStaff() != null) {
            chatNotifier.send(CurrentUser.staffName(session.getStaff().getId()), event);
        }
    }

    private synchronized ResponseChatRequest findRequest(Long staffId) {
        return offers.values().stream()
                .filter(offer -> offer.staffId().equals(staffId) && offer.expiresAt().isAfter(LocalDateTime.now()))
                .map(Offer::request).findFirst().orElse(null);
    }

    private void checkOffer(Long sessionId, Long staffId) {
        Offer offer = offers.get(sessionId);
        if (offer == null || !offer.staffId().equals(staffId) || offer.expiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "Yêu cầu này đã được chuyển cho người khác");
        }
    }

    // ----- Đọc và chuyển đổi dữ liệu -----

    private Optional<ChatSession> findOpenSession(Long customerId) {
        return chatSessionRepository.findFirstByCustomerIdAndStatusInOrderByIdDesc(customerId, OPEN_STATUSES);
    }

    private ChatSession findSession(Long sessionId) {
        return chatSessionRepository.findById(sessionId).orElseThrow(this::notFound);
    }

    private ChatSession findOwnSession(Long sessionId, CurrentUser user) {
        ChatSession session = findSession(sessionId);
        Long ownerId = isCustomer(user) ? session.getCustomer().getId()
                : session.getStaff() == null ? null : session.getStaff().getId();
        if (!Objects.equals(ownerId, user.id())) {
            throw notFound();
        }
        return session;
    }

    private boolean isCustomer(CurrentUser user) {
        return user.role() == UserRole.CUSTOMER;
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy cuộc chat");
    }

    private ChatMessage saveMessage(ChatSession session, ChatSender sender, String content) {
        ChatMessage message = new ChatMessage();
        message.setSession(session);
        message.setSender(sender);
        message.setContent(content.strip());
        return chatMessageRepository.save(message);
    }

    // Câu hỏi của khách là tin nhắn đầu tiên của phiên
    private String findQuestion(ChatSession session) {
        return chatMessageRepository.findBySessionIdOrderById(session.getId()).getFirst().getContent();
    }

    private Long productId(ChatSession session) {
        return session.getProduct() == null ? null : session.getProduct().getId();
    }

    private Integer packageId(ChatSession session) {
        return session.getApartmentPackage() == null ? null : session.getApartmentPackage().getId();
    }

    private String itemName(ChatSession session) {
        if (session.getProduct() != null) {
            return session.getProduct().getName();
        }
        return session.getApartmentPackage() == null ? null : session.getApartmentPackage().getName();
    }

    private ResponseChatSession toResponse(ChatSession session) {
        return new ResponseChatSession(session.getId(), session.getStatus(),
                OrderDetailService.displayName(session.getCustomer()),
                session.getStaff() == null ? null : session.getStaff().getFullName(),
                productId(session), packageId(session), itemName(session),
                session.getCreatedAt(), session.getAcceptedAt(), session.getClosedAt());
    }

    private List<ResponseChatMessage> toMessages(ChatSession session) {
        return chatMessageRepository.findBySessionIdOrderById(session.getId()).stream().map(this::toResponse).toList();
    }

    private ResponseChatMessage toResponse(ChatMessage message) {
        return new ResponseChatMessage(message.getId(), message.getSession().getId(), message.getSender(),
                message.getContent(), message.getCreatedAt());
    }

    private record Offer(Long staffId, LocalDateTime expiresAt, ResponseChatRequest request) {
    }
}
