package com.jing.log.service.impl;

import com.jing.log.entity.OperationLog;
import com.jing.log.mapper.LogMapper;
import com.jing.log.service.ILogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LogServiceImpl implements ILogService {
    @Autowired
    private LogMapper logMapper;

    @Override
    public void save(OperationLog log) {
        logMapper.insert(log);
    }
}