package com.jing.log.service;

import com.jing.log.entity.OperationLog;

public interface ILogService {
    void save(OperationLog log);
}