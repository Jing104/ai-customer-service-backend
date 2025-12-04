package com.jing.log.mapper;

import com.jing.log.entity.OperationLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LogMapper {
    @Insert("INSERT INTO operation_log(user_name, uri, method, ip, params, result, create_time) VALUES (#{userName}, #{uri}, #{method}, #{ip}, #{params}, #{result}, #{createTime})")
    void insert(OperationLog log);
}
