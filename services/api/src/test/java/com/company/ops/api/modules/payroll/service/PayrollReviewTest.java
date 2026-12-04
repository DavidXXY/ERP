package com.company.ops.api.modules.payroll.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.common.service.CodeGenerator;
import com.company.ops.api.modules.ledger.service.LedgerService;
import com.company.ops.api.modules.payroll.domain.PayrollRun;
import com.company.ops.api.modules.payroll.dto.PayrollDtos.ReviewPayrollRequest;
import com.company.ops.api.modules.payroll.repository.PayrollConfigRepository;
import com.company.ops.api.modules.payroll.repository.PayrollRunLineRepository;
import com.company.ops.api.modules.payroll.repository.PayrollRunRepository;
import com.company.ops.api.modules.payroll.repository.PayrollSalaryItemRepository;
import com.company.ops.api.modules.system.domain.SystemUser;
import com.company.ops.api.modules.system.security.UserPrincipal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class PayrollReviewTest {

  @Mock private PayrollSalaryItemRepository salaryItems;
  @Mock private PayrollRunRepository runs;
  @Mock private PayrollRunLineRepository runLines;
  @Mock private PayrollConfigRepository configs;
  @Mock private CodeGenerator codes;
  @Mock private LedgerService ledger;
  @InjectMocks private PayrollService service;

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  private void authenticate(String username) {
    SystemUser user = new SystemUser();
    user.setId(UUID.randomUUID());
    user.setTenantId("test");
    user.setUsername(username);
    user.setDisplayName(username);
    user.setPasswordHash("-");
    UserPrincipal principal = new UserPrincipal(user);
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(principal, null,
            principal.getAuthorities()));
  }

  private PayrollRun run(String status) {
    PayrollRun run = new PayrollRun();
    run.setId(UUID.randomUUID());
    run.setPeriod("2026-12");
    run.setStatus(status);
    run.setTotalNet(new BigDecimal("10000.00"));
    run.setTotalGross(new BigDecimal("12000.00"));
    run.setCreatedBy("creator");
    return run;
  }

  @Test
  void reviewApprovesCalculatedRun() {
    PayrollRun run = run("CALCULATED");
    when(runs.findByPeriod("2026-12")).thenReturn(Optional.of(run));
    when(runs.save(any(PayrollRun.class))).thenAnswer(inv -> inv.getArgument(0));
    when(runLines.findByRunIdOrderByCreatedAtAsc(any())).thenReturn(List.of());
    authenticate("reviewer");

    var response = service.review("2026-12", new ReviewPayrollRequest("APPROVED", "ok"));

    assertThat(response.status()).isEqualTo("APPROVED");
    assertThat(run.getReviewedBy()).isEqualTo("reviewer");
  }

  @Test
  void reviewRejectsSameActor() {
    PayrollRun run = run("CALCULATED");
    when(runs.findByPeriod("2026-12")).thenReturn(Optional.of(run));
    authenticate("creator");

    assertThatThrownBy(
            () -> service.review("2026-12", new ReviewPayrollRequest("APPROVED", null)))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("分离");
  }

  @Test
  void payRequiresApprovedRun() {
    PayrollRun run = run("CALCULATED");
    when(runs.findByPeriod("2026-12")).thenReturn(Optional.of(run));

    assertThatThrownBy(() -> service.pay("2026-12"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("复核通过");
  }
}
