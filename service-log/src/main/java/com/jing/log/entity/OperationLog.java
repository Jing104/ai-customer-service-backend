package com.jing.log.entity;


import lombok.Data;

import java.time.LocalDateTime;
@Data
public class OperationLog {
    private Long id;
    private String userName;
    private String method;
    private String uri;
    private String ip;
    private String params;
    private String result;
    private LocalDateTime createTime;


}
