package org.example.demo123456.ScheduledTask;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.example.demo123456.Enum.RepoConstant;
import org.example.demo123456.Service.Impl.GiteeRepoStatsServiceImpl;
import org.example.demo123456.Service.Impl.GiteeUserRepoStatsService;
import org.example.demo123456.Service.Impl.GithubRepoStatsServiceImpl;
import org.example.demo123456.Service.Impl.GithubUserRepoStatsService;
import org.example.demo123456.Service.PlatformUser;

import org.example.demo123456.Token.TokenManager;
import org.example.demo123456.mapper.GiteUserMapper;
import org.example.demo123456.mapper.GithubUserMapper;
import org.example.demo123456.mapper.UserContributionMapper;
import org.example.demo123456.mapper.UserNonSelfRepoMapper;
import org.example.demo123456.pojo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;


@Component
public class ContributionSyncSchedule {
    // ========== 配置项 ==========
    private static final int EXPIRE_EXTEND_DAYS = 5;
    private static final int RANDOM_USER_COUNT = 2;

    // ========== Mapper注入 ==========
    @Autowired
    private GiteUserMapper giteeUserMapper;
    @Autowired
    private GithubUserMapper githubUserMapper;
    @Autowired
    private UserNonSelfRepoMapper userNonSelfRepoMapper;
    @Autowired
    private UserContributionMapper userContributionMapper;

    // ========== API服务实例 ==========
    @Autowired
    private GiteeUserRepoStatsService giteeUserRepoStatsService;
    @Autowired
    private GiteeRepoStatsServiceImpl giteeRepoStatsService;
    @Autowired
    private GithubUserRepoStatsService githubUserRepoStatsService;
    @Autowired
    private GithubRepoStatsServiceImpl githubRepoStatsService;

    @Autowired
    private TokenManager tokenManager;

    // ========== 核心数据同步任务（定时执行：每小时执行一次） ==========
    @Scheduled(initialDelay = 3000, fixedDelay = 3600000)
    public void syncAllContribution() {
        System.out.println("===== 开始同步「Gitee+GitHub」贡献数据 =====");
        try {
            syncPlatformContribution(1); // Gitee平台类型1
            syncPlatformContribution(2); // GitHub平台类型2
        } catch (Exception e) {
            System.err.println("全局同步贡献数据异常：" + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("===== 所有平台贡献数据同步完成 =====");
    }

    // ========== 整点清零Token调用计数（清除暂停状态，重置次数） ==========
    @Scheduled(cron = "0 0 * * * ?")
    public void autoResetTokenApiCallCount() {
        try {
            tokenManager.resetAllApiCallCount(null); // 重置所有平台Token（计数+暂停状态）
        } catch (Exception e) {
            System.err.println("自动清零Token API调用次数异常：" + e.getMessage());
            e.printStackTrace();
        }
    }

    private void syncPlatformContribution(Integer platformType) {
        System.out.println("\n===== 开始同步平台[" + platformType + "]贡献数据 =====");
        List<? extends PlatformUser> expiredUserList = getExpiredUserList(platformType);
        if (CollectionUtils.isEmpty(expiredUserList)) {
            System.out.println("平台[" + platformType + "]暂无过期用户，跳过同步");
            return;
        }
        System.out.println("平台[" + platformType + "]查询到过期用户数量：" + expiredUserList.size());

        List<? extends PlatformUser> randomUsers = selectRandomUsers(expiredUserList, RANDOM_USER_COUNT);
        System.out.println("平台[" + platformType + "]随机选中同步用户：" +
                randomUsers.stream().map(PlatformUser::getTargetUsername).collect(Collectors.joining(",")));

        for (PlatformUser user : expiredUserList) {
            try {
                String targetUsername = user.getTargetUsername();
                Long userId = user.getId();
                System.out.println("\n----- 开始处理用户：" + targetUsername + "（ID：" + userId + "） -----");

                if (randomUsers.contains(user)) {
                    // 同步自建仓库
                    syncSelfRepoContribution(targetUsername, platformType);
                    // 同步非自建仓库
                    syncNonSelfRepoContribution(targetUsername, platformType);
                    // 更新用户过期时间
                    updateUserExpireTime(user, platformType);
                    System.out.println("用户" + targetUsername + "过期时间已延长" + EXPIRE_EXTEND_DAYS + "天");
                } else {
                    System.out.println("用户" + targetUsername + "未被选中，跳过所有仓库同步");
                }

            } catch (Exception e) {
                System.err.println("处理用户" + user.getTargetUsername() + "失败：" + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * 同步自建仓库贡献数据（每个仓库完成后检查Token切换）
     */
    private void syncSelfRepoContribution(String targetUsername, Integer platformType) {
        System.out.println("\n----- 开始同步用户" + targetUsername + "自建仓库贡献数据 -----");
        Map<String, Map<String, Integer>> repoStatsMap = new HashMap<>();

        // 1. 获取可用Token
        String availableToken = tokenManager.getAvailableToken(platformType);
        if (availableToken == null) {
            System.err.println("平台[" + platformType + "]无可用 Token，跳过用户" + targetUsername + "自建仓库同步");
            return;
        }

        // 2. 调用API获取数据
        try {
            if (1 == platformType) {
                repoStatsMap = giteeUserRepoStatsService.queryUserAllRepoStats(targetUsername);
            } else if (2 == platformType) {
                Map<String, Object> githubRepoStatsMapRaw = githubUserRepoStatsService.statsUserAllRepos(targetUsername);
                Map<String, Map<String, Object>> githubRepoStatsMap = new HashMap<>();
                if (!CollectionUtils.isEmpty(githubRepoStatsMapRaw)) {
                    // 根据实际的数据结构进行转换
                    for (Map.Entry<String, Object> entry : githubRepoStatsMapRaw.entrySet()) {
                        String repoName = entry.getKey();
                        Object repoData = entry.getValue();

                        if (repoData instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> repoStats = (Map<String, Object>) repoData;
                            githubRepoStatsMap.put(repoName, repoStats);
                        }
                    }
                }
                repoStatsMap = convertGithubRepoStats(targetUsername, githubRepoStatsMap);
            }
        } catch (Exception e) {
            System.err.println("调用自建仓库API失败：" + e.getMessage());
            return;
        }

        if (CollectionUtils.isEmpty(repoStatsMap)) {
            System.out.println("用户" + targetUsername + "暂无自建仓库统计数据，跳过");
            return;
        }

        // 3. 遍历仓库插入数据，每完成一个仓库检查Token切换
        for (Map.Entry<String, Map<String, Integer>> entry : repoStatsMap.entrySet()) {
            String repoFullName = entry.getKey();
            Map<String, Integer> stats = entry.getValue();
            String[] repoInfo = repoFullName.split("/");
            if (repoInfo.length < 2) {
                System.err.println("仓库完整名称格式异常：" + repoFullName + "，跳过");
                continue;
            }
            String repoOwner = repoInfo[0];
            String repoName = repoInfo[1];

            UserContribution contributionPO = buildContributionPO(
                    targetUsername,
                    repoOwner,
                    repoName,
                    platformType,
                    1, // 1=自建仓库
                    stats
            );

            userContributionMapper.insert(contributionPO);
            System.out.println("仓库" + repoFullName + "贡献数据已插入结果表");

            // 单个仓库完成后：检查并切换Token（核心：实现满100次立即切换）
            tokenManager.checkAndSwitchTokenAfterRepo(platformType);
        }
        System.out.println("用户" + targetUsername + "自建仓库贡献数据同步完成");
    }

    /**
     * 同步非自建仓库贡献数据（每个仓库完成后检查Token切换）
     */
    private void syncNonSelfRepoContribution(String targetUsername, Integer platformType) {
        System.out.println("\n----- 开始同步用户" + targetUsername + "非自建仓库贡献数据 -----");

        // 1. 获取可用Token
        String availableToken = tokenManager.getAvailableToken(platformType);
        if (availableToken == null) {
            System.err.println("平台[" + platformType + "]无可用 Token，跳过用户" + targetUsername + "非自建仓库同步");
            return;
        }

        QueryWrapper<UserNonSelfRepo> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", targetUsername)
                .eq("platform_type", platformType);
        List<UserNonSelfRepo> nonSelfRepoList = userNonSelfRepoMapper.selectList(queryWrapper);

        if (CollectionUtils.isEmpty(nonSelfRepoList)) {
            System.out.println("用户" + targetUsername + "暂无非自建仓库，跳过");
            return;
        }
        System.out.println("用户" + targetUsername + "查询到非自建仓库数量：" + nonSelfRepoList.size());

        // 2. 遍历非自建仓库，每完成一个仓库检查Token切换
        for (UserNonSelfRepo nonSelfRepo : nonSelfRepoList) {
            try {
                String repoOwner = nonSelfRepo.getRepoOwner();
                String repoName = nonSelfRepo.getRepoName();
                String repoFullName = repoOwner + "/" + repoName;
                System.out.println("正在处理非自建仓库：" + repoFullName);

                Map<String, Integer> stats = new HashMap<>();
                // 调用API获取数据
                try {
                    if (1 == platformType) {
                        stats = giteeRepoStatsService.queryRepoStats(targetUsername, repoOwner, repoName);
                    } else if (2 == platformType) {
                        stats = githubRepoStatsService.queryRepoStats(targetUsername, repoOwner, repoName);
                    }
                } catch (Exception e) {
                    System.err.println("调用非自建仓库API失败：" + e.getMessage());
                    continue;
                }

                UserContribution contributionPO = buildContributionPO(
                        targetUsername,
                        repoOwner,
                        repoName,
                        platformType,
                        2, // 2=非自建仓库
                        stats
                );

                userContributionMapper.insert(contributionPO);
                System.out.println("非自建仓库" + repoFullName + "贡献数据已插入结果表");

                // 单个仓库完成后：检查并切换Token
                tokenManager.checkAndSwitchTokenAfterRepo(platformType);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        System.out.println("用户" + targetUsername + "非自建仓库贡献数据同步完成");
    }



    /**
     * 获取指定平台的过期用户列表
     * 
     * @param platformType 平台类型，1为Gitee，2为GitHub
     * @return 过期用户列表
     */
    private List<? extends PlatformUser> getExpiredUserList(Integer platformType) {
        Date currentTime = new Date();
        if (RepoConstant.PlatformType.PLATFORM_GITEE.getCode().equals(platformType)) {
            QueryWrapper<GiteeUser> queryWrapper = new QueryWrapper<>();
            queryWrapper.lt("business_expire_time", currentTime);
            return giteeUserMapper.selectList(queryWrapper);
        } else {
            QueryWrapper<GithubUser> queryWrapper = new QueryWrapper<>();
            queryWrapper.lt("business_expire_time", currentTime);
            return githubUserMapper.selectList(queryWrapper);
        }
    }


    /**
     * 从用户列表中随机选择指定数量的用户
     *
     * @param userList 用户列表
     * @param count    需要选择的用户数量
     * @return 随机选择的用户列表
     */
    private List<? extends PlatformUser> selectRandomUsers(List<? extends PlatformUser> userList, int count) {
        if (CollectionUtils.isEmpty(userList) || count <= 0) {
            return new ArrayList<>();
        }
        if (userList.size() <= count) {
            return userList;
        }
        List<PlatformUser> shuffledList = new ArrayList<>((Collection<? extends PlatformUser>) userList);
        Collections.shuffle(shuffledList);
        return shuffledList.subList(0, count);
    }

    private UserContribution buildContributionPO(String username, String repoOwner, String repoName,
                                                 Integer platformType, Integer repoType, Map<String, Integer> stats) {
        UserContribution po = new UserContribution();
        po.setUsername(username);
        po.setRepoOwner(repoOwner);
        po.setRepoName(repoName);
        po.setPlatformType(platformType);
        po.setRepoType(repoType);

        po.setPrMergedCount(stats.getOrDefault("mergedPrCount", 0));
        po.setCodeCommitCount(stats.getOrDefault("commitCount", 0));
        po.setCodeAddLines(stats.getOrDefault("addedLines", 0).longValue());
        po.setCodeDeleteLines(stats.getOrDefault("deletedLines", 0).longValue());
        po.setPrReviewCount(stats.getOrDefault("reviewOthersPrCount", 0));
        po.setReviewAdoptCount(stats.getOrDefault("reviewApprovedCount", 0));
        po.setValidIssueCount(stats.getOrDefault("validIssueCount", 0));
        po.setSolvedIssueCount(stats.getOrDefault("solvedIssueCount", 0));
        po.setRepoStarTotalCount(stats.getOrDefault("repoStarTotalCount", 0).longValue());
        po.setMediumStarRepoCount(stats.getOrDefault("mediumStarRepoCount", 0));
        po.setHighStarRepoCount(stats.getOrDefault("highStarRepoCount", 0));
        po.setMostUsedLanguageTypeCount(stats.getOrDefault("mostUsedLanguageTypeCount", 0));

        po.setCreateTime(new Date());
        po.setUpdateTime(new Date());
        return po;
    }

    private void updateUserExpireTime(PlatformUser user, Integer platformType) {
        long newExpireTimeMillis = System.currentTimeMillis() + (long) EXPIRE_EXTEND_DAYS * 24 * 60 * 60 * 1000;
        Date newExpireTime = new Date(newExpireTimeMillis);
        user.setBusinessExpireTime(newExpireTime);

        if (RepoConstant.PlatformType.PLATFORM_GITEE.getCode().equals(platformType)) {
            GiteeUser giteeUser = (GiteeUser) user;
            giteeUserMapper.updateById(giteeUser);
        } else {
            GithubUser githubUser = (GithubUser) user;
            githubUserMapper.updateById(githubUser);
        }
    }

    /**
     * 将GitHub仓库统计数据从Object类型转换为Integer类型
     * 该方法处理从GitHub API获取的原始数据，将其转换为统一的Integer格式
     * 
     * @param targetUsername 用户名，用于构建仓库全名
     * @param githubRepoStatsMap 原始的GitHub仓库统计数据，格式为Map<String, Map<String, Object>>
     * @return 转换后的数据，格式为Map<String, Map<String, Integer>>
     */
    private Map<String, Map<String, Integer>> convertGithubRepoStats(String targetUsername, Map<String, Map<String, Object>> githubRepoStatsMap) {
        Map<String, Map<String, Integer>> resultMap = new HashMap<>();
        if (CollectionUtils.isEmpty(githubRepoStatsMap)) {
            return resultMap;
        }

        for (Map.Entry<String, Map<String, Object>> entry : githubRepoStatsMap.entrySet()) {
            String repoName = entry.getKey();
            Map<String, Object> githubStats = entry.getValue();
            Map<String, Integer> stats = new HashMap<>();

            stats.put("mergedPrCount", (Integer) githubStats.getOrDefault("mergedPrCount", 0));
            stats.put("commitCount", (Integer) githubStats.getOrDefault("commitCount", 0));
            stats.put("addedLines", (Integer) githubStats.getOrDefault("addedLines", 0));
            stats.put("deletedLines", (Integer) githubStats.getOrDefault("deletedLines", 0));
            stats.put("reviewOthersPrCount", (Integer) githubStats.getOrDefault("reviewOthersPrCount", 0));
            stats.put("reviewApprovedCount", (Integer) githubStats.getOrDefault("reviewApprovedCount", 0));
            stats.put("validIssueCount", (Integer) githubStats.getOrDefault("validIssueCount", 0));
            stats.put("solvedIssueCount", (Integer) githubStats.getOrDefault("solvedIssueCount", 0));
            stats.put("repoStarTotalCount", (Integer) githubStats.getOrDefault("repoStarTotalCount", 0));
            stats.put("mediumStarRepoCount", (Integer) githubStats.getOrDefault("mediumStarRepoCount", 0));
            stats.put("highStarRepoCount", (Integer) githubStats.getOrDefault("highStarRepoCount", 0));
            stats.put("mostUsedLanguageTypeCount", (Integer) githubStats.getOrDefault("mostUsedLanguageTypeCount", 0));

            String repoFullName = targetUsername + "/" + repoName;
            resultMap.put(repoFullName, stats);
        }
        return resultMap;
    }
}