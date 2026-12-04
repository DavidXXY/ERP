package com.company.ops.api.modules.inventory.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "inv_warehouses")
public class Warehouse extends BaseEntity {

  @Column(nullable = false, length = 64) private String code;
  @Column(nullable = false, length = 160) private String name;
  @Column(length = 240) private String address;
  @Column(length = 80) private String manager;
  @Column(nullable = false) private boolean active = true;

  public String getCode() { return code; }
  public void setCode(String value) { code = value; }
  public String getName() { return name; }
  public void setName(String value) { name = value; }
  public String getAddress() { return address; }
  public void setAddress(String value) { address = value; }
  public String getManager() { return manager; }
  public void setManager(String value) { manager = value; }
  public boolean isActive() { return active; }
  public void setActive(boolean value) { active = value; }
}
