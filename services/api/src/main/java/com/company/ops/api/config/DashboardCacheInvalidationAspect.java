package com.company.ops.api.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 写事务提交后清理聚合看板缓存，避免财务数据变更后继续返回旧结果。 */
@Aspect
@Component
public class DashboardCacheInvalidationAspect {
  private static final String[] CACHE_NAMES = {
      "biDashboard", "biCompanyDashboard", "financeAnalytics", "financeOverview",
      "governanceOverview", "ledgerOverview", "financeOperationsOverview", "riskSummary"
  };

  private final ObjectProvider<CacheManager> cacheManager;
  private final boolean enabled;

  public DashboardCacheInvalidationAspect(
      ObjectProvider<CacheManager> cacheManager,
      @Value("${ops.cache.invalidate-on-write:false}") boolean enabled) {
    this.cacheManager = cacheManager;
    this.enabled = enabled;
  }

  @Around("@annotation(transactional)")
  public Object invalidateAfterWrite(ProceedingJoinPoint joinPoint, Transactional transactional)
      throws Throwable {
    if (!enabled || transactional.readOnly()) return joinPoint.proceed();

    Object result = joinPoint.proceed();
    Runnable clear = this::clearCaches;
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          clear.run();
        }
      });
    } else {
      clear.run();
    }
    return result;
  }

  private void clearCaches() {
    for (String cacheName : CACHE_NAMES) {
      CacheManager manager = cacheManager.getIfAvailable();
      if (manager == null) return;
      var cache = manager.getCache(cacheName);
      if (cache != null) cache.clear();
    }
  }
}
