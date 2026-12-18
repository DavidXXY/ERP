package com.company.ops.api.common.time;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** 统一业务日期和时间来源，避免各模块自行使用服务器默认时区。 */
@Component
public class BusinessTime {
  private final ZoneId zoneId;
  private final Clock clock;

  @Autowired
  public BusinessTime(@Value("${ops.business-zone:Asia/Shanghai}") String zone) {
    this(zone, Clock.system(ZoneId.of(zone)));
  }

  public BusinessTime(String zone, Clock clock) {
    this.zoneId = ZoneId.of(zone);
    this.clock = clock.withZone(zoneId);
  }

  public ZoneId zoneId() {
    return zoneId;
  }

  public LocalDate today() {
    return LocalDate.now(clock);
  }

  public OffsetDateTime now() {
    return OffsetDateTime.now(clock);
  }
}
