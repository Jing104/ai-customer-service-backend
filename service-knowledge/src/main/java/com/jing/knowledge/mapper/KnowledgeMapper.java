package com.jing.knowledge.mapper;

import com.jing.knowledge.entity.Knowledge;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface KnowledgeMapper {


    void insertKnowledge(Knowledge knowledge);


    Knowledge selectById(Integer id);


    List<Knowledge> selectAll();


    void updateKnowledge(Knowledge knowledge);


    void deleteKnowledge(Integer id);

    List<Knowledge> selectAllByUserId(Integer userId);
}