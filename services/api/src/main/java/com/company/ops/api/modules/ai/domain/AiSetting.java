package com.company.ops.api.modules.ai.domain;

import com.company.ops.api.common.domain.BaseEntity;
import com.company.ops.api.common.security.EncryptedStringConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/** One administrator-managed AI configuration per tenant; environment variables remain the fallback. */
@Entity
@Table(name = "sys_ai_settings")
public class AiSetting extends BaseEntity {

  @Column(nullable = false)
  private boolean enabled;

  @Column(name = "base_url", length = 500)
  private String baseUrl;

  @Column(length = 120)
  private String model;

  @Convert(converter = EncryptedStringConverter.class)
  @Column(name = "api_key", length = 2048)
  private String apiKey;

  @Column(name = "timeout_seconds", nullable = false)
  private int timeoutSeconds = 30;

  @Column(name = "last_test_at")
  private OffsetDateTime lastTestAt;

  @Column(name = "last_test_ok")
  private Boolean lastTestOk;

  @Column(name = "last_test_message", length = 500)
  private String lastTestMessage;

  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public String getBaseUrl() {
    return baseUrl;
  }

  public void setBaseUrl(String baseUrl) {
    this.baseUrl = baseUrl;
  }

  public String getModel() {
    return model;
  }

  public void setModel(String model) {
    this.model = model;
  }

  public String getApiKey() {
    return apiKey;
  }

  public void setApiKey(String apiKey) {
    this.apiKey = apiKey;
  }

  public int getTimeoutSeconds() {
    return timeoutSeconds;
  }

  public void setTimeoutSeconds(int timeoutSeconds) {
    this.timeoutSeconds = timeoutSeconds;
  }

  public OffsetDateTime getLastTestAt() {
    return lastTestAt;
  }

  public void setLastTestAt(OffsetDateTime lastTestAt) {
    this.lastTestAt = lastTestAt;
  }

  public Boolean getLastTestOk() {
    return lastTestOk;
  }

  public void setLastTestOk(Boolean lastTestOk) {
    this.lastTestOk = lastTestOk;
  }

  public String getLastTestMessage() {
    return lastTestMessage;
  }

  public void setLastTestMessage(String lastTestMessage) {
    this.lastTestMessage = lastTestMessage;
  }
}
