package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.Log;
import com.github.pagehelper.PageInfo;

public interface LogService {
    int insert(Log log);
    void asyncSave(Log log);
    boolean deleteById(Long id);
    boolean update(Log log);
    Log selectById(Long id);
    PageInfo<Log> selectList(Log query, int pageNum, int pageSize);
}
