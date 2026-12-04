package com.company.ops.api.modules.crm.service;

import static com.company.ops.api.common.util.MoneyUtils.amount;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.crm.domain.CreditLimitRequest;
import com.company.ops.api.modules.crm.domain.Customer;
import com.company.ops.api.modules.crm.dto.CreditDtos.CreditInfoResponse;
import com.company.ops.api.modules.crm.dto.CreditDtos.CreditLimitRequestResponse;
import com.company.ops.api.modules.crm.dto.CreditDtos.DecideCreditLimitRequest;
import com.company.ops.api.modules.crm.dto.CreditDtos.SetCreditLimitRequest;
import com.company.ops.api.modules.crm.repository.CreditLimitRequestRepository;
import com.company.ops.api.modules.crm.repository.CustomerRepository;
import com.company.ops.api.modules.crm.repository.ReceivableRepository;
import com.company.ops.api.modules.sales.domain.SalesOrderStatus;
import com.company.ops.api.modules.sales.repository.SalesOrderRepository;
import com.company.ops.api.modules.system.security.UserPrincipal;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditService {

  private final CustomerRepository customerRepository;
  private final ReceivableRepository receivableRepository;
  private final SalesOrderRepository salesOrderRepository;
  private final CreditLimitRequestRepository creditLimitRequestRepository;

  public CreditService(CustomerRepository customerRepository,
      ReceivableRepository receivableRepository,
      SalesOrderRepository salesOrderRepository,
      CreditLimitRequestRepository creditLimitRequestRepository) {
    this.customerRepository = customerRepository;
    this.receivableRepository = receivableRepository;
    this.salesOrderRepository = salesOrderRepository;
    this.creditLimitRequestRepository = creditLimitRequestRepository;
  }

  @Transactional(readOnly = true)
  public CreditInfoResponse getCreditInfo(UUID customerId) {
    Customer customer = customerRepository.findById(customerId)
        .orElseThrow(() -> new BusinessException("客户不存在"));
    BigDecimal receivables = amount(receivableRepository.sumOutstandingByCustomer(customerId));
    BigDecimal openOrders = amount(salesOrderRepository.sumOpenAmountByCustomer(customerId,
        List.of(SalesOrderStatus.APPROVED, SalesOrderStatus.PARTIAL_SHIPPED)));
    return new CreditInfoResponse(customer.getId(), customer.getName(), customer.getCreditLimit(),
        customer.isCreditBlocked(), receivables, openOrders, receivables.add(openOrders));
  }

  /**
   * 信用额度/冻结状态调整改为提交审批申请，审批通过后才写入客户档案。
   */
  @Transactional
  public CreditInfoResponse setCreditLimit(UUID customerId, SetCreditLimitRequest request) {
    Customer customer = customerRepository.findById(customerId)
        .orElseThrow(() -> new BusinessException("客户不存在"));
    if (creditLimitRequestRepository.existsByCustomerIdAndStatus(customerId, "PENDING_APPROVAL")) {
      throw new BusinessException("该客户已有待审批的信用额度调整申请");
    }
    CreditLimitRequest change = new CreditLimitRequest();
    change.setCustomerId(customerId);
    change.setOldCreditLimit(customer.getCreditLimit());
    change.setNewCreditLimit(request.creditLimit());
    change.setOldBlocked(customer.isCreditBlocked());
    change.setNewBlocked(request.creditBlocked());
    change.setStatus("PENDING_APPROVAL");
    change.setApplicant(currentName());
    creditLimitRequestRepository.save(change);
    return getCreditInfo(customerId);
  }

  @Transactional
  public CreditLimitRequestResponse decide(UUID requestId, DecideCreditLimitRequest request) {
    CreditLimitRequest change = creditLimitRequestRepository.findById(requestId)
        .orElseThrow(() -> new BusinessException("信用额度申请不存在"));
    if (!"PENDING_APPROVAL".equals(change.getStatus())) {
      throw new BusinessException("该信用额度申请已处理");
    }
    String decision = request.decision() == null ? "" : request.decision().trim().toUpperCase();
    if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
      throw new BusinessException("审批决定必须为 APPROVED 或 REJECTED");
    }
    String approver = currentName();
    if (approver.equals(change.getApplicant())) {
      throw new BusinessException("信用额度申请人与审批人必须分离");
    }
    change.setApprovedBy(approver);
    change.setApprovedAt(OffsetDateTime.now());
    change.setApprovalComment(request.comment());
    if ("REJECTED".equals(decision)) {
      change.setStatus("REJECTED");
      return toResponse(creditLimitRequestRepository.save(change));
    }
    Customer customer = customerRepository.findById(change.getCustomerId())
        .orElseThrow(() -> new BusinessException("客户不存在"));
    customer.setCreditLimit(change.getNewCreditLimit());
    customer.setCreditBlocked(change.isNewBlocked());
    customerRepository.save(customer);
    change.setStatus("APPROVED");
    return toResponse(creditLimitRequestRepository.save(change));
  }

  @Transactional(readOnly = true)
  public Page<CreditLimitRequestResponse> listRequests(Pageable pageable) {
    return creditLimitRequestRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toResponse);
  }

  @Transactional(readOnly = true)
  public void assertCreditAvailable(UUID customerId, BigDecimal additionalAmount) {
    Customer customer = customerRepository.findById(customerId)
        .orElseThrow(() -> new BusinessException("客户不存在"));
    if (customer.isCreditBlocked()) {
      throw new BusinessException("客户已被信用冻结，不能接单");
    }
    BigDecimal limit = customer.getCreditLimit();
    if (limit == null || limit.signum() <= 0) return;
    BigDecimal exposure = amount(receivableRepository.sumOutstandingByCustomer(customerId))
        .add(amount(salesOrderRepository.sumOpenAmountByCustomer(customerId,
            List.of(SalesOrderStatus.APPROVED, SalesOrderStatus.PARTIAL_SHIPPED))));
    if (exposure.add(amount(additionalAmount)).compareTo(limit) > 0) {
      throw new BusinessException("超出客户信用额度：当前敞口 " + exposure.toPlainString()
          + "，额度 " + limit.toPlainString());
    }
  }

  @Transactional(readOnly = true)
  public void assertNotBlocked(UUID customerId) {
    Customer customer = customerRepository.findById(customerId)
        .orElseThrow(() -> new BusinessException("客户不存在"));
    if (customer.isCreditBlocked()) {
      throw new BusinessException("客户已被信用冻结，不能发货");
    }
  }

  private CreditLimitRequestResponse toResponse(CreditLimitRequest change) {
    return new CreditLimitRequestResponse(change.getId(), change.getCustomerId(),
        change.getOldCreditLimit(), change.getNewCreditLimit(), change.isOldBlocked(),
        change.isNewBlocked(), change.getReason(), change.getStatus(), change.getApplicant(),
        change.getApprovedBy(), change.getApprovedAt(), change.getApprovalComment(),
        change.getCreatedAt());
  }

  private String currentName() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal
        ? principal.displayName() : "系统";
  }
}
