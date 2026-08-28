package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.SysConfig;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysConfigMapper {
    List<SysConfig> selectList();
    SysConfig selectByKey(String configKey);
    int update(SysConfig config);
}
