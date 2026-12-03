package com.company.ops.api.modules.office.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.office.domain.SystemNotification;
import com.company.ops.api.modules.office.domain.SystemNotificationRead;
import com.company.ops.api.modules.office.dto.OfficeDtos.NotificationResponse;
import com.company.ops.api.modules.office.repository.ApprovalRequestRepository;
import com.company.ops.api.modules.office.repository.ApprovalRuntimeNodeRepository;
import com.company.ops.api.modules.office.repository.ExpenseClaimRepository;
import com.company.ops.api.modules.office.repository.OutsourceOrderRepository;
import com.company.ops.api.modules.office.repository.SealApplicationRepository;
import com.company.ops.api.modules.office.repository.SystemNotificationReadRepository;
import com.company.ops.api.modules.office.repository.SystemNotificationRepository;
import com.company.ops.api.modules.office.repository.TravelApplicationRepository;
import com.company.ops.api.modules.system.repository.SystemRoleRepository;
import com.company.ops.api.modules.system.repository.SystemUserRepository;
import com.company.ops.api.modules.system.service.ApprovalFlowSecurity;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 统一的消息中心：可见范围、已读回执、未读计数与按业务来源找接收人。 */
@Service
public class OfficeNotificationService {

  private final ApprovalRequestRepository approvalRepository;
  private final ApprovalRuntimeNodeRepository runtimeNodeRepository;
  private final ExpenseClaimRepository expenseRepository;
  private final OutsourceOrderRepository outsourceRepository;
  private final TravelApplicationRepository travelRepository;
  private final SealApplicationRepository sealRepository;
  private final SystemNotificationRepository notificationRepository;
  private final SystemNotificationReadRepository notificationReadRepository;
  private final SystemUserRepository userRepository;
  private final SystemRoleRepository roleRepository;
  private final ApprovalFlowSecurity approvalFlowSecurity;

  public OfficeNotificationService(
      ApprovalRequestRepository approvalRepository,
      ApprovalRuntimeNodeRepository runtimeNodeRepository,
      ExpenseClaimRepository expenseRepository,
      OutsourceOrderRepository outsourceRepository,
      TravelApplicationRepository travelRepository,
      SealApplicationRepository sealRepository,
      SystemNotificationRepository notificationRepository,
      SystemNotificationReadRepository notificationReadRepository,
      SystemUserRepository userRepository,
      SystemRoleRepository roleRepository,
      ApprovalFlowSecurity approvalFlowSecurity) {
    this.approvalRepository = approvalRepository;
    this.runtimeNodeRepository = runtimeNodeRepository;
    this.expenseRepository = expenseRepository;
    this.outsourceRepository = outsourceRepository;
    this.travelRepository = travelRepository;
    this.sealRepository = sealRepository;
    this.notificationRepository = notificationRepository;
    this.notificationReadRepository = notificationReadRepository;
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.approvalFlowSecurity = approvalFlowSecurity;
  }

  @Transactional(readOnly = true)
  public List<NotificationResponse> notifications() {
    UUID currentUserId = approvalFlowSecurity.currentUserId();
    if (currentUserId == null) return List.of();
    List<SystemNotification> visible = notificationRepository.findVisibleForUser(currentUserId);
    if (visible.isEmpty()) return List.of();
    Map<UUID, SystemNotificationRead> reads = reads(currentUserId, visible);
    return visible.stream().map(item -> toNotification(item, reads.get(item.getId()))).toList();
  }

  @Transactional(readOnly = true)
  public Page<NotificationResponse> notifications(Pageable pageable) {
    UUID currentUserId = approvalFlowSecurity.currentUserId();
    if (currentUserId == null) return Page.empty(pageable);
    Page<SystemNotification> visible = notificationRepository.findVisibleForUser(currentUserId, pageable);
    if (visible.isEmpty()) return visible.map(item -> toNotification(item, null));
    Map<UUID, SystemNotificationRead> reads = reads(currentUserId, visible.getContent());
    return visible.map(item -> toNotification(item, reads.get(item.getId())));
  }

  @Transactional
  public NotificationResponse readNotification(UUID id) {
    SystemNotification item =
        notificationRepository.findById(id).orElseThrow(() -> new BusinessException("消息不存在"));
    UUID currentUserId = approvalFlowSecurity.currentUserId();
    if (item.getTargetUserId() != null && !item.getTargetUserId().equals(currentUserId)) {
      throw new AccessDeniedException("无权查看该消息");
    }
    SystemNotificationRead receipt =
        notificationReadRepository
            .findByNotificationIdAndUserId(id, currentUserId)
            .orElseGet(SystemNotificationRead::new);
    receipt.setNotificationId(id);
    receipt.setUserId(currentUserId);
    receipt.setReadAt(OffsetDateTime.now());
    return toNotification(item, notificationReadRepository.save(receipt));
  }

  public int getUnreadNotificationCount() {
    UUID currentUserId = approvalFlowSecurity.currentUserId();
    return currentUserId == null
        ? 0
        : Math.toIntExact(notificationReadRepository.countUnreadForUser(currentUserId));
  }

  public int refreshNotifications() {
    long count =
        approvalRepository.findAll().stream()
            .filter(a -> a.getStatus() == com.company.ops.api.modules.office.domain.ApprovalStatus.PENDING)
            .count();
    return (int) count;
  }

  @Transactional
  public void notify(
      String type, String title, String content, String relatedType, UUID relatedId) {
    Set<UUID> recipients = notificationRecipients(relatedType, relatedId);
    if (recipients.isEmpty()) return;
    notificationRepository.saveAll(
        recipients.stream()
            .map(userId -> notification(type, title, content, relatedType, relatedId, userId))
            .toList());
  }

  private Map<UUID, SystemNotificationRead> reads(
      UUID userId, List<SystemNotification> notifications) {
    return notificationReadRepository
        .findByUserIdAndNotificationIdIn(
            userId, notifications.stream().map(SystemNotification::getId).toList())
        .stream()
        .collect(Collectors.toMap(SystemNotificationRead::getNotificationId, Function.identity()));
  }

  private SystemNotification notification(
      String type,
      String title,
      String content,
      String relatedType,
      UUID relatedId,
      UUID userId) {
    SystemNotification item = new SystemNotification();
    item.setType(type);
    item.setTitle(title);
    item.setContent(content);
    item.setRelatedType(relatedType);
    item.setRelatedId(relatedId);
    item.setTargetUserId(userId);
    item.setRead(false);
    return item;
  }

  private Set<UUID> notificationRecipients(String relatedType, UUID relatedId) {
    Set<UUID> recipients = new LinkedHashSet<>();
    if (relatedId == null) return recipients;
    switch (relatedType == null ? "" : relatedType) {
      case "APPROVAL" -> addApprovalRecipients(relatedId, recipients);
      case "EXPENSE" -> expenseRepository
          .findById(relatedId)
          .ifPresent(
              item -> {
                if (item.getClaimantId() != null) recipients.add(item.getClaimantId());
                if (item.getApprovalRequestId() != null)
                  addApprovalRecipients(item.getApprovalRequestId(), recipients);
              });
      case "OUTSOURCE" -> outsourceRepository
          .findById(relatedId)
          .ifPresent(
              item -> {
                if (item.getApprovalRequestId() != null)
                  addApprovalRecipients(item.getApprovalRequestId(), recipients);
              });
      case "TRAVEL" -> travelRepository
          .findById(relatedId)
          .ifPresent(
              item -> {
                recipients.add(item.getApplicantId());
                if (item.getApprovalRequestId() != null)
                  addApprovalRecipients(item.getApprovalRequestId(), recipients);
              });
      case "SEAL" -> sealRepository
          .findById(relatedId)
          .ifPresent(
              item -> {
                recipients.add(item.getApplicantId());
                if (item.getApprovalRequestId() != null)
                  addApprovalRecipients(item.getApprovalRequestId(), recipients);
              });
      default -> {}
    }
    recipients.remove(null);
    return recipients;
  }

  private void addApprovalRecipients(UUID approvalId, Set<UUID> recipients) {
    approvalRepository
        .findById(approvalId)
        .ifPresent(
            approval -> {
              if (approval.getApplicantUserId() != null)
                recipients.add(approval.getApplicantUserId());
              if (approval.getDelegatedUserId() != null)
                recipients.add(approval.getDelegatedUserId());
            });
    runtimeNodeRepository
        .findByApprovalIdAndNodeStatusOrderByStepNoAscCreatedAtAsc(approvalId, "PENDING")
        .forEach(
            node -> {
              if ("USER".equals(node.getAssigneeType()) && node.getAssigneeId() != null) {
                recipients.add(node.getAssigneeId());
              } else if ("ROLE".equals(node.getAssigneeType()) && node.getAssigneeId() != null) {
                roleRepository
                    .findById(node.getAssigneeId())
                    .ifPresent(
                        role ->
                            userRepository
                                .findEnabledByRoleCode(role.getCode())
                                .forEach(user -> recipients.add(user.getId())));
              }
            });
  }

  private NotificationResponse toNotification(
      SystemNotification item, SystemNotificationRead receipt) {
    return new NotificationResponse(
        item.getId(),
        item.getType(),
        item.getTitle(),
        item.getContent(),
        item.getRelatedType(),
        item.getRelatedId(),
        receipt != null,
        receipt == null ? null : receipt.getReadAt(),
        item.getCreatedAt());
  }
}
