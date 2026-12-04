package com.company.ops.api.modules.ai.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsResponse;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsTestRequest;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiModelsRequest;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiModelsResponse;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsTestResponse;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.UpdateAiSettingsRequest;
import com.company.ops.api.modules.ai.service.AiSettingsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai/settings")
public class AiSettingsController {

  private final AiSettingsService aiSettingsService;

  public AiSettingsController(AiSettingsService aiSettingsService) {
    this.aiSettingsService = aiSettingsService;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('system:ai:manage')")
  public ApiResponse<AiSettingsResponse> get() {
    return ApiResponse.ok(aiSettingsService.get());
  }

  @PutMapping
  @PreAuthorize("hasAuthority('system:ai:manage')")
  public ApiResponse<AiSettingsResponse> update(@RequestBody UpdateAiSettingsRequest request) {
    return ApiResponse.ok(aiSettingsService.update(request));
  }

  @PostMapping("/models")
  @PreAuthorize("hasAuthority('system:ai:manage')")
  public ApiResponse<AiModelsResponse> models(@RequestBody AiModelsRequest request) {
    return ApiResponse.ok(aiSettingsService.models(request));
  }

  @PostMapping("/test")
  @PreAuthorize("hasAuthority('system:ai:manage')")
  public ApiResponse<AiSettingsTestResponse> test(@RequestBody AiSettingsTestRequest request) {
    return ApiResponse.ok(aiSettingsService.test(request));
  }
}
