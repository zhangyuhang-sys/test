package org.example.demo123456.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.example.demo123456.Vo.RepoContributionVO;
import org.example.demo123456.pojo.UserContribution;

import java.util.List;

/**
 * 通用用户贡献数据表 Mapper 接口
 */


public interface UserContributionMapper  extends BaseMapper<UserContribution> {

    /**
     * 按用户名+平台查询所有唯一仓库的最新贡献数据
     * 解决重复数据：GROUP BY 唯一仓库 + 子查询取最新创建时间
     */
    List<RepoContributionVO> selectLatestRepoListByUsernameAndPlatform(
            @Param("username") String username,
            @Param("platformType") Integer platformType
    );

    /**
     * 按用户名+仓库名+平台查询最新贡献数据
     * 解决重复数据：ORDER BY createTime DESC + LIMIT 1
     */
    RepoContributionVO selectLatestRepoDataByUsernameAndRepoNameAndPlatform(
            @Param("username") String username,
            @Param("repoName") String repoName,
            @Param("platformType") Integer platformType
    );

}