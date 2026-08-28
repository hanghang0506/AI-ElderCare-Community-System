package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.SysConfig;

import java.util.List;

public interface SysConfigService {
    List<SysConfig> list();
    SysConfig getByKey(String configKey);
    String getString(String configKey);
    int getInt(String configKey);
    long getLong(String configKey);
    boolean update(SysConfig config);
}
