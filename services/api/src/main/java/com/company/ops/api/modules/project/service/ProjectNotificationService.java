package com.company.ops.api.modules.project.service;

import com.company.ops.api.modules.office.domain.SystemNotification;
import com.company.ops.api.modules.office.repository.SystemNotificationRepository;
import com.company.ops.api.modules.project.domain.Project;
import com.company.ops.api.modules.project.domain.ProjectCloseoutReview;
import com.company.ops.api.modules.crm.domain.ServiceContract;
import com.company.ops.api.modules.system.domain.SystemUser;
import com.company.ops.api.modules.system.repository.SystemUserRepository;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Targeted project notifications, extracted from the project service. */
@Service
public class ProjectNotificationService {

  private final SystemNotificationRepository notificationRepository;
  private final SystemUserRepository userRepository;

  public ProjectNotificationService(
      SystemNotificationRepository notificationRepository,
      SystemUserRepository userRepository) {
    this.notificationRepository = notificationRepository;
    this.userRepository = userRepository;
  }

  public void childProjectCreated(Project child, Project parent, ServiceContract order) {
    Set<UUID> recipients = new LinkedHashSet<>();
    if (parent.getManagerUserId() != null) {
      recipients.add(parent.getManagerUserId());
    } else {
      userRepository.findEnabledByRoleCode("PROJECT_MANAGER").stream()
          .map(SystemUser::getId)
          .filter(java.util.Objects::nonNull)
          .forEach(recipients::add);
    }
    for (UUID userId : recipients) {
      String dedupKey = "FRAMEWORK_CHILD_PROJECT:" + child.getId() + ":" + userId;
      if (notificationRepository.existsByDedupKey(dedupKey)) continue;
      SystemNotification notification = new SystemNotification();
      notification.setType("PROJECT");
      notification.setTitle("框架子项目已创建");
      notification.setContent(parent.getCode() + " / " + child.getCode()
          + " · " + child.getName() + " · 子订单 " + order.getCode()
          + " · 请完善立项资料并推进审批");
      notification.setTargetUserId(userId);
      notification.setRelatedType("PROJECT");
      notification.setRelatedId(child.getId());
      notification.setDedupKey(dedupKey);
      notification.setRead(false);
      notificationRepository.save(notification);
    }
  }

  public void managerChanged(Project project, UUID previousManagerId, SystemUser manager) {
    String eventKey = project.getManagerAssignedAt() == null
        ? Long.toString(System.currentTimeMillis())
        : Long.toString(project.getManagerAssignedAt().toInstant().toEpochMilli());
    saveTargeted(
        project,
        manager.getId(),
        "项目负责人已分配",
        project.getCode() + " · " + project.getName() + " 已分配给您",
        "PROJECT_MANAGER_ASSIGNED:" + project.getId() + ":" + manager.getId() + ":" + eventKey);
    if (previousManagerId != null && !previousManagerId.equals(manager.getId())) {
      saveTargeted(
          project,
          previousManagerId,
          "项目负责人已变更",
          project.getCode() + " · " + project.getName() + " 已转交给 " + manager.getDisplayName(),
          "PROJECT_MANAGER_REMOVED:" + project.getId() + ":" + previousManagerId + ":" + eventKey);
    }
  }

  public void closeoutReviewApproved(Project project, ProjectCloseoutReview review) {
    Set<UUID> recipients = new LinkedHashSet<>();
    if (project.getManagerUserId() != null) recipients.add(project.getManagerUserId());
    if (project.getSalesOwnerUserId() != null) recipients.add(project.getSalesOwnerUserId());
    String content = project.getCode() + " · " + project.getName()
        + " 结项申请已通过复核，可在质保阶段推进关闭项目";
    for (UUID userId : recipients) {
      saveTargeted(project, userId, "结项复核已通过", content,
          "PROJECT_CLOSEOUT_APPROVED:" + project.getId() + ":" + userId + ":" + review.getId());
    }
  }

  public void saveTargeted(
      Project project, UUID userId, String title, String content, String dedupKey) {
    if (notificationRepository.existsByDedupKey(dedupKey)) return;
    SystemNotification notification = new SystemNotification();
    notification.setType("PROJECT");
    notification.setTitle(title);
    notification.setContent(content);
    notification.setTargetUserId(userId);
    notification.setRelatedType("PROJECT");
    notification.setRelatedId(project.getId());
    notification.setDedupKey(dedupKey);
    notification.setRead(false);
    notificationRepository.save(notification);
  }
}
