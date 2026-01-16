package org.example.demo123456.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.example.demo123456.pojo.GithubUser;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * GitHub用户表 Mapper 接口
 */


public interface GithubUserMapper extends BaseMapper<GithubUser> {

}