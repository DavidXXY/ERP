package com.company.ops.api.modules.procurement.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.procurement.domain.SupplierPortalNotification;
import com.company.ops.api.modules.procurement.dto.SupplierPortalNotificationResponse;
import com.company.ops.api.modules.procurement.repository.SupplierPortalNotificationRepository;
import com.company.ops.api.modules.procurement.security.SupplierPortalPrincipal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 供应商门户通知：列表、未读数、已读标记。 */
@Service
public class SupplierPortalNotificationService {

  private final SupplierPortalNotificationRepository notifications;

  public SupplierPortalNotificationService(
      SupplierPortalNotificationRepository notifications) {
    this.notifications = notifications;
  }

  @Transactional(readOnly = true)
  public Map<String, Object> listNotifications(
      SupplierPortalPrincipal principal, OffsetDateTime before) {
    List<SupplierPortalNotification> page = before == null
        ? notifications.findTop100ByAccountIdOrderByCreatedAtDesc(principal.accountId())
        : notifications.findTop100ByAccountIdAndCreatedAtBeforeOrderByCreatedAtDesc(
            principal.accountId(), before);
    List<SupplierPortalNotificationResponse> items = page.stream()
        .limit(100)
        .map(this::notificationView)
        .toList();
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("items", items);
    result.put("hasMore", page.size() > items.size());
    return result;
  }

  @Transactional(readOnly = true)
  public long unreadNotificationCount(SupplierPortalPrincipal principal) {
    return notifications.countByAccountIdAndReadFalse(principal.accountId());
  }

  @Transactional
  public void markNotificationRead(SupplierPortalPrincipal principal, UUID id) {
    SupplierPortalNotification notification = notifications.findById(id)
        .orElseThrow(() -> new BusinessException("通知不存在"));
    if (!notification.getAccountId().equals(principal.accountId())) {
      throw new BusinessException("无权操作该通知");
    }
    notification.setRead(true);
    notification.setReadAt(OffsetDateTime.now());
    notifications.save(notification);
  }

  @Transactional
  public void markAllNotificationsRead(SupplierPortalPrincipal principal) {
    notifications.markAllRead(principal.accountId(), OffsetDateTime.now());
  }

  private SupplierPortalNotificationResponse notificationView(
      SupplierPortalNotification item) {
    return new SupplierPortalNotificationResponse(
        item.getId(), item.getType(), item.getTitle(), item.getContent(),
        item.getRelatedType(), item.getRelatedId(), item.isRead(),
        item.getReadAt(), item.getCreatedAt());
  }
}
