/*
package org.example.demo123456.test;

import org.example.demo123456.Service.Impl.GithubRepoStatsServiceImpl;
import org.example.demo123456.Service.Impl.GithubUserRepoStatsService;
import org.example.demo123456.Token.PlatformToken;
import org.example.demo123456.Token.TokenManager;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class testgithubUsernameAll {
    // 提供获取HttpClient的方法（需在GithubRepoStatsService中新增getHttpClient方法）
    public static void main(String[] args) {
        // 测试配置项：替换为你的GitHub Token和要查询的用户名
        String githubToken = "";
        String username = "MengTo"; // 确保该用户存在公开仓库

        try {
            System.out.println("===== 初始化 TokenManager & GitHub 全仓库统计服务 =====");
            // 1. 初始化TokenManager
            TokenManager tokenManager = new TokenManager();

            // 2. 反射初始化TokenManager（注入GitHub Token + 设置阈值）
            initTestGithubTokenManager(tokenManager, githubToken, 100, 4000);

            // 3. 手动初始化GithubRepoStatsServiceImpl，并注入TokenManager
            GithubRepoStatsServiceImpl repoStatsService = new GithubRepoStatsServiceImpl();
            repoStatsService.setTokenManager(tokenManager);

            // 4. 手动初始化GithubUserRepoStatsService，移除硬编码Token构造，注入依赖
            GithubUserRepoStatsService userStatsService = new GithubUserRepoStatsService();
            userStatsService.setRepoStatsService(repoStatsService);
            userStatsService.setTokenManager(tokenManager);

            // 5. 执行全仓库统计（修正返回值类型）
            long startTime = System.currentTimeMillis();
            Map<String, Object> finalResult = userStatsService.statsUserAllRepos(username);
            long endTime = System.currentTimeMillis();

            // 6. 解析仓库级和用户级统计结果
            Map<String, Map<String, Object>> repoLevelStats = (Map<String, Map<String, Object>>) finalResult.getOrDefault("repoLevelStats", new HashMap<>());
            Map<String, Integer> userLevelStats = (Map<String, Integer>) finalResult.getOrDefault("userLevelStats", new HashMap<>());

            // 7. 打印统计汇总
            System.out.println("\n===== 📋 GitHub 用户全仓库统计汇总 =====");
            System.out.println("目标用户：" + username);
            System.out.println("总耗时：" + String.format("%.2f", (endTime - startTime) / 1000.0) + " 秒");
            System.out.println("统计仓库数：" + repoLevelStats.size());
            System.out.println("=====================================");

            // 8. 遍历打印每个仓库的统计结果（仅仓库级指标）
            for (Map.Entry<String, Map<String, Object>> entry : repoLevelStats.entrySet()) {
                String repoName = entry.getKey();
                Map<String, Object> repoStats = entry.getValue();
                System.out.println("\n🏠 仓库：" + username + "/" + repoName);
                System.out.println("-------------------------------------");
                System.out.println("1. PR 合并数：\t\t" + repoStats.getOrDefault("mergedPrCount", 0));
                System.out.println("2. 代码提交次数：\t" + repoStats.getOrDefault("commitCount", 0));
                System.out.println("3. 代码新增行数：\t" + repoStats.getOrDefault("addedLines", 0));
                System.out.println("4. 代码删除行数：\t" + repoStats.getOrDefault("deletedLines", 0));
                System.out.println("5. 参与他人PR评审数：\t" + repoStats.getOrDefault("reviewOthersPrCount", 0));
                System.out.println("6. 评审意见被采纳数：\t" + repoStats.getOrDefault("reviewApprovedCount", 0));
                System.out.println("7. 有效发起议题数：\t" + repoStats.getOrDefault("validIssueCount", 0));
                System.out.println("8. 议题被解决数：\t" + repoStats.getOrDefault("solvedIssueCount", 0));
            }

            // 9. 单独打印用户级统计结果
            System.out.println("\n===== 📋 GitHub 用户级统计结果 =====");
            System.out.println("目标用户：" + username);
            System.out.println("-------------------------------------");
            System.out.println("1. 个人公开仓库星标总数：\t" + userLevelStats.getOrDefault("repoStarTotalCount", 0));
            System.out.println("2. 星标数 >=50 且 <100 仓库数：\t" + userLevelStats.getOrDefault("mediumStarRepoCount", 0));
            System.out.println("3. 星标数 >=100 仓库数：\t" + userLevelStats.getOrDefault("highStarRepoCount", 0));
            System.out.println("4. 最常用语言种类数（Java/Python/Go）：\t" + userLevelStats.getOrDefault("mostUsedLanguageTypeCount", 0));
            System.out.println("=====================================");

            // 10. 关闭线程池，释放资源
            userStatsService.shutdown();
        } catch (Exception e) {
            // 异常处理
            System.err.println("\n=====================================");
            System.err.println("            ❌ 全仓库统计失败           ");
            System.err.println("=====================================");
            System.err.println("错误原因：" + e.getMessage());
            System.err.println("-------------------------------------");
            e.printStackTrace();
            System.err.println("\n===== 💡 常见解决方案 =====");
            if (e.getMessage().contains("401")) {
                System.err.println("1. Token无效：请检查GitHub Token是否有效，是否拥有repo权限");
            } else if (e.getMessage().contains("404")) {
                System.err.println("2. 用户不存在：请确认用户名 " + username + " 正确，且存在公开仓库");
            } else if (e.getMessage().contains("timeout")) {
                System.err.println("3. 网络超时：请增大请求间隔时间，或检查网络连接");
            } else if (e.getMessage().contains("ClassCastException")) {
                System.err.println("4. 类型转换异常：请确认业务类返回值与测试类接收值一致（参考修正后的业务类）");
            }
        }
    }

    */
/**
     * 手动初始化Test用TokenManager，注入GitHub Token + 设置切换/暂停阈值
     * 与testgithub.java共用该方法，确保一致性
     *//*

    private static void initTestGithubTokenManager(TokenManager tokenManager, String githubToken, int switchThreshold, int pauseThreshold) {
        try {
            // ========== 第一步：先调用 init() 方法，让 TokenManager 完成自身初始化 ==========
            tokenManager.init();

            // ========== 第二步：再设置 Token 切换阈值和暂停阈值 ==========
            Field switchThresholdField = ReflectionUtils.findField(TokenManager.class, "tokenSwitchThreshold");
            if (switchThresholdField != null) {
                switchThresholdField.setAccessible(true);
                ReflectionUtils.setField(switchThresholdField, tokenManager, switchThreshold);
            }

            Field pauseThresholdField = ReflectionUtils.findField(TokenManager.class, "tokenPauseThreshold");
            if (pauseThresholdField != null) {
                pauseThresholdField.setAccessible(true);
                ReflectionUtils.setField(pauseThresholdField, tokenManager, pauseThreshold);
            }

            // ========== 第三步：初始化 platformTokenMap（注入 GitHub Token，平台类型=2） ==========
            Field platformTokenMapField = ReflectionUtils.findField(TokenManager.class, "platformTokenMap");
            if (platformTokenMapField != null) {
                platformTokenMapField.setAccessible(true);
                Map<String, List<PlatformToken>> platformTokenMap = (Map<String, List<PlatformToken>>) platformTokenMapField.get(tokenManager);
                if (platformTokenMap == null) {
                    platformTokenMap = new HashMap<>();
                    ReflectionUtils.setField(platformTokenMapField, tokenManager, platformTokenMap);
                }

                List<PlatformToken> githubTokens = new ArrayList<>();
                PlatformToken platformToken = new PlatformToken();
                platformToken.setToken(githubToken);
                platformToken.setPlatform("GitHub");
                githubTokens.add(platformToken);
                // 同时兼容 字符串"2" 和 整数2（双重注入，确保匹配）
                platformTokenMap.put("2", githubTokens);
                // 若 TokenManager 内部用整数作为键，补充注入（需根据实际情况调整）
                Field platformTokenMapFieldInt = ReflectionUtils.findField(TokenManager.class, "platformTokenMap");
                if (platformTokenMapFieldInt != null) {
                    Map<Integer, List<PlatformToken>> platformTokenMapInt = (Map<Integer, List<PlatformToken>>) platformTokenMapFieldInt.get(tokenManager);
                    if (platformTokenMapInt == null) {
                        platformTokenMapInt = new HashMap<>();
                        ReflectionUtils.setField(platformTokenMapFieldInt, tokenManager, platformTokenMapInt);
                    }
                    platformTokenMapInt.put(2, githubTokens);
                }
            }

            // ========== 第四步：初始化 platformTokenIndexMap（同时兼容字符串和整数键） ==========
            Field platformTokenIndexMapField = ReflectionUtils.findField(TokenManager.class, "platformTokenIndexMap");
            if (platformTokenIndexMapField != null) {
                platformTokenIndexMapField.setAccessible(true);
                // 先处理字符串键
                Map<String, AtomicInteger> platformTokenIndexMapStr = (Map<String, AtomicInteger>) platformTokenIndexMapField.get(tokenManager);
                if (platformTokenIndexMapStr == null) {
                    platformTokenIndexMapStr = new HashMap<>();
                    ReflectionUtils.setField(platformTokenIndexMapField, tokenManager, platformTokenIndexMapStr);
                }
                platformTokenIndexMapStr.put("2", new AtomicInteger(0));

                // 再处理整数键（若 TokenManager 内部用整数键）
                Map<Integer, AtomicInteger> platformTokenIndexMapInt = (Map<Integer, AtomicInteger>) platformTokenIndexMapField.get(tokenManager);
                if (platformTokenIndexMapInt == null) {
                    platformTokenIndexMapInt = new HashMap<>();
                    ReflectionUtils.setField(platformTokenIndexMapField, tokenManager, platformTokenIndexMapInt);
                }
                platformTokenIndexMapInt.put(2, new AtomicInteger(0));
            }

            // ========== 第五步：初始化 apiCallCountMap（避免隐性异常） ==========
            Field apiCallCountMapField = ReflectionUtils.findField(TokenManager.class, "apiCallCountMap");
            if (apiCallCountMapField != null) {
                apiCallCountMapField.setAccessible(true);
                // 兼容字符串键
                Map<String, AtomicInteger> apiCallCountMapStr = (Map<String, AtomicInteger>) apiCallCountMapField.get(tokenManager);
                if (apiCallCountMapStr == null) {
                    apiCallCountMapStr = new HashMap<>();
                    ReflectionUtils.setField(apiCallCountMapField, tokenManager, apiCallCountMapStr);
                }
                apiCallCountMapStr.put("2", new AtomicInteger(0));

                // 兼容整数键
                Map<Integer, AtomicInteger> apiCallCountMapInt = (Map<Integer, AtomicInteger>) apiCallCountMapField.get(tokenManager);
                if (apiCallCountMapInt == null) {
                    apiCallCountMapInt = new HashMap<>();
                    ReflectionUtils.setField(apiCallCountMapField, tokenManager, apiCallCountMapInt);
                }
                apiCallCountMapInt.put(2, new AtomicInteger(0));
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("初始化GitHub TokenManager失败：" + e.getMessage());
        }
    }
}*/
