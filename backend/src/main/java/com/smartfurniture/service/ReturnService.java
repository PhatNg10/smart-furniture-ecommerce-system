package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.returnrequest.RequestCreateReturn;
import com.smartfurniture.dto.returnrequest.ResponseReturn;
import com.smartfurniture.dto.returnrequest.ResponseReturnMedia;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.ReturnMedia;
import com.smartfurniture.entity.ReturnRequest;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.ReturnMediaType;
import com.smartfurniture.entity.enums.ReturnStatus;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.ReturnRequestRepository;
import com.smartfurniture.repository.StaffRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Khách yêu cầu hoàn trả, nhân viên duyệt hoặc từ chối. */
@Service
@RequiredArgsConstructor
public class ReturnService {

    private static final int PAGE_SIZE = 20;
    private static final int RETURN_DAYS = 14;
    private static final int MAX_IMAGES = 5;
    private static final int MAX_VIDEOS = 1;
    private static final String FOLDER = "returns";

    private final ReturnRequestRepository returnRequestRepository;
    private final OrderRepository orderRepository;
    private final StaffRepository staffRepository;
    private final OrderMoneyService orderMoneyService;
    private final FileStorageService fileStorageService;
    private final AuditLogService auditLogService;
    private final TransactionTemplate transaction;
    private final ApplicationEventPublisher events;

    /** Gửi yêu cầu hoàn trả kèm ảnh, video chụp tình trạng hàng. */
    public ResponseReturn create(Long orderId, Long customerId, RequestCreateReturn form, List<MultipartFile> files) {
        long imageCount = files.stream().filter(fileStorageService::isImage).count();
        long videoCount = files.size() - imageCount;
        if (files.isEmpty() || imageCount > MAX_IMAGES || videoCount > MAX_VIDEOS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "files",
                    "Gửi ít nhất 1 ảnh hoặc video, tối đa 5 ảnh và 1 video");
        }
        transaction.executeWithoutResult(status -> findReturnableOrder(orderId, customerId));

        List<String> urls = new ArrayList<>();
        try {
            for (MultipartFile file : files) {
                urls.add(fileStorageService.isImage(file)
                        ? fileStorageService.saveImage(file, FOLDER)
                        : fileStorageService.saveVideo(file, FOLDER));
            }
            return transaction.execute(status -> save(orderId, customerId, form, urls));
        } catch (RuntimeException exception) {
            // Yêu cầu không lưu được thì xóa các file vừa tải lên
            urls.forEach(fileStorageService::delete);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public ResponsePage<ResponseReturn> search(ReturnStatus status, String keyword, int page) {
        return ResponsePage.from(returnRequestRepository
                .search(status, ProductService.blankToNull(keyword), PageRequest.of(page, PAGE_SIZE)).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<ResponseReturn> getByOrder(Order order) {
        return returnRequestRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .map(this::toResponse).toList();
    }

    /** Chấp nhận sau khi đã nhận lại hàng. Hàng trả về không tự cộng vào kho vì có thể đã hỏng. */
    @Transactional
    public ResponseReturn approve(Long id, CurrentUser staff) {
        ReturnRequest request = findPending(id);
        request.getOrder().setStatus(OrderStatus.RETURNED);
        return resolve(request, ReturnStatus.APPROVED, null, AuditAction.APPROVE_RETURN, staff);
    }

    @Transactional
    public ResponseReturn reject(Long id, String reason, CurrentUser staff) {
        return resolve(findPending(id), ReturnStatus.REJECTED, reason.strip(), AuditAction.REJECT_RETURN, staff);
    }

    private ResponseReturn save(Long orderId, Long customerId, RequestCreateReturn form, List<String> urls) {
        ReturnRequest request = new ReturnRequest();
        request.setOrder(findReturnableOrder(orderId, customerId));
        request.setStatus(ReturnStatus.PENDING);
        request.setReason(form.reason());
        request.setNote(ProductService.blankToNull(form.note()));
        for (String url : urls) {
            ReturnMedia media = new ReturnMedia();
            media.setReturnRequest(request);
            media.setType(url.matches(".*\\.(jpg|png|webp)") ? ReturnMediaType.IMAGE : ReturnMediaType.VIDEO);
            media.setUrl(url);
            request.getMedia().add(media);
        }
        return toResponse(returnRequestRepository.save(request));
    }

    private Order findReturnableOrder(Long orderId, Long customerId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .filter(item -> item.getCustomer().getId().equals(customerId))
                .orElseThrow(OrderDetailService::notFound);
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "Chỉ hoàn trả được đơn đã hoàn tất");
        }
        if (LocalDate.now().isAfter(order.getCompletedAt().toLocalDate().plusDays(RETURN_DAYS))) {
            throw new ApiException(HttpStatus.CONFLICT, "Đơn đã quá hạn hoàn trả " + RETURN_DAYS + " ngày");
        }
        if (returnRequestRepository.existsByOrderIdAndStatus(orderId, ReturnStatus.PENDING)) {
            throw new ApiException(HttpStatus.CONFLICT, "Đơn đang có một yêu cầu hoàn trả chờ duyệt");
        }
        return order;
    }

    private ReturnRequest findPending(Long id) {
        ReturnRequest request = returnRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu hoàn trả"));
        if (request.getStatus() != ReturnStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Yêu cầu này đã được xử lý");
        }
        return request;
    }

    private ResponseReturn resolve(ReturnRequest request, ReturnStatus status, String rejectReason,
                                   AuditAction action, CurrentUser staff) {
        request.setStatus(status);
        request.setRejectReason(rejectReason);
        request.setStaff(staffRepository.getReferenceById(staff.id()));
        request.setResolvedAt(LocalDateTime.now());
        auditLogService.write(action, staff, AuditLogService.RETURN, request.getId(), null);
        Customer customer = request.getOrder().getCustomer();
        events.publishEvent(new ReturnResolved(request.getOrder().getId(), customer.getId(), customer.getEmail(),
                rejectReason));
        return toResponse(request);
    }

    private ResponseReturn toResponse(ReturnRequest request) {
        Order order = request.getOrder();
        return new ResponseReturn(request.getId(), order.getId(), order.getOrderCode(),
                OrderDetailService.receiverName(order), OrderDetailService.receiverPhone(order), request.getStatus(),
                request.getReason(), request.getReason().getLabel(), request.getNote(),
                request.getMedia().stream().map(media -> new ResponseReturnMedia(media.getType(), media.getUrl())).toList(),
                orderMoneyService.payable(order), request.getRejectReason(), request.getCreatedAt(),
                request.getResolvedAt());
    }
}
