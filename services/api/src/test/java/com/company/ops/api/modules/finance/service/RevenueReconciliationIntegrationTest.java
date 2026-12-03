package com.company.ops.api.modules.finance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.crm.domain.ContractStatus;
import com.company.ops.api.modules.crm.domain.Customer;
import com.company.ops.api.modules.crm.domain.CustomerLevel;
import com.company.ops.api.modules.crm.domain.ServiceContract;
import com.company.ops.api.modules.crm.repository.CustomerRepository;
import com.company.ops.api.modules.crm.repository.ServiceContractRepository;
import com.company.ops.api.modules.finance.dto.RevenueRecognitionDtos.CreateMilestoneRequest;
import com.company.ops.api.modules.finance.dto.RevenueRecognitionDtos.RecognizeMilestoneRequest;
import com.company.ops.api.modules.finance.repository.RevenueRecognitionRepository;
import com.company.ops.api.modules.inventory.domain.InventoryPart;
import com.company.ops.api.modules.inventory.repository.InventoryPartRepository;
import com.company.ops.api.modules.sales.dto.SalesDtos.CreateReturnRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.CreateSalesOrderRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.CreateShipmentRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.ReturnLineRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.SalesOrderLineRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.ShipmentLineRequest;
import com.company.ops.api.modules.sales.repository.SalesShipmentLineRepository;
import com.company.ops.api.modules.sales.service.SalesService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {
        "spring.datasource.url=jdbc:h2:mem:revenue_reconciliation;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=YEAR;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.flyway.locations=classpath:db/migration-h2",
        "spring.task.scheduling.enabled=false",
        "management.health.redis.enabled=false"
    }
)
@Transactional
class RevenueReconciliationIntegrationTest {

  @Autowired private SalesService salesService;
  @Autowired private RevenueRecognitionService revenueService;
  @Autowired private CustomerRepository customerRepository;
  @Autowired private InventoryPartRepository partRepository;
  @Autowired private ServiceContractRepository contractRepository;
  @Autowired private RevenueRecognitionRepository recognitionRepository;
  @Autowired private SalesShipmentLineRepository shipmentLineRepository;

  @Test
  void shipmentAndMilestoneShareContractCapAndReturnFreesCapacity() {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    Customer customer = new Customer();
    customer.setCode("REC-C-" + suffix);
    customer.setName("对账客户");
    customer.setIndustry("制造业");
    customer.setLevel(CustomerLevel.NORMAL);
    customer.setOwnerName("测试负责人");
    customer = customerRepository.save(customer);

    ServiceContract contract = new ServiceContract();
    contract.setCustomerId(customer.getId());
    contract.setCode("REC-CT-" + suffix);
    contract.setProjectName("对账合同");
    contract.setContractType("服务合同");
    contract.setAmount(new BigDecimal("226.00"));
    contract.setTaxRate(new BigDecimal("13"));
    contract.setStartDate(LocalDate.now().minusDays(1));
    contract.setEndDate(LocalDate.now().plusDays(30));
    contract.setStatus(ContractStatus.ACTIVE);
    contract = contractRepository.save(contract);

    InventoryPart part = new InventoryPart();
    part.setCode("REC-P-" + suffix);
    part.setName("对账商品");
    part.setCategory("原材料");
    part.setStockQty(new BigDecimal("100"));
    part.setSafetyQty(BigDecimal.ZERO);
    part.setUnitCost(new BigDecimal("60"));
    part = partRepository.save(part);

    var order = salesService.createOrder(new CreateSalesOrderRequest(
        null, customer.getId(), contract.getId(), LocalDate.now(), new BigDecimal("13"), "对账订单",
        List.of(new SalesOrderLineRequest(part.getId(), new BigDecimal("10"), new BigDecimal("22.60")))));
    salesService.approveOrder(order.id());
    var shipment = salesService.createShipment(new CreateShipmentRequest(
        null, order.id(), LocalDate.now(), "收货人", "首批发货",
        List.of(new ShipmentLineRequest(order.lines().get(0).id(), new BigDecimal("5")))));

    var reconciliation = revenueService.reconciliation(contract.getId());
    assertThat(reconciliation.recognizedNetAmount()).isEqualByComparingTo("100.00");
    assertThat(reconciliation.shipmentNetAmount()).isEqualByComparingTo("100.00");
    assertThat(reconciliation.remainingNetAmount()).isEqualByComparingTo("100.00");
    assertThat(reconciliation.overLimit()).isFalse();
    assertThat(reconciliation.duplicateSource()).isFalse();
    assertThat(reconciliation.items()).hasSize(1);

    var milestone50 = revenueService.createMilestone(new CreateMilestoneRequest(
        contract.getId(), "到货验收", new BigDecimal("50.00"), LocalDate.now(), null));
    revenueService.recognizeMilestone(milestone50.id(), new RecognizeMilestoneRequest(LocalDate.now()));

    reconciliation = revenueService.reconciliation(contract.getId());
    assertThat(reconciliation.recognizedNetAmount()).isEqualByComparingTo("150.00");
    assertThat(reconciliation.milestoneNetAmount()).isEqualByComparingTo("50.00");
    assertThat(reconciliation.remainingNetAmount()).isEqualByComparingTo("50.00");
    assertThat(reconciliation.recognizedTaxAmount()).isEqualByComparingTo("19.50");

    var milestone60 = revenueService.createMilestone(new CreateMilestoneRequest(
        contract.getId(), "终验", new BigDecimal("60.00"), LocalDate.now(), null));
    assertThatThrownBy(() -> revenueService.recognizeMilestone(
        milestone60.id(), new RecognizeMilestoneRequest(LocalDate.now())))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("合同可确认收入不足");

    assertThatThrownBy(() -> revenueService.recognizeMilestone(
        milestone50.id(), new RecognizeMilestoneRequest(LocalDate.now())))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("已确认收入");

    String shipmentLineId = shipmentLineRepository
        .findByShipmentIdOrderByCreatedAtAsc(shipment.id()).get(0).getId().toString();
    var returned = salesService.createReturn(new CreateReturnRequest(
        null, shipment.id(), LocalDate.now(), "部分退货",
        List.of(new ReturnLineRequest(UUID.fromString(shipmentLineId), BigDecimal.ONE))));

    reconciliation = revenueService.reconciliation(contract.getId());
    assertThat(reconciliation.recognizedNetAmount()).isEqualByComparingTo("130.00");
    assertThat(reconciliation.returnNetAmount()).isEqualByComparingTo("-20.00");
    assertThat(reconciliation.remainingNetAmount()).isEqualByComparingTo("70.00");

    revenueService.recognizeMilestone(milestone60.id(), new RecognizeMilestoneRequest(LocalDate.now()));
    reconciliation = revenueService.reconciliation(contract.getId());
    assertThat(reconciliation.recognizedNetAmount()).isEqualByComparingTo("190.00");
    assertThat(reconciliation.remainingNetAmount()).isEqualByComparingTo("10.00");
    assertThat(reconciliation.items()).hasSize(4);
    assertThat(recognitionRepository.sumNetByContractId(contract.getId()))
        .isEqualByComparingTo("190.00");
    assertThat(returned.totalAmount()).isEqualByComparingTo("22.60");
  }
}
