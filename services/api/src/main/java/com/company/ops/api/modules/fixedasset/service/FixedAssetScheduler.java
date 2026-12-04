package com.company.ops.api.modules.fixedasset.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.fixedasset.dto.FixedAssetDtos.RunDepreciationRequest;
import java.time.YearMonth;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 固定资产月度折旧调度：每月 1 日自动计提上一个期间的折旧。
 * 当月新增资产由 FixedAssetRepository.findDepreciableAssets 的 acquisitionDate 条件排除。
 */
@Service
public class FixedAssetScheduler {

  private static final Logger log = LoggerFactory.getLogger(FixedAssetScheduler.class);

  private final FixedAssetService fixedAssetService;

  public FixedAssetScheduler(FixedAssetService fixedAssetService) {
    this.fixedAssetService = fixedAssetService;
  }

  @Scheduled(cron = "${ops.fixedasset.depreciation.cron:0 30 2 1 * *}")
  @SchedulerLock(name = "fixedAssetMonthlyDepreciation", lockAtLeastFor = "PT1M", lockAtMostFor = "PT30M")
  @Transactional
  public void runMonthlyDepreciation() {
    String period = YearMonth.now().minusMonths(1).toString();
    try {
      fixedAssetService.runDepreciation(new RunDepreciationRequest(period));
      log.info("固定资产折旧已自动计提：{}", period);
    } catch (BusinessException e) {
      log.info("固定资产折旧未执行 {}：{}", period, e.getMessage());
    }
  }
}
