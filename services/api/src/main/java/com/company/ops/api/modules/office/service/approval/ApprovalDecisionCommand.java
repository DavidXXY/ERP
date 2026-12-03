package com.company.ops.api.modules.office.service.approval;

/** Normalized decision passed to one approval source adapter. */
public record ApprovalDecisionCommand(String decision, String comment, String actorName) {}
