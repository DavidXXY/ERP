package com.company.ops.api.modules.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.service.CodeGenerator;
import com.company.ops.api.modules.inventory.domain.InventoryPart;
import com.company.ops.api.modules.inventory.domain.InventoryStocktake;
import com.company.ops.api.modules.inventory.domain.InventoryStocktakeLine;
import com.company.ops.api.modules.inventory.repository.InventoryPartRepository;
import com.company.ops.api.modules.inventory.repository.InventoryStocktakeLineRepository;
import com.company.ops.api.modules.inventory.repository.InventoryStocktakeRepository;
import com.company.ops.api.modules.inventory.repository.StockMovementRepository;
import com.company.ops.api.modules.ledger.dto.LedgerDtos.PostingLine;
import com.company.ops.api.modules.ledger.service.LedgerService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StocktakeLedgerTest {

  @Mock private InventoryStocktakeRepository stocktakeRepository;
  @Mock private InventoryStocktakeLineRepository lineRepository;
  @Mock private InventoryPartRepository partRepository;
  @Mock private StockMovementRepository movementRepository;
  @Mock private CodeGenerator codeGenerator;
  @Mock private LedgerService ledgerService;
  @Mock private WarehouseService warehouseService;
  @InjectMocks private StocktakeService service;

  @Test
  void postsGainAndLossVouchersWithDifferenceValue() {
    UUID stocktakeId = UUID.randomUUID();
    InventoryStocktake stocktake = new InventoryStocktake();
    stocktake.setId(stocktakeId);
    stocktake.setCode("ST-001");
    stocktake.setCountDate(LocalDate.of(2026, 12, 31));
    stocktake.setStatus("DRAFT");

    InventoryStocktakeLine gain = new InventoryStocktakeLine();
    gain.setStocktakeId(stocktakeId);
    gain.setPartId(UUID.randomUUID());
    gain.setPartName("铜排");
    gain.setBookQty(new BigDecimal("10"));
    gain.setActualQty(new BigDecimal("12"));
    gain.setDifference(new BigDecimal("2"));
    gain.setUnitCost(new BigDecimal("10"));

    InventoryStocktakeLine loss = new InventoryStocktakeLine();
    loss.setStocktakeId(stocktakeId);
    loss.setPartId(UUID.randomUUID());
    loss.setPartName("螺栓");
    loss.setBookQty(new BigDecimal("10"));
    loss.setActualQty(new BigDecimal("9"));
    loss.setDifference(new BigDecimal("-1"));
    loss.setUnitCost(new BigDecimal("5"));

    when(stocktakeRepository.findByIdForUpdate(stocktakeId)).thenReturn(Optional.of(stocktake));
    when(lineRepository.findByStocktakeIdOrderByCreatedAtAsc(stocktakeId)).thenReturn(List.of(gain, loss));
    when(partRepository.findByIdForUpdate(gain.getPartId())).thenReturn(Optional.of(part(gain.getPartId(), "10")));
    when(partRepository.findByIdForUpdate(loss.getPartId())).thenReturn(Optional.of(part(loss.getPartId(), "10")));
    when(stocktakeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    service.post(stocktakeId);

    ArgumentCaptor<List<PostingLine>> captor = ArgumentCaptor.forClass(List.class);
    verify(ledgerService).post(eq("STOCKTAKE_GAIN"), eq("ST-001"), eq(LocalDate.of(2026, 12, 31)), any(), captor.capture());
    assertThat(captor.getValue()).extracting(PostingLine::accountCode).containsExactly("1405", "6602");
    assertThat(captor.getValue().get(0).debit()).isEqualByComparingTo("20.00");

    verify(ledgerService).post(eq("STOCKTAKE_LOSS"), eq("ST-001"), eq(LocalDate.of(2026, 12, 31)), any(), captor.capture());
    assertThat(captor.getValue()).extracting(PostingLine::accountCode).containsExactly("6602", "1405");
    assertThat(captor.getValue().get(0).debit()).isEqualByComparingTo("5.00");
    assertThat(stocktake.getStatus()).isEqualTo("POSTED");
  }

  private InventoryPart part(UUID id, String stock) {
    InventoryPart part = new InventoryPart();
    part.setId(id);
    part.setName("物料");
    part.setStockQty(new BigDecimal(stock));
    return part;
  }
}
