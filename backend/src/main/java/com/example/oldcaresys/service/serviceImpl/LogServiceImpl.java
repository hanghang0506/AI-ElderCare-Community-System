package com.example.oldcaresys.service.serviceImpl;

import com.example.oldcaresys.entity.Log;
import com.example.oldcaresys.mapper.LogMapper;
import com.example.oldcaresys.service.LogService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LogServiceImpl implements LogService {

    @Autowired
    private LogMapper logMapper;

    @Override
    public int insert(Log log) {
        return logMapper.insert(log);
    }

    @Async("logExecutor")
    @Override
    public void asyncSave(Log log) {
        logMapper.insert(log);
    }

    @Override
    public boolean deleteById(Long id) {
        return logMapper.deleteById(id) > 0;
    }

    @Override
    public boolean update(Log log) {
        return logMapper.update(log) > 0;
    }

    @Override
    public Log selectById(Long id) {
        return logMapper.selectById(id);
    }

    @Override
    public PageInfo<Log> selectList(Log query, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<Log> logs = logMapper.selectList(query);
        return new PageInfo<>(logs);
    }
}
