package com.company.ops.api.modules.office.service.approval;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

/** Small shared helper for adapter permission checks. */
final class ApprovalAuthorities {

  private ApprovalAuthorities() {}

  static boolean has(Authentication authentication, String authority) {
    return authentication != null
        && authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .anyMatch(authority::equals);
  }
}
