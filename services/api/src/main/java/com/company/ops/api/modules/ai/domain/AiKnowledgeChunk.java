package com.company.ops.api.modules.ai.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "ai_knowledge_chunks")
public class AiKnowledgeChunk extends BaseEntity {

  @Column(nullable = false, length = 200)
  private String title;

  @Column(nullable = false, length = 8000)
  private String content;

  @Column(name = "source_type", length = 40)
  private String sourceType;

  @Column(name = "source_no", length = 120)
  private String sourceNo;

  @Column(length = 200)
  private String tags;

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public String getSourceType() {
    return sourceType;
  }

  public void setSourceType(String sourceType) {
    this.sourceType = sourceType;
  }

  public String getSourceNo() {
    return sourceNo;
  }

  public void setSourceNo(String sourceNo) {
    this.sourceNo = sourceNo;
  }

  public String getTags() {
    return tags;
  }

  public void setTags(String tags) {
    this.tags = tags;
  }
}
