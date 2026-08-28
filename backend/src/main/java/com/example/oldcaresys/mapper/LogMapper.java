package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.Log;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface LogMapper {
    int insert(Log log);
    int deleteById(Long id);
    int update(Log log);
    Log selectById(Long id);
    List<Log> selectList(Log query);
}
