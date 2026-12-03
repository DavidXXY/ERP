package com.company.ops.api.modules.sales.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.ops.api.modules.crm.domain.Customer;
import com.company.ops.api.modules.crm.domain.CustomerLevel;
import com.company.ops.api.modules.crm.domain.Receivable;
import com.company.ops.api.modules.crm.repository.CustomerRepository;
import com.company.ops.api.modules.crm.repository.ReceivableRepository;
import com.company.ops.api.modules.inventory.domain.InventoryPart;
import com.company.ops.api.modules.inventory.repository.InventoryPartRepository;
import com.company.ops.api.modules.ledger.domain.AccountingEntry;
import com.company.ops.api.modules.ledger.repository.AccountingEntryRepository;
import com.company.ops.api.modules.ledger.repository.AccountingVoucherRepository;
import com.company.ops.api.modules.sales.dto.SalesDtos.CreateReturnRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.CreateSalesOrderRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.CreateShipmentRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.ReturnLineRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.SalesOrderLineRequest;
import com.company.ops.api.modules.sales.dto.SalesDtos.ShipmentLineRequest;
import com.company.ops.api.modules.sales.repository.SalesShipmentLineRepository;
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
        "spring.datasource.url=jdbc:h2:mem:sales_revenue_flow;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=YEAR;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.flyway.locations=classpath:db/migration-h2",
        "spring.task.scheduling.enabled=false",
        "management.health.redis.enabled=false"
    }
)
@Transactional
class SalesRevenueFlowIntegrationTest {

  @Autowired private SalesService salesService;
  @Autowired private CustomerRepository customerRepository;
  @Autowired private InventoryPartRepository partRepository;
  @Autowired private ReceivableRepository receivableRepository;
  @Autowired private SalesShipmentLineRepository shipmentLineRepository;
  @Autowired private AccountingVoucherRepository voucherRepository;
  @Autowired private AccountingEntryRepository entryRepository;

  @Test
  void shipmentRecognizesReceivableAndRevenueThenReturnReversesBoth() {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    Customer customer = new Customer();
    customer.setCode("REV-C-" + suffix);
    customer.setName("收入确认客户");
    customer.setIndustry("制造业");
    customer.setLevel(CustomerLevel.NORMAL);
    customer.setOwnerName("测试负责人");
    customer = customerRepository.save(customer);

    InventoryPart part = new InventoryPart();
    part.setCode("REV-P-" + suffix);
    part.setName("测试商品");
    part.setCategory("原材料");
    part.setStockQty(new BigDecimal("100"));
    part.setSafetyQty(BigDecimal.ZERO);
    part.setUnitCost(new BigDecimal("60"));
    part = partRepository.save(part);

    var order = salesService.createOrder(new CreateSalesOrderRequest(
        null, customer.getId(), null, LocalDate.now(), new BigDecimal("13"), "含税销售",
        List.of(new SalesOrderLineRequest(part.getId(), new BigDecimal("10"), new BigDecimal("113")))));
    assertThat(order.totalAmount()).isEqualByComparingTo("1130.00");
    assertThat(order.taxRate()).isEqualByComparingTo("13");

    salesService.approveOrder(order.id());
    var shipment = salesService.createShipment(new CreateShipmentRequest(
        null, order.id(), LocalDate.now(), "收货人", "首批发货",
        List.of(new ShipmentLineRequest(order.lines().get(0).id(), new BigDecimal("4")))));

    assertThat(shipment.totalAmount()).isEqualByComparingTo("452.00");
    Receivable receivable = receivableRepository.findBySourceNo("销售发货 " + shipment.code()).orElseThrow();
    assertThat(receivable.getAmount()).isEqualByComparingTo("452.00");
    assertThat(receivable.isRevenueRecognized()).isTrue();
    assertThat(receivable.getStatus().name()).isEqualTo("INVOICE_PENDING");

    var revenueVoucher = voucherRepository
        .findByBizTypeAndBizNo("SALES_SHIPMENT_REVENUE", shipment.code()).orElseThrow();
    List<AccountingEntry> revenueEntries = entryRepository.findByVoucherIdOrderByCreatedAtAsc(revenueVoucher.getId());
    assertThat(revenueEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("1122");
      assertThat(entry.getDebit()).isEqualByComparingTo("452.00");
    });
    assertThat(revenueEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("6001");
      assertThat(entry.getCredit()).isEqualByComparingTo("400.00");
    });
    assertThat(revenueEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("222101");
      assertThat(entry.getCredit()).isEqualByComparingTo("52.00");
    });

    var cogsVoucher = voucherRepository.findByBizTypeAndBizNo("SALES_SHIPMENT", shipment.code()).orElseThrow();
    List<AccountingEntry> cogsEntries = entryRepository.findByVoucherIdOrderByCreatedAtAsc(cogsVoucher.getId());
    assertThat(cogsEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("6401");
      assertThat(entry.getDebit()).isEqualByComparingTo("240.00");
    });
    assertThat(cogsEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("1405");
      assertThat(entry.getCredit()).isEqualByComparingTo("240.00");
    });

    String shipmentLineId = shipmentLineRepository
        .findByShipmentIdOrderByCreatedAtAsc(shipment.id()).get(0).getId().toString();
    var returned = salesService.createReturn(new CreateReturnRequest(
        null, shipment.id(), LocalDate.now(), "客户退货",
        List.of(new ReturnLineRequest(UUID.fromString(shipmentLineId), new BigDecimal("2")))));

    assertThat(returned.totalAmount()).isEqualByComparingTo("226.00");
    assertThat(returned.lines().get(0).salesAmount()).isEqualByComparingTo("226.00");
    Receivable creditNote = receivableRepository.findBySourceNo("销售退货 " + returned.code()).orElseThrow();
    assertThat(creditNote.getAmount()).isEqualByComparingTo("-226.00");
    assertThat(creditNote.isRevenueRecognized()).isTrue();

    var returnRevenueVoucher = voucherRepository
        .findByBizTypeAndBizNo("SALES_RETURN_REVENUE", returned.code()).orElseThrow();
    List<AccountingEntry> returnRevenueEntries =
        entryRepository.findByVoucherIdOrderByCreatedAtAsc(returnRevenueVoucher.getId());
    assertThat(returnRevenueEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("6001");
      assertThat(entry.getDebit()).isEqualByComparingTo("200.00");
    });
    assertThat(returnRevenueEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("222101");
      assertThat(entry.getDebit()).isEqualByComparingTo("26.00");
    });
    assertThat(returnRevenueEntries).anySatisfy(entry -> {
      assertThat(entry.getAccountCode()).isEqualTo("1122");
      assertThat(entry.getCredit()).isEqualByComparingTo("226.00");
    });

    assertThat(partRepository.findById(part.getId()).orElseThrow().getStockQty())
        .isEqualByComparingTo("98.00");
  }
}
