package org.example.demo123456.Service;

import java.util.Map;

public interface IRepoStatsService {
    /**
     * 查询单个用户-仓库的核心统计指标
     * @param username 目标用户名
     * @param repoOwner 仓库所有者（通常和用户名一致，组织仓库时为组织名）
     * @param repoName 仓库名称
     * @return 统计结果 Map，包含：
     *         mergedPrCount - PR合并数
     *         commitCount - 提交次数
     *         addedLines - 代码新增行数
     *         deletedLines - 代码删除行数
     *         reviewCount - PR评审次数
     *         contributedRepoCount - 贡献仓库数
     */
    Map<String, Integer> queryRepoStats(String username, String repoOwner, String repoName);

    /**
     * 获取平台标识（github/gitee）
     */
    String getPlatform();

}
