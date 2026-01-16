package org.example.demo123456.test;

import org.example.demo123456.Service.IRepoStatsService;
import org.example.demo123456.Service.Impl.GithubRepoStatsServiceImpl;
import org.example.demo123456.Token.PlatformToken;
import org.example.demo123456.Token.TokenManager;
import org.springframework.util.ReflectionUtils;


import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class testgithub {
    public static void main(String[] args) {
        // ====================== 配置项（请修改）======================
        // 1. GitHub 私人令牌（从 https://github.com/settings/tokens 获取，需 repo 权限）
        String githubToken = "";
        // 2. 目标用户名（要统计的用户）
        String targetUsername = "rstoenescu";
        // 3. 仓库所有者（用户名/组织名，注意去除多余空格）
        String repoOwner = "rstoenescu";
        // 4. 仓库名称（替换为实际存在的公开仓库）
        String repoName = "quasar";
        // ======================================================================

        try {
            System.out.println("===== 初始化 TokenManager & 注入 GitHub Token =====");
            // 1. 初始化TokenManager
            TokenManager tokenManager = new TokenManager();

            // 2. 反射初始化TokenManager（注入GitHub Token + 设置阈值，GitHub平台类型=2）
            initTestGithubTokenManager(tokenManager, githubToken, 100, 4000);

            // 3. 手动初始化GitHubRepoStatsServiceImpl，移除硬编码Token构造
            GithubRepoStatsServiceImpl statsService = new GithubRepoStatsServiceImpl();
            // 手动注入TokenManager
            statsService.setTokenManager(tokenManager);

            // 4. 接口适配（原有逻辑不变）
            IRepoStatsService statsServiceInterface = statsService;

            // 5. 执行统计查询
            System.out.println("\n===== 开始执行统计查询 =====");
            System.out.println(String.format("统计参数：目标用户=%s，仓库=%s/%s",
                    targetUsername, repoOwner, repoName));
            long startTime = System.currentTimeMillis();
            Map<String, Integer> statsResult = statsServiceInterface.queryRepoStats(targetUsername, repoOwner, repoName);
            long endTime = System.currentTimeMillis();

            // 6. 打印最终结果（移除用户级冗余字段）
            System.out.println("\n=====================================");
            System.out.println("            📊 最终统计结果           ");
            System.out.println("=====================================");
            System.out.println("📈 执行耗时：" + String.format("%.2f", (endTime - startTime) / 1000.0) + " 秒");
            System.out.println("🔑 使用Token：" + (githubToken.length() > 10 ? githubToken.substring(0, 10) + "****" : "无"));
            System.out.println("👤 统计用户：" + targetUsername);
            System.out.println("🏠 统计仓库：" + repoOwner + "/" + repoName);
            System.out.println("-------------------------------------");
            // 仅打印仓库级指标（无用户级冗余字段）
            System.out.println("1. PR 合并数：\t\t" + statsResult.getOrDefault("mergedPrCount", 0));
            System.out.println("2. 代码提交次数：\t" + statsResult.getOrDefault("commitCount", 0));
            System.out.println("3. 代码新增行数：\t" + statsResult.getOrDefault("addedLines", 0));
            System.out.println("4. 代码删除行数：\t" + statsResult.getOrDefault("deletedLines", 0));
            System.out.println("5. 参与他人 PR 评审数：\t" + statsResult.getOrDefault("reviewOthersPrCount", 0));
            System.out.println("6. 评审意见被采纳数：\t" + statsResult.getOrDefault("reviewApprovedCount", 0));
            System.out.println("7. 有效发起议题数：\t" + statsResult.getOrDefault("validIssueCount", 0));
            System.out.println("8. 议题被解决数：\t" + statsResult.getOrDefault("solvedIssueCount", 0));
            System.out.println("=====================================");

            // 关闭线程池，释放资源
            statsService.shutdownExecutor();
        } catch (Exception e) {
            // 异常处理（仿照Gitee测试类，增加常见问题提示）
            System.err.println("\n=====================================");
            System.err.println("            ❌ 测试执行失败           ");
            System.err.println("=====================================");
            System.err.println("错误原因：" + e.getMessage());
            System.err.println("-------------------------------------");
            System.err.println("异常详情：");
            e.printStackTrace();
            System.err.println("\n===== 💡 常见解决方案 =====");
            if (e.getMessage().contains("401") || e.getMessage().contains("Token")) {
                System.err.println("1. Token错误：请检查GitHub Token是否有效，是否包含repo权限");
                System.err.println("2. 确认Token已正确注入TokenManager的platformTokenMap字段（平台类型=2）");
            } else if (e.getMessage().contains("404")) {
                System.err.println("2. 404错误：请检查仓库所有者/仓库名是否正确（去除多余空格），或该仓库是否公开");
                System.err.println("   提示：可替换为公开仓库如 rstoenescu/quasar、MengTo/SwiftUI-Animations");
            } else if (e.getMessage().contains("connect timed out")) {
                System.err.println("3. 网络超时：请检查网络连接，或增大GitHub Service的请求间隔时间");
            } else if (e.getMessage().contains("field")) {
                System.err.println("4. 反射错误：请确认TokenManager类中存在对应的私有字段（platformTokenMap等）");
            }
        }
    }

    /**
     * 手动初始化Test用TokenManager，注入GitHub Token + 设置切换/暂停阈值
     * @param tokenManager Token管理器实例
     * @param githubToken GitHub有效Token
     * @param switchThreshold 切换阈值（默认100）
     * @param pauseThreshold 暂停阈值（默认4000）
     */
    private static void initTestGithubTokenManager(TokenManager tokenManager, String githubToken, int switchThreshold, int pauseThreshold) {
        try {
            // ========== 第一步：设置Token切换阈值和暂停阈值 ==========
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

            // ========== 第二步：初始化platformTokenMap（注入GitHub Token，平台类型=2） ==========
            Field platformTokenMapField = ReflectionUtils.findField(TokenManager.class, "platformTokenMap");
            if (platformTokenMapField != null) {
                platformTokenMapField.setAccessible(true);
                // 获取platformTokenMap
                Map<String, List<PlatformToken>> platformTokenMap = (Map<String, List<PlatformToken>>) platformTokenMapField.get(tokenManager);
                if (platformTokenMap == null) {
                    platformTokenMap = new HashMap<>();
                    ReflectionUtils.setField(platformTokenMapField, tokenManager, platformTokenMap);
                }

                // 构建GitHub Token列表
                List<PlatformToken> githubTokens = new ArrayList<>();
                PlatformToken platformToken = new PlatformToken();
                platformToken.setToken(githubToken);
                platformToken.setPlatform("GitHub");
                githubTokens.add(platformToken);

                // 平台类型2对应GitHub
                platformTokenMap.put("2", githubTokens);
            }

            // ========== 第三步：初始化platformTokenIndexMap（平台类型=2的索引） ==========
            Field platformTokenIndexMapField = ReflectionUtils.findField(TokenManager.class, "platformTokenIndexMap");
            if (platformTokenIndexMapField != null) {
                platformTokenIndexMapField.setAccessible(true);
                // 获取platformTokenIndexMap
                Map<String, AtomicInteger> platformTokenIndexMap = (Map<String, AtomicInteger>) platformTokenIndexMapField.get(tokenManager);
                if (platformTokenIndexMap == null) {
                    platformTokenIndexMap = new HashMap<>();
                    ReflectionUtils.setField(platformTokenIndexMapField, tokenManager, platformTokenIndexMap);
                }

                // 初始化GitHub平台索引为0
                platformTokenIndexMap.put("2", new AtomicInteger(0));
            }

            // ========== 第四步：手动调用init方法（确保TokenManager初始化完成） ==========
            tokenManager.init();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("初始化GitHub TokenManager失败：" + e.getMessage());
        }
    }
}