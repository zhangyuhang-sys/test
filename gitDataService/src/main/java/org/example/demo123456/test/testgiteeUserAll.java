package org.example.demo123456.test;

import org.example.demo123456.Service.Impl.GiteeRepoStatsServiceImpl;
import org.example.demo123456.Service.Impl.GiteeUserRepoStatsService;
import org.example.demo123456.Token.TokenManager;

import java.util.Map;

public class testgiteeUserAll {
    public static void main(String[] args) {
        // 配置项
        String targetUsername = "sunlightcs"; // 要统计的用户名
        String giteeToken = "";

        try {
            // 1. 手动初始化TokenManager（设置测试用Token）
            TokenManager tokenManager = new TokenManager();
            // 手动添加Gitee Token + 初始化切换/暂停阈值（关键：消除无效警告）
            initTestTokenManager(tokenManager, giteeToken, 100, 4000);

            // 2. 手动初始化GiteeRepoStatsServiceImpl45
            GiteeRepoStatsServiceImpl giteeRepoStatsService = new GiteeRepoStatsServiceImpl();
            // 手动设置TokenManager（需GiteeRepoStatsServiceImpl已添加setTokenManager方法）
            giteeRepoStatsService.setTokenManager(tokenManager);

            // 3. 手动初始化GiteeUserRepoStatsService，并注入依赖
            GiteeUserRepoStatsService statsService = new GiteeUserRepoStatsService();
            // 手动注入依赖（需GiteeUserRepoStatsService已添加对应setter方法）
            statsService.setSingleRepoStatsService(giteeRepoStatsService);
            statsService.setTokenManager(tokenManager);

            // 4. 执行统计（核心逻辑完全复用已有类）
            long startTime = System.currentTimeMillis();
            Map<String, Map<String, Integer>> allRepoStats = statsService.queryUserAllRepoStats(targetUsername);
            long endTime = System.currentTimeMillis();

            // 5. 打印汇总
            System.out.println("\n===== 📋 统计汇总 =====");
            System.out.println("总耗时：" + String.format("%.2f", (endTime - startTime) / 1000.0) + " 秒");
            System.out.println("统计仓库数：" + allRepoStats.size());

        } catch (Exception e) {
            System.err.println("执行失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 手动初始化Test用TokenManager，添加Gitee Token + 初始化切换/暂停阈值
     * @param tokenManager Token管理器实例
     * @param giteeToken Gitee有效Token
     * @param switchThreshold 切换阈值（默认100）
     * @param pauseThreshold 暂停阈值（默认4000）
     */
    private static void initTestTokenManager(TokenManager tokenManager, String giteeToken, int switchThreshold, int pauseThreshold) {
        try {
            // ========== 第一步：初始化切换阈值和暂停阈值（关键：消除无效警告） ==========
            // 反射设置tokenSwitchThreshold
            java.lang.reflect.Field switchThresholdField = TokenManager.class.getDeclaredField("tokenSwitchThreshold");
            switchThresholdField.setAccessible(true);
            switchThresholdField.set(tokenManager, switchThreshold);

            // 反射设置tokenPauseThreshold
            java.lang.reflect.Field pauseThresholdField = TokenManager.class.getDeclaredField("tokenPauseThreshold");
            pauseThresholdField.setAccessible(true);
            pauseThresholdField.set(tokenManager, pauseThreshold);

            // ========== 第二步：初始化platformTokenMap（添加Gitee Token） ==========
            java.lang.reflect.Field platformTokenMapField = TokenManager.class.getDeclaredField("platformTokenMap");
            platformTokenMapField.setAccessible(true);
            Map<String, java.util.List<org.example.demo123456.Token.PlatformToken>> platformTokenMap =
                    (Map<String, java.util.List<org.example.demo123456.Token.PlatformToken>>) platformTokenMapField.get(tokenManager);

            // 初始化Gitee Token列表
            java.util.List<org.example.demo123456.Token.PlatformToken> giteeTokens = new java.util.ArrayList<>();
            org.example.demo123456.Token.PlatformToken platformToken = new org.example.demo123456.Token.PlatformToken();
            platformToken.setToken(giteeToken);
            platformToken.setPlatform("Gitee");
            giteeTokens.add(platformToken);
            platformTokenMap.put("1", giteeTokens);

            // ========== 第三步：初始化platformTokenIndexMap ==========
            java.lang.reflect.Field platformTokenIndexMapField = TokenManager.class.getDeclaredField("platformTokenIndexMap");
            platformTokenIndexMapField.setAccessible(true);
            Map<String, java.util.concurrent.atomic.AtomicInteger> platformTokenIndexMap =
                    (Map<String, java.util.concurrent.atomic.AtomicInteger>) platformTokenIndexMapField.get(tokenManager);
            platformTokenIndexMap.put("1", new java.util.concurrent.atomic.AtomicInteger(0));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
