package org.example.demo123456.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.example.demo123456.pojo.UserNonSelfRepo;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 用户-非自建仓库关联表 Mapper 接口
 */


public interface UserNonSelfRepoMapper  extends BaseMapper<UserNonSelfRepo> {


}
