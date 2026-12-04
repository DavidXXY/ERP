package com.company.ops.api.modules.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.config.AiProperties;
import com.company.ops.api.modules.ai.config.AiRuntimeConfig;
import com.company.ops.api.modules.ai.domain.AiSetting;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsResponse;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsTestRequest;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.UpdateAiSettingsRequest;
import com.company.ops.api.modules.ai.repository.AiSettingRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiSettingsServiceTest {

  @Mock private AiSettingRepository repository;

  private AiProperties properties;
  private AiSettingsService service;

  @BeforeEach
  void setUp() {
    properties = new AiProperties();
    service = new AiSettingsService(repository, properties);
  }

  @Test
  void fallsBackToEnvironmentWhenDatabaseRowIsAbsent() {
    properties.setEnabled(true);
    properties.setBaseUrl("https://api.deepseek.com/v1");
    properties.setApiKey("sk-env-123456");
    properties.setModel("deepseek-chat");
    when(repository.findFirstByOrderByCreatedAtAsc()).thenReturn(Optional.empty());

    AiRuntimeConfig config = service.resolve();

    assertThat(config.source()).isEqualTo("ENV");
    assertThat(config.isConfigured()).isTrue();
    assertThat(config.model()).isEqualTo("deepseek-chat");
  }

  @Test
  void databaseRowOverridesEnvironmentEvenWhenDisabled() {
    AiSetting setting = new AiSetting();
    setting.setEnabled(false);
    setting.setBaseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1");
    setting.setModel("qwen-plus");
    properties.setEnabled(true);
    when(repository.findFirstByOrderByCreatedAtAsc()).thenReturn(Optional.of(setting));

    AiRuntimeConfig config = service.resolve();

    assertThat(config.source()).isEqualTo("DATABASE");
    assertThat(config.isConfigured()).isFalse();
    assertThat(config.model()).isEqualTo("qwen-plus");
  }

  @Test
  void updateKeepsExistingKeyWhenBlankAndMasksIt() {
    AiSetting existing = new AiSetting();
    existing.setEnabled(true);
    existing.setBaseUrl("https://api.deepseek.com/v1");
    existing.setModel("deepseek-chat");
    existing.setApiKey("sk-live-abcdefgh");
    when(repository.findFirstByOrderByCreatedAtAsc()).thenReturn(Optional.of(existing));
    when(repository.save(any(AiSetting.class))).thenAnswer(invocation -> invocation.getArgument(0));

    AiSettingsResponse response = service.update(
        new UpdateAiSettingsRequest(true, "https://api.deepseek.com/v1/", "deepseek-chat", "  ", 45, false));

    assertThat(existing.getApiKey()).isEqualTo("sk-live-abcdefgh");
    assertThat(existing.getTimeoutSeconds()).isEqualTo(45);
    assertThat(response.apiKeyConfigured()).isTrue();
    assertThat(response.apiKeyMasked()).isEqualTo("****efgh");
    assertThat(response.configured()).isTrue();
  }

  @Test
  void updateRejectsEnabledConfigurationWithoutApiKey() {
    when(repository.findFirstByOrderByCreatedAtAsc()).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.update(
        new UpdateAiSettingsRequest(true, "https://api.deepseek.com/v1", "deepseek-chat", "", 30, false)))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("API Key");
  }

  @Test
  void testRejectsNonHttpBaseUrlBeforeCallingProvider() {
    assertThatThrownBy(() -> service.test(
        new AiSettingsTestRequest(true, "file:///etc/passwd", "deepseek-chat", "sk-x", 10)))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("http");
  }
}
