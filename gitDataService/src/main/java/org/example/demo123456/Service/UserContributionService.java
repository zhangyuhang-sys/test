package org.example.demo123456.Service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.demo123456.Vo.RepoContributionVO;
import org.example.demo123456.pojo.UserContribution;

import java.util.List;

public interface UserContributionService extends IService<UserContribution> {
    /**
     * 按用户名+平台查询所有唯一仓库的最新贡献数据
     * @param username 用户名
     * @param platformType 平台类型（1=Gitee，2=GitHub）
     * @return 仓库+最新贡献数据列表
     */
    List<RepoContributionVO> getLatestRepoList(String username, Integer platformType);

    /**
     * 按用户名+仓库名+平台查询最新贡献数据
     * @param username 用户名
     * @param repoName 仓库名
     * @param platformType 平台类型（1=Gitee，2=GitHub）
     * @return 仓库+最新贡献数据
     */
    RepoContributionVO getLatestRepoDetail(String username, String repoName, Integer platformType);
}
