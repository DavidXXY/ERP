package com.company.ops.api.modules.ai.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "ai_invocations")
public class AiInvocation extends BaseEntity {

  @Column(nullable = false, length = 40)
  private String scene;

  @Column(length = 80)
  private String model;

  @Column(name = "input_chars", nullable = false)
  private int inputChars;

  @Column(name = "output_chars", nullable = false)
  private int outputChars;

  @Column(name = "latency_ms", nullable = false)
  private long latencyMs;

  @Column(nullable = false)
  private boolean success;

  @Column(name = "error_message", length = 500)
  private String errorMessage;

  public String getScene() {
    return scene;
  }

  public void setScene(String scene) {
    this.scene = scene;
  }

  public String getModel() {
    return model;
  }

  public void setModel(String model) {
    this.model = model;
  }

  public int getInputChars() {
    return inputChars;
  }

  public void setInputChars(int inputChars) {
    this.inputChars = inputChars;
  }

  public int getOutputChars() {
    return outputChars;
  }

  public void setOutputChars(int outputChars) {
    this.outputChars = outputChars;
  }

  public long getLatencyMs() {
    return latencyMs;
  }

  public void setLatencyMs(long latencyMs) {
    this.latencyMs = latencyMs;
  }

  public boolean isSuccess() {
    return success;
  }

  public void setSuccess(boolean success) {
    this.success = success;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }
}
